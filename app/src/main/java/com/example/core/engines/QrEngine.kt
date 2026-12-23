package com.example.core.engines

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QrEngine {
    suspend fun generateCode(
        content: String,
        isQr: Boolean = true,
        foregroundColor: Int = Color.parseColor("#123055")
    ): Bitmap? = withContext(Dispatchers.Default) {
        if (content.isBlank()) return@withContext null
        runCatching {
            val width = if (isQr) 720 else 860
            val height = if (isQr) 720 else 280
            val format = if (isQr) BarcodeFormat.QR_CODE else BarcodeFormat.CODE_128
            val matrix = MultiFormatWriter().encode(content, format, width, height)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) foregroundColor else Color.WHITE
                }
            }
            bmp.setPixels(pixels, 0, width, 0, 0, width, height)
            bmp
        }.getOrNull()
    }

    suspend fun decodeFromBitmap(bitmap: Bitmap): String? = withContext(Dispatchers.Default) {
        runCatching {
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            val binary = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(binary).text
        }.getOrNull()
    }
}
