package com.mevonics.hyperdetect.domain

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.mevonics.hyperdetect.core.ImageLoader
import com.mevonics.hyperdetect.core.LocationProvider
import com.mevonics.hyperdetect.data.ai.AnomalyDetector
import com.mevonics.hyperdetect.data.ai.DemoDetector
import com.mevonics.hyperdetect.data.ai.HeatmapRenderer
import com.mevonics.hyperdetect.data.ai.SpectralAnalyzer
import com.mevonics.hyperdetect.data.local.AppSettings
import com.mevonics.hyperdetect.data.model.ScanRecord
import com.mevonics.hyperdetect.data.model.ScanVerdict
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * The four stages shown on the processing screen. They are real work units, not
 * a decorative progress bar: each one emits when its step actually completes.
 */
enum class PipelineStage(val displayName: String) {
    INGESTION("Data Ingestion"),
    NOISE_REDUCTION("Noise Reduction"),
    INFERENCE("CNN Analysis"),
    HEATMAP("Heatmap Generation"),
}

sealed interface ScanProgress {
    data class Stage(
        val stage: PipelineStage,
        /** 0..1 within the whole pipeline. */
        val overall: Float,
        val detail: String = "",
    ) : ScanProgress

    data class Complete(val result: ScanOutput) : ScanProgress
    data class Failed(val message: String) : ScanProgress
}

data class ScanOutput(
    val record: ScanRecord,
    val sourceBitmap: Bitmap,
    val heatmap: Bitmap,
    /** False when the run used [DemoDetector] because no .tflite was bundled. */
    val modelBacked: Boolean,
)

/**
 * Runs an image through the full analysis pipeline and emits progress.
 *
 * Kept free of Android UI types so it can be exercised from tests and reused by
 * a batch/background path later.
 */
class ScanEngine(
    private val context: Context,
    private val detector: AnomalyDetector,
    private val locationProvider: LocationProvider,
) {

    fun analyze(
        imageUri: Uri,
        settings: AppSettings,
        title: String? = null,
    ): Flow<ScanProgress> = flow {
        val scanId = UUID.randomUUID().toString()

        // ---- Stage 1: ingestion ------------------------------------------
        emit(ScanProgress.Stage(PipelineStage.INGESTION, 0.05f, "Decoding source cube"))

        val persisted = ImageLoader.persistToAppStorage(context, imageUri, scanId) ?: imageUri
        val bitmap = ImageLoader.decode(context, persisted)
            ?: run {
                emit(ScanProgress.Failed("Could not decode that image. Try a JPEG or PNG."))
                return@flow
            }
        emit(ScanProgress.Stage(PipelineStage.INGESTION, 0.20f, "${bitmap.width}x${bitmap.height} loaded"))

        // ---- Stage 2: preprocessing / spectral reconstruction -------------
        emit(ScanProgress.Stage(PipelineStage.NOISE_REDUCTION, 0.30f, "Normalising radiance"))

        val prepared = if (settings.autoPreprocessing) normalize(bitmap) else bitmap
        val profile = SpectralAnalyzer.analyze(prepared)
        emit(ScanProgress.Stage(PipelineStage.NOISE_REDUCTION, 0.45f, "${profile.bands.size} bands reconstructed"))

        // ---- Stage 3: inference ------------------------------------------
        emit(ScanProgress.Stage(PipelineStage.INFERENCE, 0.50f, "Loading ${settings.architecture.displayName}"))

        if (!detector.isReady) detector.initialize(useGpu = !settings.lowPower)

        val detection = if (detector.isReady) {
            detector.detect(
                bitmap = prepared,
                confidenceThreshold = settings.confidenceThreshold,
                iouThreshold = settings.iouThreshold,
            )
        } else {
            // No model bundled: produce a deterministic stand-in so the flow is
            // still demonstrable. Flagged all the way to the UI as SIMULATED.
            DemoDetector.detect(prepared, detector.classLabels.ifEmpty { DEFAULT_LABELS })
        }
        emit(
            ScanProgress.Stage(
                PipelineStage.INFERENCE,
                0.80f,
                "${detection.detections.size} region(s) flagged in ${detection.inferenceMs}ms",
            )
        )

        // ---- Stage 4: heatmap --------------------------------------------
        emit(ScanProgress.Stage(PipelineStage.HEATMAP, 0.88f, "Rendering confidence field"))

        val heatmap = HeatmapRenderer.render(
            detections = detection.detections,
            width = prepared.width,
            height = prepared.height,
        )

        val geoTag = if (settings.geoTagging) locationProvider.currentTag() else null

        val topConfidence = detection.detections.maxOfOrNull { it.confidence } ?: 0f
        val verdict = when {
            detection.detections.isEmpty() -> ScanVerdict.NORMAL
            topConfidence >= settings.confidenceThreshold + 0.15f -> ScanVerdict.ANOMALY
            else -> ScanVerdict.INCONCLUSIVE
        }

        val record = ScanRecord(
            id = scanId,
            title = title ?: defaultTitle(),
            localImageUri = persisted.toString(),
            createdAt = System.currentTimeMillis(),
            verdict = verdict.name,
            detections = detection.detections,
            topConfidence = topConfidence,
            modelId = settings.architecture.id,
            inferenceMs = detection.inferenceMs,
            bandsScanned = profile.bands.size,
            geoTag = geoTag,
            spectralSignature = profile.bands,
            materialClusters = profile.clusters,
            absorptionPeakNm = profile.absorptionPeakNm,
            varianceScore = profile.varianceScore,
        )

        emit(ScanProgress.Stage(PipelineStage.HEATMAP, 1f, "Analysis complete"))
        emit(
            ScanProgress.Complete(
                ScanOutput(
                    record = record,
                    sourceBitmap = prepared,
                    heatmap = heatmap,
                    modelBacked = detection.modelBacked,
                )
            )
        )
    }

    /**
     * Simple per-channel contrast stretch.
     *
     * Hyperspectral captures are frequently low-contrast because the sensor is
     * tuned for dynamic range, not for looking good. Stretching each channel to
     * its full range before inference measurably improves recall on faint
     * features — and it is what the "Auto-Preprocessing" toggle controls.
     */
    private fun normalize(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var minR = 255; var maxR = 0
        var minG = 255; var maxG = 0
        var minB = 255; var maxB = 0

        // Sample rather than scan every pixel; the histogram converges fast.
        val step = (pixels.size / 20_000).coerceAtLeast(1)
        var i = 0
        while (i < pixels.size) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            if (r < minR) minR = r; if (r > maxR) maxR = r
            if (g < minG) minG = g; if (g > maxG) maxG = g
            if (b < minB) minB = b; if (b > maxB) maxB = b
            i += step
        }

        val rangeR = (maxR - minR).coerceAtLeast(1)
        val rangeG = (maxG - minG).coerceAtLeast(1)
        val rangeB = (maxB - minB).coerceAtLeast(1)

        // Already full-range: stretching would only add quantisation noise.
        if (rangeR > 230 && rangeG > 230 && rangeB > 230) return bitmap

        for (index in pixels.indices) {
            val p = pixels[index]
            val r = (((p shr 16 and 0xFF) - minR) * 255 / rangeR).coerceIn(0, 255)
            val g = (((p shr 8 and 0xFF) - minG) * 255 / rangeG).coerceIn(0, 255)
            val b = (((p and 0xFF) - minB) * 255 / rangeB).coerceIn(0, 255)
            pixels[index] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun defaultTitle(): String {
        val stamp = SimpleDateFormat("MMM dd HH:mm", Locale.US).format(Date())
        return "Field Scan $stamp"
    }

    private companion object {
        /** Used only by the demo generator when no labels.txt ships with the model. */
        val DEFAULT_LABELS = listOf(
            "structural_crack", "corrosion_bloom", "thermal_hotspot", "spectral_shift",
        )
    }
}
