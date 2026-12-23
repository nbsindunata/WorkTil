package com.example.core.engines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.core.data.CompressionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ScanFilter(val labelId: String, val labelEn: String) {
    ORIGINAL("Asli", "Original"),
    MAGIC_COLOR("Magic Color", "Magic Color"),
    GRAYSCALE("Abu-abu", "Grayscale"),
    BLACK_WHITE("Hitam Putih", "B&W")
}

class ImageEngine(private val context: Context) {

    suspend fun decodeSampledBitmap(uri: Uri, maxDim: Int = 1800): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    runCatching {
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@withContext null

                applyExifOrientation(decoded, orientation)
            }.getOrNull()
        }

    suspend fun decodeFileBitmap(file: File, maxDim: Int = 2200): Bitmap? =
        withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext null
            runCatching {
                val orientation = runCatching {
                    ExifInterface(file.absolutePath).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                }
                val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext null
                applyExifOrientation(decoded, orientation)
            }.getOrNull()
        }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun calculateInSampleSize(w: Int, h: Int, maxDim: Int): Int {
        var sample = 1
        while (maxOf(w, h) / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    suspend fun compressImage(
        src: Bitmap,
        destFile: File,
        level: CompressionLevel
    ): File = withContext(Dispatchers.IO) {
        val w = (src.width * level.scaleFactor).toInt().coerceAtLeast(320)
        val h = (src.height * level.scaleFactor).toInt().coerceAtLeast(320)
        val scaled = if (w == src.width && h == src.height) src else Bitmap.createScaledBitmap(src, w, h, true)
        FileOutputStream(destFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, level.jpegQuality, fos)
        }
        if (scaled !== src) scaled.recycle()
        destFile
    }

    suspend fun removeWhiteBackground(src: Bitmap, threshold: Int = 212): Bitmap =
        withContext(Dispatchers.Default) {
            val w = src.width
            val h = src.height
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(w * h)
            src.getPixels(pixels, 0, w, 0, 0, w, h)
            var minX = w
            var minY = h
            var maxX = -1
            var maxY = -1
            for (y in 0 until h) {
                val rowOffset = y * w
                for (x in 0 until w) {
                    val idx = rowOffset + x
                    val p = pixels[idx]
                    val r = Color.red(p)
                    val g = Color.green(p)
                    val b = Color.blue(p)
                    val a = Color.alpha(p)
                    val lum = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
                    if (a < 25 || lum >= threshold) {
                        pixels[idx] = Color.TRANSPARENT
                    } else {
                        val alpha = ((threshold - lum) * 3.5f).toInt().coerceIn(135, 255)
                        pixels[idx] = Color.argb(alpha, r, g, b)
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            if (maxX >= minX && maxY >= minY) {
                val pad = (maxOf(w, h) * 0.02f).toInt().coerceIn(6, 20)
                val cropLeft = (minX - pad).coerceAtLeast(0)
                val cropTop = (minY - pad).coerceAtLeast(0)
                val cropRight = (maxX + pad + 1).coerceAtMost(w)
                val cropBottom = (maxY + pad + 1).coerceAtMost(h)
                val cropW = (cropRight - cropLeft).coerceAtLeast(1)
                val cropH = (cropBottom - cropTop).coerceAtLeast(1)
                if (cropW < w || cropH < h) {
                    val trimmed = Bitmap.createBitmap(out, cropLeft, cropTop, cropW, cropH)
                    out.recycle()
                    return@withContext trimmed
                }
            }
            out
        }

    suspend fun applyScanFilter(src: Bitmap, filter: ScanFilter): Bitmap =
        withContext(Dispatchers.Default) {
            if (filter == ScanFilter.ORIGINAL) return@withContext src.copy(Bitmap.Config.ARGB_8888, false)
            val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            when (filter) {
                ScanFilter.ORIGINAL -> Unit
                ScanFilter.GRAYSCALE -> {
                    val cm = ColorMatrix().apply { setSaturation(0f) }
                    paint.colorFilter = ColorMatrixColorFilter(cm)
                    canvas.drawBitmap(src, 0f, 0f, paint)
                }
                ScanFilter.MAGIC_COLOR -> {
                    val contrast = 1.38f
                    val brightness = -26f
                    val cm = ColorMatrix(
                        floatArrayOf(
                            contrast, 0f, 0f, 0f, brightness,
                            0f, contrast, 0f, 0f, brightness,
                            0f, 0f, contrast, 0f, brightness,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    paint.colorFilter = ColorMatrixColorFilter(cm)
                    canvas.drawBitmap(src, 0f, 0f, paint)
                }
                ScanFilter.BLACK_WHITE -> {
                    val pixels = IntArray(src.width * src.height)
                    src.getPixels(pixels, 0, src.width, 0, 0, src.width, src.height)
                    for (i in pixels.indices) {
                        val p = pixels[i]
                        val lum = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p))
                        pixels[i] = if (lum > 148f) Color.WHITE else Color.BLACK
                    }
                    out.setPixels(pixels, 0, src.width, 0, 0, src.width, src.height)
                }
            }
            out
        }

    suspend fun savePng(bitmap: Bitmap, destFile: File): File = withContext(Dispatchers.IO) {
        destFile.parentFile?.mkdirs()
        FileOutputStream(destFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        destFile
    }
}
