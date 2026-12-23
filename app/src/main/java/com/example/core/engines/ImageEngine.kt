package com.example.core.engines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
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

    suspend fun decodeSampledBitmap(uri: Uri, maxDim: Int = 1600): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            }.getOrNull()
        }

    suspend fun decodeFileBitmap(file: File, maxDim: Int = 1600): Bitmap? =
        withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }.getOrNull()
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
        val w = (src.width * level.scaleFactor).toInt().coerceAtLeast(240)
        val h = (src.height * level.scaleFactor).toInt().coerceAtLeast(240)
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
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
            for (i in pixels.indices) {
                val p = pixels[i]
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                val lum = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
                pixels[i] = if (lum >= threshold) {
                    Color.TRANSPARENT
                } else {
                    val alpha = ((threshold - lum) * 3).coerceIn(110, 255)
                    Color.argb(alpha, (r * 0.7f).toInt(), (g * 0.75f).toInt(), (b * 0.85f).toInt())
                }
            }
            out.setPixels(pixels, 0, w, 0, 0, w, h)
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
