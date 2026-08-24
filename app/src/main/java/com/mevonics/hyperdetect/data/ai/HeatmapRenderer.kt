package com.mevonics.hyperdetect.data.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.mevonics.hyperdetect.data.model.Detection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.exp
import kotlin.math.pow

/**
 * Turns detections into the anomaly heatmap overlay shown beside the raw scan.
 *
 * The field is built at a low resolution (a detection is a blob, not a pixel-
 * accurate mask) then scaled up with bilinear filtering — far cheaper than
 * evaluating a Gaussian per output pixel, and visually identical once blurred.
 */
object HeatmapRenderer {

    private const val FIELD = 96

    /** Colour ramp: transparent -> blue -> cyan -> magenta -> hot pink. */
    private val RAMP = intArrayOf(
        Color.argb(0, 20, 10, 60),
        Color.argb(90, 30, 60, 200),
        Color.argb(150, 0, 200, 255),
        Color.argb(195, 160, 60, 240),
        Color.argb(235, 255, 60, 180),
    )

    /**
     * @param detections anomalies in normalised coordinates.
     * @param width/height output size, normally matched to the source image.
     * @param intensity global multiplier, wired to the "confidence map" toggle.
     */
    suspend fun render(
        detections: List<Detection>,
        width: Int,
        height: Int,
        intensity: Float = 1f,
    ): Bitmap = withContext(Dispatchers.Default) {
        val field = FloatArray(FIELD * FIELD)

        for (detection in detections) {
            val box = detection.box
            val cx = box.centerX * FIELD
            val cy = box.centerY * FIELD
            // Sigma follows the box, so a wide detection produces a wide bloom.
            val sigmaX = (box.width * FIELD / 2f).coerceAtLeast(2f)
            val sigmaY = (box.height * FIELD / 2f).coerceAtLeast(2f)
            val peak = detection.confidence * intensity

            for (y in 0 until FIELD) {
                val dy = ((y - cy) / sigmaY).pow(2)
                if (dy > 18f) continue        // beyond ~3 sigma the contribution is invisible
                for (x in 0 until FIELD) {
                    val dx = ((x - cx) / sigmaX).pow(2)
                    if (dx + dy > 18f) continue
                    val value = peak * exp(-0.5f * (dx + dy))
                    val index = y * FIELD + x
                    // Screen-blend overlapping blobs so two adjacent anomalies
                    // brighten rather than clip at 1.0.
                    field[index] = field[index] + value - field[index] * value
                }
            }
        }

        val small = Bitmap.createBitmap(FIELD, FIELD, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(FIELD * FIELD)
        for (i in pixels.indices) {
            pixels[i] = sampleRamp(field[i].coerceIn(0f, 1f))
        }
        small.setPixels(pixels, 0, FIELD, 0, 0, FIELD, FIELD)

        val scaled = Bitmap.createScaledBitmap(small, width, height, true)
        small.recycle()
        scaled
    }

    /** Draws [heatmap] over [base], returning a new composited bitmap. */
    suspend fun composite(base: Bitmap, heatmap: Bitmap, alpha: Float = 0.85f): Bitmap =
        withContext(Dispatchers.Default) {
            val output = base.copy(Bitmap.Config.ARGB_8888, true)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
            }
            Canvas(output).drawBitmap(
                Bitmap.createScaledBitmap(heatmap, output.width, output.height, true),
                0f,
                0f,
                paint,
            )
            output
        }

    private fun sampleRamp(t: Float): Int {
        if (t <= 0f) return RAMP.first()
        val scaled = t * (RAMP.size - 1)
        val lower = scaled.toInt().coerceIn(0, RAMP.size - 1)
        val upper = (lower + 1).coerceAtMost(RAMP.size - 1)
        val f = scaled - lower
        return blend(RAMP[lower], RAMP[upper], f)
    }

    private fun blend(from: Int, to: Int, f: Float): Int {
        fun lerp(a: Int, b: Int) = (a + (b - a) * f).toInt().coerceIn(0, 255)
        return Color.argb(
            lerp(Color.alpha(from), Color.alpha(to)),
            lerp(Color.red(from), Color.red(to)),
            lerp(Color.green(from), Color.green(to)),
            lerp(Color.blue(from), Color.blue(to)),
        )
    }
}
