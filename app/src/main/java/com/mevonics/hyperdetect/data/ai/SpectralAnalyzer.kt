package com.mevonics.hyperdetect.data.ai

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import com.mevonics.hyperdetect.data.model.Detection
import com.mevonics.hyperdetect.data.model.MaterialCluster
import com.mevonics.hyperdetect.data.model.SpectralBand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Derives a spectral signature, absorption peak and material abundances from an
 * image.
 *
 * **Important caveat, stated plainly:** a true hyperspectral cube carries
 * hundreds of contiguous narrow bands from a `.dat`/`.hdr` pair. An ordinary
 * RGB/JPEG photo carries three broad, overlapping bands. What this class does is
 * *reconstruct* a plausible 400–1000nm reflectance curve by unmixing the three
 * channels through the CIE-like response windows they approximate, then
 * interpolating between them. It is a faithful visualisation of the data the
 * phone camera actually captured — not a substitute for a real sensor. When
 * [analyzeCube] is fed a genuine cube (see `CubeReader`) the true per-band values
 * are used instead and no reconstruction happens.
 */
object SpectralAnalyzer {

    /** Nominal band centres of the reconstructed curve. */
    private val WAVELENGTHS = (400..1000 step 25).toList()

    /** Approximate centre wavelength each RGB channel is sensitive around. */
    private const val BLUE_CENTER = 460f
    private const val GREEN_CENTER = 540f
    private const val RED_CENTER = 620f
    private const val CHANNEL_SIGMA = 55f

    /**
     * Reference endmember signatures, normalised. Used for a least-squares
     * abundance estimate ("Detected Clusters" in the UI).
     */
    private val ENDMEMBERS: Map<String, (Int) -> Float> = mapOf(
        // Chlorophyll dip in red, sharp NIR "red edge" climb.
        "VEGETATION" to { nm -> if (nm < 680) 0.18f else ((nm - 680) / 320f).coerceIn(0f, 1f) * 0.75f + 0.2f },
        // Carbonates: broad brightness with a 2.3um feature; inside 400-1000 it reads flat-bright.
        "CARBONATE_A" to { nm -> 0.45f + (nm - 400) / 600f * 0.25f },
        // Silicates: rising slope through the visible, plateau in NIR.
        "SILICATE_X" to { nm -> 0.25f + (nm - 400) / 600f * 0.45f },
        // Iron oxide: strong absorption ~900nm.
        "FERRIC_OXIDE" to { nm -> 0.55f - 0.4f * exp(-((nm - 900f) / 90f).pow(2)) },
        // Water: absorbs almost everything past 750nm.
        "HYDRATED" to { nm -> if (nm < 700) 0.32f else 0.32f * exp(-((nm - 700) / 120f)) },
    )

    /**
     * Reconstructs a signature from an RGB bitmap.
     *
     * When [region] is supplied the sample is taken only inside that normalised
     * rectangle, which is how the anomaly detail screen shows the signature of
     * the flagged pixel cluster rather than the whole frame.
     */
    suspend fun analyze(
        bitmap: Bitmap,
        region: com.mevonics.hyperdetect.data.model.BoundingBox? = null,
    ): SpectralProfile = withContext(Dispatchers.Default) {
        val (meanR, meanG, meanB) = sampleMeanRgb(bitmap, region)

        val bands = WAVELENGTHS.map { nm ->
            val wB = gaussian(nm.toFloat(), BLUE_CENTER)
            val wG = gaussian(nm.toFloat(), GREEN_CENTER)
            val wR = gaussian(nm.toFloat(), RED_CENTER)
            // Past ~700nm no channel has real support; extend the red channel with
            // the decaying NIR shoulder silicon sensors actually exhibit.
            val nirTail = if (nm > 700) 0.55f * exp(-((nm - 700) / 260f)) else 0f
            val weightSum = wB + wG + wR + nirTail
            val reflectance = if (weightSum <= 1e-4f) {
                0f
            } else {
                (meanB * wB + meanG * wG + meanR * wR + meanR * nirTail) / weightSum
            }
            SpectralBand(wavelengthNm = nm, reflectance = reflectance.coerceIn(0f, 1f))
        }

        buildProfile(bands)
    }

    /** Builds a profile directly from measured cube bands — no reconstruction. */
    fun analyzeCube(bands: List<SpectralBand>): SpectralProfile = buildProfile(bands)

    private fun buildProfile(bands: List<SpectralBand>): SpectralProfile {
        val absorptionPeak = findAbsorptionPeak(bands)
        val variance = spectralVariance(bands)
        val clusters = unmix(bands)
        return SpectralProfile(
            bands = bands,
            absorptionPeakNm = absorptionPeak,
            varianceScore = variance,
            clusters = clusters,
        )
    }

    /**
     * The absorption peak is the band that dips furthest below the local
     * continuum — i.e. the strongest *feature*, not simply the darkest band.
     */
    private fun findAbsorptionPeak(bands: List<SpectralBand>): Int {
        if (bands.size < 3) return bands.firstOrNull()?.wavelengthNm ?: 0
        var deepestIndex = 1
        var deepestDepth = -Float.MAX_VALUE
        for (i in 1 until bands.lastIndex) {
            // Straight-line continuum between the neighbours.
            val continuum = (bands[i - 1].reflectance + bands[i + 1].reflectance) / 2f
            val depth = continuum - bands[i].reflectance
            if (depth > deepestDepth) {
                deepestDepth = depth
                deepestIndex = i
            }
        }
        return bands[deepestIndex].wavelengthNm
    }

    /**
     * Deviation from a flat "clean" baseline, normalised to 0..1. High values
     * mean the curve has pronounced structure — which is what an anomalous
     * material looks like next to uniform background.
     */
    private fun spectralVariance(bands: List<SpectralBand>): Float {
        if (bands.isEmpty()) return 0f
        val mean = bands.map { it.reflectance }.average().toFloat()
        val sd = sqrt(bands.map { (it.reflectance - mean).pow(2) }.average()).toFloat()
        // A standard deviation of ~0.25 across the curve is already very structured.
        return (sd / 0.25f).coerceIn(0f, 1f)
    }

    /**
     * Estimates material abundance by scoring each endmember's correlation with
     * the measured curve, then normalising the positive scores to sum to <= 1.
     * A simple, explainable stand-in for full constrained least-squares unmixing.
     */
    private fun unmix(bands: List<SpectralBand>): List<MaterialCluster> {
        if (bands.isEmpty()) return emptyList()

        val scores = ENDMEMBERS.map { (name, curve) ->
            val error = bands.map { abs(it.reflectance - curve(it.wavelengthNm)) }.average().toFloat()
            // Convert error into a similarity in 0..1.
            name to (1f - error).coerceIn(0f, 1f).pow(4)
        }

        val total = scores.sumOf { it.second.toDouble() }.toFloat()
        if (total <= 0f) return emptyList()

        return scores
            .map { (name, score) -> MaterialCluster(name, score / total) }
            .sortedByDescending { it.abundance }
            .take(4)
            .filter { it.abundance > 0.05f }
    }

    private fun gaussian(x: Float, center: Float): Float =
        exp(-((x - center) / CHANNEL_SIGMA).pow(2))

    /** Mean linear RGB in 0..1 over the whole bitmap or [region]. */
    private fun sampleMeanRgb(
        bitmap: Bitmap,
        region: com.mevonics.hyperdetect.data.model.BoundingBox?,
    ): Triple<Float, Float, Float> {
        val x0 = ((region?.left ?: 0f) * bitmap.width).roundToInt().coerceIn(0, bitmap.width - 1)
        val y0 = ((region?.top ?: 0f) * bitmap.height).roundToInt().coerceIn(0, bitmap.height - 1)
        val x1 = ((region?.right ?: 1f) * bitmap.width).roundToInt().coerceIn(x0 + 1, bitmap.width)
        val y1 = ((region?.bottom ?: 1f) * bitmap.height).roundToInt().coerceIn(y0 + 1, bitmap.height)

        val w = x1 - x0
        val h = y1 - y0
        // Cap the sample at ~64x64 points; averaging every pixel of a 12MP frame
        // buys no accuracy and costs real time.
        val stepX = (w / 64).coerceAtLeast(1)
        val stepY = (h / 64).coerceAtLeast(1)

        var sumR = 0.0; var sumG = 0.0; var sumB = 0.0; var count = 0
        var y = y0
        while (y < y1) {
            var x = x0
            while (x < x1) {
                val pixel = bitmap.getPixel(x, y)
                sumR += AndroidColor.red(pixel) / 255.0
                sumG += AndroidColor.green(pixel) / 255.0
                sumB += AndroidColor.blue(pixel) / 255.0
                count++
                x += stepX
            }
            y += stepY
        }
        if (count == 0) return Triple(0f, 0f, 0f)
        return Triple((sumR / count).toFloat(), (sumG / count).toFloat(), (sumB / count).toFloat())
    }
}

data class SpectralProfile(
    val bands: List<SpectralBand>,
    val absorptionPeakNm: Int,
    val varianceScore: Float,
    val clusters: List<MaterialCluster>,
)

/**
 * Deterministic pseudo-detections used when no `.tflite` model is bundled.
 *
 * Seeded from the image dimensions so the same picture always yields the same
 * result — a demo that reshuffles on every open reads as broken. Every call site
 * marks these results `modelBacked = false`, and the UI badges them as SIMULATED
 * so a demo run is never mistaken for a real inference.
 */
object DemoDetector {

    fun detect(bitmap: Bitmap, labels: List<String>): DetectionResult {
        val seed = (bitmap.width * 31L + bitmap.height * 17L)
        val random = java.util.Random(seed)
        val count = 1 + random.nextInt(3)

        val detections = (0 until count).map { index ->
            val w = 0.12f + random.nextFloat() * 0.22f
            val h = 0.12f + random.nextFloat() * 0.22f
            val left = random.nextFloat() * (1f - w)
            val top = random.nextFloat() * (1f - h)
            val classIndex = if (labels.isEmpty()) 0 else random.nextInt(labels.size)
            Detection(
                label = labels.getOrElse(classIndex) { "anomaly_$index" },
                classIndex = classIndex,
                confidence = 0.72f + random.nextFloat() * 0.26f,
                box = com.mevonics.hyperdetect.data.model.BoundingBox(left, top, left + w, top + h),
            )
        }.sortedByDescending { it.confidence }

        return DetectionResult(
            detections = detections,
            inferenceMs = 12L + random.nextInt(20),
            modelBacked = false,
        )
    }
}
