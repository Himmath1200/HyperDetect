package com.mevonics.hyperdetect.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Decoding, orientation-correcting and caching of scan imagery.
 *
 * Every path here is bounded: a 108MP phone photo decoded at full size is ~400MB
 * of heap and an instant OOM, so decoding always goes through a sample-size pass
 * first.
 */
object ImageLoader {

    /** Longest edge we ever hold in memory for analysis. */
    const val MAX_ANALYSIS_EDGE = 1600

    suspend fun decode(
        context: Context,
        uri: Uri,
        maxEdge: Int = MAX_ANALYSIS_EDGE,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            // Pass 1: bounds only, to pick a power-of-two sample size.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return@withContext null

            val oriented = applyExifRotation(context, uri, decoded)
            clampToMaxEdge(oriented, maxEdge)
        } catch (t: Throwable) {
            null
        }
    }

    private fun calculateSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (maxOf(w, h) / 2 >= maxEdge) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }

    /** Phones store rotation in EXIF rather than rotating pixels; undo that. */
    private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                .also { if (it !== bitmap) bitmap.recycle() }
        }.getOrDefault(bitmap)
    }

    private fun clampToMaxEdge(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val scale = maxEdge.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    /**
     * Copies an imported image into app storage so the record keeps working
     * after the picker's temporary read permission is revoked.
     */
    suspend fun persistToAppStorage(context: Context, uri: Uri, scanId: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                val directory = File(context.filesDir, "scans").apply { mkdirs() }
                val target = File(directory, "$scanId.jpg")
                val bitmap = decode(context, uri) ?: return@withContext null
                FileOutputStream(target).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                bitmap.recycle()
                Uri.fromFile(target)
            } catch (t: Throwable) {
                null
            }
        }

    /** Destination for a full-resolution camera capture. */
    fun newCaptureTarget(context: Context): File {
        val directory = File(context.cacheDir, "captures").apply { mkdirs() }
        return File(directory, "capture_${System.currentTimeMillis()}.jpg")
    }

    /** Writes a bitmap to the export cache and returns a shareable content URI. */
    suspend fun exportForSharing(context: Context, bitmap: Bitmap, name: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                val directory = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(directory, "$name.jpg")
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
            } catch (t: Throwable) {
                null
            }
        }
}
