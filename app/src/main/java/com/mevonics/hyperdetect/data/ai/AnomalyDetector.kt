package com.mevonics.hyperdetect.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.data.model.BoundingBox
import com.mevonics.hyperdetect.data.model.Detection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.roundToInt

/**
 * On-device YOLOv8 anomaly detector backed by TensorFlow Lite.
 *
 * Expects an Ultralytics export (`yolo export format=tflite imgsz=640`), whose
 * output tensor is `[1, 4 + numClasses, numAnchors]` with **normalised**
 * `cx, cy, w, h` followed by per-class scores — i.e. already sigmoid-applied and
 * without a separate objectness channel. That layout is transposed relative to
 * how it is easiest to read, so [parseOutput] walks it channel-major.
 *
 * If the model asset is absent the detector reports [isReady] `false` rather than
 * throwing, and callers fall back to [DemoDetector] so the app is still
 * demonstrable before a trained model is dropped in.
 */
class AnomalyDetector(private val context: Context) {

    private var interpreter: Interpreter? = null
    private var gpuDelegate: GpuDelegate? = null

    private var labels: List<String> = emptyList()
    private var inputSize: Int = Config.modelInputSize
    private var numClasses: Int = 0
    private var numAnchors: Int = 0
    private var isQuantized: Boolean = false

    /** Populated when initialisation fails, so the UI can explain why. */
    var initializationError: String? = null
        private set

    val isReady: Boolean get() = interpreter != null

    val classLabels: List<String> get() = labels

    suspend fun initialize(useGpu: Boolean = true): Boolean = withContext(Dispatchers.IO) {
        if (interpreter != null) return@withContext true
        try {
            labels = loadLabels()

            val options = Interpreter.Options().apply {
                // Leave one core for the UI thread; beyond four the gains flatten.
                setNumThreads((Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4))

                val compatibility = CompatibilityList()
                if (useGpu && compatibility.isDelegateSupportedOnThisDevice) {
                    gpuDelegate = GpuDelegate(compatibility.bestOptionsForThisDevice)
                    addDelegate(gpuDelegate)
                }
            }

            val model = loadModelFile()
            val tflite = Interpreter(model, options)

            val inputTensor = tflite.getInputTensor(0)
            val inputShape = inputTensor.shape()            // [1, size, size, 3]
            inputSize = inputShape.getOrElse(1) { Config.modelInputSize }
            isQuantized = inputTensor.dataType() == DataType.UINT8

            val outputShape = tflite.getOutputTensor(0).shape() // [1, 4+nc, anchors]
            numClasses = (outputShape.getOrElse(1) { 84 } - 4).coerceAtLeast(1)
            numAnchors = outputShape.getOrElse(2) { 8400 }

            interpreter = tflite
            initializationError = null
            Log.i(TAG, "Model ready: input=$inputSize classes=$numClasses anchors=$numAnchors gpu=${gpuDelegate != null}")
            true
        } catch (t: Throwable) {
            initializationError = t.message ?: "Could not load ${Config.modelAssetName}"
            Log.w(TAG, "Detector unavailable: $initializationError")
            close()
            false
        }
    }

    /**
     * Runs detection on [bitmap] and returns results in original-image
     * normalised coordinates.
     *
     * @param confidenceThreshold minimum class score to keep a box.
     * @param iouThreshold overlap above which NMS discards the weaker box.
     */
    suspend fun detect(
        bitmap: Bitmap,
        confidenceThreshold: Float = Config.defaultConfidenceThreshold,
        iouThreshold: Float = Config.defaultIouThreshold,
    ): DetectionResult = withContext(Dispatchers.Default) {
        val tflite = interpreter
            ?: return@withContext DetectionResult(emptyList(), 0L, modelBacked = false)

        val started = System.nanoTime()

        // YOLOv8 letterboxes to a square; we do the same so aspect ratio survives
        // and we can undo the padding afterwards.
        val letterbox = Letterbox.of(bitmap.width, bitmap.height, inputSize)
        val input = preprocess(bitmap, letterbox)

        val output = Array(1) { Array(4 + numClasses) { FloatArray(numAnchors) } }
        tflite.run(input, output)

        val raw = parseOutput(output[0], confidenceThreshold)
        val kept = nonMaxSuppression(raw, iouThreshold)
        val mapped = kept.map { it.copy(box = letterbox.toOriginal(it.box)) }

        val elapsedMs = (System.nanoTime() - started) / 1_000_000L
        DetectionResult(mapped, elapsedMs, modelBacked = true)
    }

    // -- Preprocessing --------------------------------------------------------

    private fun preprocess(bitmap: Bitmap, letterbox: Letterbox): ByteBuffer {
        val bytesPerChannel = if (isQuantized) 1 else 4
        val buffer = ByteBuffer
            .allocateDirect(inputSize * inputSize * 3 * bytesPerChannel)
            .order(ByteOrder.nativeOrder())

        // Draw the source into a grey-padded square canvas, matching the letterbox.
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            letterbox.scaledWidth,
            letterbox.scaledHeight,
            true,
        )
        val canvasBitmap = Bitmap.createBitmap(inputSize, inputSize, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(canvasBitmap).apply {
            drawColor(PAD_COLOR)
            drawBitmap(scaled, letterbox.padX.toFloat(), letterbox.padY.toFloat(), null)
        }
        if (scaled != bitmap) scaled.recycle()

        val pixels = IntArray(inputSize * inputSize)
        canvasBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        canvasBitmap.recycle()

        for (pixel in pixels) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            if (isQuantized) {
                buffer.put(r.toByte()); buffer.put(g.toByte()); buffer.put(b.toByte())
            } else {
                buffer.putFloat(r / 255f); buffer.putFloat(g / 255f); buffer.putFloat(b / 255f)
            }
        }
        buffer.rewind()
        return buffer
    }

    // -- Postprocessing -------------------------------------------------------

    /**
     * Walks the channel-major YOLOv8 output.
     *
     * `channels[0..3]` are cx/cy/w/h; `channels[4 + c]` is the score for class
     * `c`. For each anchor we keep only its best-scoring class.
     */
    private fun parseOutput(channels: Array<FloatArray>, threshold: Float): List<Detection> {
        val results = ArrayList<Detection>(64)

        for (anchor in 0 until numAnchors) {
            var bestClass = -1
            var bestScore = 0f
            for (c in 0 until numClasses) {
                val score = channels[4 + c][anchor]
                if (score > bestScore) {
                    bestScore = score
                    bestClass = c
                }
            }
            if (bestClass < 0 || bestScore < threshold) continue

            val cx = channels[0][anchor]
            val cy = channels[1][anchor]
            val w = channels[2][anchor]
            val h = channels[3][anchor]

            results += Detection(
                label = labels.getOrElse(bestClass) { "class_$bestClass" },
                classIndex = bestClass,
                confidence = bestScore,
                box = BoundingBox(
                    left = (cx - w / 2f).coerceIn(0f, 1f),
                    top = (cy - h / 2f).coerceIn(0f, 1f),
                    right = (cx + w / 2f).coerceIn(0f, 1f),
                    bottom = (cy + h / 2f).coerceIn(0f, 1f),
                ),
            )
        }
        return results
    }

    /** Greedy per-class non-max suppression. */
    private fun nonMaxSuppression(detections: List<Detection>, iouThreshold: Float): List<Detection> {
        if (detections.isEmpty()) return emptyList()
        val kept = ArrayList<Detection>(detections.size)

        detections.groupBy { it.classIndex }.forEach { (_, group) ->
            val candidates = group.sortedByDescending { it.confidence }.toMutableList()
            while (candidates.isNotEmpty()) {
                val best = candidates.removeAt(0)
                kept += best
                candidates.removeAll { it.box.iou(best.box) > iouThreshold }
            }
        }
        return kept.sortedByDescending { it.confidence }.take(MAX_DETECTIONS)
    }

    // -- Asset loading --------------------------------------------------------

    private fun loadModelFile(): MappedByteBuffer {
        val descriptor = context.assets.openFd(Config.modelAssetName)
        FileInputStream(descriptor.fileDescriptor).use { stream ->
            return stream.channel.map(
                FileChannel.MapMode.READ_ONLY,
                descriptor.startOffset,
                descriptor.declaredLength,
            )
        }
    }

    private fun loadLabels(): List<String> = runCatching {
        context.assets.open(Config.labelsAssetName).bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toList()
        }
    }.getOrElse { emptyList() }

    fun close() {
        interpreter?.close()
        interpreter = null
        gpuDelegate?.close()
        gpuDelegate = null
    }

    private companion object {
        const val TAG = "AnomalyDetector"
        const val MAX_DETECTIONS = 50
        /** YOLO's canonical letterbox fill. */
        const val PAD_COLOR = 0xFF727272.toInt()
    }
}

data class DetectionResult(
    val detections: List<Detection>,
    val inferenceMs: Long,
    /** False when results came from the demo generator rather than the .tflite model. */
    val modelBacked: Boolean,
)

/**
 * Aspect-preserving resize geometry, and the inverse mapping needed to put boxes
 * back onto the original image.
 */
data class Letterbox(
    val scaledWidth: Int,
    val scaledHeight: Int,
    val padX: Int,
    val padY: Int,
    val target: Int,
) {
    fun toOriginal(box: BoundingBox): BoundingBox {
        val padXNorm = padX.toFloat() / target
        val padYNorm = padY.toFloat() / target
        val scaleX = scaledWidth.toFloat() / target
        val scaleY = scaledHeight.toFloat() / target

        fun unpadX(v: Float) = ((v - padXNorm) / scaleX).coerceIn(0f, 1f)
        fun unpadY(v: Float) = ((v - padYNorm) / scaleY).coerceIn(0f, 1f)

        return BoundingBox(
            left = unpadX(box.left),
            top = unpadY(box.top),
            right = unpadX(box.right),
            bottom = unpadY(box.bottom),
        )
    }

    companion object {
        fun of(srcWidth: Int, srcHeight: Int, target: Int): Letterbox {
            val ratio = minOf(target.toFloat() / srcWidth, target.toFloat() / srcHeight)
            val scaledW = (srcWidth * ratio).roundToInt().coerceAtLeast(1)
            val scaledH = (srcHeight * ratio).roundToInt().coerceAtLeast(1)
            return Letterbox(
                scaledWidth = scaledW,
                scaledHeight = scaledH,
                padX = (target - scaledW) / 2,
                padY = (target - scaledH) / 2,
                target = target,
            )
        }
    }
}
