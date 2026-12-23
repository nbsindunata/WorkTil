package com.example.core.engines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.core.data.CompressionLevel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class PdfAnnotationOverlay(
    val pageIndex: Int,
    val type: OverlayType,
    val xFraction: Float,
    val yFraction: Float,
    val widthFraction: Float = 0.28f,
    val heightFraction: Float = 0.12f,
    val text: String = "",
    val colorInt: Int = Color.parseColor("#123055"),
    val imagePath: String? = null,
    val points: List<Pair<Float, Float>> = emptyList()
)

enum class OverlayType {
    TEXT, HIGHLIGHT, UNDERLINE, STRIKE, STICKY_NOTE, REDACT, SIGNATURE, FREEHAND
}

data class CompressionResult(
    val outputFile: File,
    val beforeBytes: Long,
    val afterBytes: Long,
    val pageCount: Int
)

class PdfEngine(private val context: Context) {
    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    initialized = true
                }
            }
        }
    }

    suspend fun getPageCount(file: File): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        }.getOrElse {
            ensureInit()
            runCatching {
                PDDocument.load(file).use { it.numberOfPages }
            }.getOrDefault(0)
        }
    }

    suspend fun renderPage(
        file: File,
        pageIndex: Int,
        maxWidthPx: Int = 1200,
        darkInvert: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = maxWidthPx.toFloat() / page.width.coerceAtLeast(1)
                        val w = (page.width * scale).toInt().coerceIn(200, 2400)
                        val h = (page.height * scale).toInt().coerceIn(200, 3400)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        if (darkInvert) invertBitmap(bmp) else bmp
                    }
                }
            }
        }.getOrNull()
    }

    private fun invertBitmap(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = Color.alpha(p)
            val r = (255 - Color.red(p)).coerceIn(13, 240)
            val g = (255 - Color.green(p)).coerceIn(17, 240)
            val b = (255 - Color.blue(p)).coerceIn(23, 245)
            pixels[i] = Color.argb(a, r, g, b)
        }
        src.setPixels(pixels, 0, w, 0, 0, w, h)
        return src
    }

    suspend fun extractText(file: File, maxChars: Int = 24_000): String =
        withContext(Dispatchers.IO) {
            ensureInit()
            PDDocument.load(file).use { doc ->
                val stripper = PDFTextStripper()
                val text = stripper.getText(doc).orEmpty().trim()
                if (text.length > maxChars) text.take(maxChars) else text
            }
        }

    suspend fun searchPages(file: File, query: String): List<Int> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        ensureInit()
        val matches = mutableListOf<Int>()
        runCatching {
            PDDocument.load(file).use { doc ->
                val stripper = PDFTextStripper()
                val lower = query.lowercase()
                for (page in 1..doc.numberOfPages) {
                    stripper.startPage = page
                    stripper.endPage = page
                    if (stripper.getText(doc).orEmpty().lowercase().contains(lower)) {
                        matches.add(page - 1)
                    }
                }
            }
        }
        matches
    }

    suspend fun mergePdfs(sources: List<File>, destFile: File): Int = withContext(Dispatchers.IO) {
        ensureInit()
        val merger = PDFMergerUtility()
        merger.destinationFileName = destFile.absolutePath
        sources.filter { it.exists() }.forEach { merger.addSource(it) }
        merger.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
        getPageCount(destFile)
    }

    suspend fun splitPdf(
        source: File,
        fromPageOneBased: Int,
        toPageOneBased: Int,
        destFile: File
    ): Int = withContext(Dispatchers.IO) {
        ensureInit()
        PDDocument.load(source).use { src ->
            val total = src.numberOfPages
            val start = fromPageOneBased.coerceIn(1, total)
            val end = toPageOneBased.coerceIn(start, total)
            val splitter = Splitter().apply {
                setStartPage(start)
                setEndPage(end)
                setSplitAtPage(end - start + 1)
            }
            val splitDocs = splitter.split(src)
            val target = splitDocs.firstOrNull() ?: throw IllegalStateException("No pages extracted")
            target.use {
                it.save(destFile)
                it.numberOfPages
            }.also {
                splitDocs.drop(1).forEach { d -> runCatching { d.close() } }
            }
        }
    }

    suspend fun reorderPdf(
        source: File,
        newOrderZeroBased: List<Int>,
        destFile: File
    ): Int = withContext(Dispatchers.IO) {
        ensureInit()
        PDDocument.load(source).use { src ->
            PDDocument().use { dst ->
                for (idx in newOrderZeroBased) {
                    if (idx in 0 until src.numberOfPages) {
                        dst.importPage(src.getPage(idx))
                    }
                }
                dst.save(destFile)
                dst.numberOfPages
            }
        }
    }

    suspend fun imagesToPdf(bitmaps: List<Bitmap>, destFile: File): Int =
        withContext(Dispatchers.IO) {
            ensureInit()
            PDDocument().use { doc ->
                for (bmp in bitmaps) {
                    val pageRect = PDRectangle.A4
                    val page = PDPage(pageRect)
                    doc.addPage(page)
                    val pdImage = JPEGFactory.createFromImage(doc, bmp, 0.85f)
                    val margin = 24f
                    val availW = pageRect.width - margin * 2
                    val availH = pageRect.height - margin * 2
                    val ratio = minOf(availW / bmp.width.coerceAtLeast(1), availH / bmp.height.coerceAtLeast(1))
                    val drawW = bmp.width * ratio
                    val drawH = bmp.height * ratio
                    val x = (pageRect.width - drawW) / 2f
                    val y = (pageRect.height - drawH) / 2f
                    PDPageContentStream(doc, page).use { cs ->
                        cs.drawImage(pdImage, x, y, drawW, drawH)
                    }
                }
                doc.save(destFile)
                doc.numberOfPages
            }
        }

    suspend fun pdfToImages(source: File, outputDir: File, prefix: String): List<File> =
        withContext(Dispatchers.IO) {
            outputDir.mkdirs()
            val out = mutableListOf<File>()
            ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(
                                (page.width * 2).coerceAtMost(1800),
                                (page.height * 2).coerceAtMost(2400),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val f = File(outputDir, "${prefix}_p${i + 1}.jpg")
                            FileOutputStream(f).use { fos ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                            }
                            bmp.recycle()
                            out.add(f)
                        }
                    }
                }
            }
            out
        }

    suspend fun compressPdf(
        source: File,
        destFile: File,
        level: CompressionLevel
    ): CompressionResult = withContext(Dispatchers.IO) {
        ensureInit()
        val before = source.length()
        val quality = level.jpegQuality / 100f
        val tempOpt = File.createTempFile("wt_opt_", ".pdf", context.cacheDir)
        val tempRaster = File.createTempFile("wt_ras_", ".pdf", context.cacheDir)
        var pageCount = 1

        try {
            // Stage 1: Recompress oversized opaque embedded images while preserving crisp vector text
            val maxImgDim = when (level) {
                CompressionLevel.MAX -> 1400
                CompressionLevel.BALANCED -> 1850
                CompressionLevel.HIGH -> 2400
            }
            runCatching {
                PDDocument.load(source).use { doc ->
                    pageCount = doc.numberOfPages.coerceAtLeast(1)
                    for (page in doc.pages) {
                        val resources = page.resources ?: continue
                        val names = resources.xObjectNames?.toList().orEmpty()
                        for (name in names) {
                            runCatching {
                                val xObj = resources.getXObject(name)
                                if (xObj is PDImageXObject && !xObj.isStencil && xObj.softMask == null) {
                                    val origW = xObj.width
                                    val origH = xObj.height
                                    if (maxOf(origW, origH) >= 400) {
                                        val bmp = xObj.image ?: return@runCatching
                                        val longest = maxOf(bmp.width, bmp.height).coerceAtLeast(1)
                                        val targetSide = minOf(longest, maxImgDim)
                                        val scaled = if (longest > targetSide) {
                                            val r = targetSide.toFloat() / longest
                                            Bitmap.createScaledBitmap(
                                                bmp,
                                                (bmp.width * r).toInt().coerceAtLeast(1),
                                                (bmp.height * r).toInt().coerceAtLeast(1),
                                                true
                                            )
                                        } else bmp
                                        val replacement = JPEGFactory.createFromImage(doc, scaled, quality)
                                        resources.put(name, replacement)
                                        if (scaled !== bmp) scaled.recycle()
                                        bmp.recycle()
                                    }
                                }
                            }
                        }
                    }
                    doc.save(tempOpt)
                }
            }

            val optSize = if (tempOpt.exists()) tempOpt.length() else Long.MAX_VALUE
            if (optSize < (before * 0.85).toLong()) {
                tempOpt.copyTo(destFile, overwrite = true)
                return@withContext CompressionResult(destFile, before, destFile.length(), pageCount)
            }

            // Stage 2: High-DPI crisp page rasterization when PDF is image/path-heavy
            val targetMaxSide = when (level) {
                CompressionLevel.MAX -> 1750
                CompressionLevel.BALANCED -> 2200
                CompressionLevel.HIGH -> 2600
            }
            PDDocument().use { dst ->
                ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount.coerceAtLeast(1)
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val ratio = targetMaxSide.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1)
                                val w = (page.width * ratio).toInt().coerceIn(400, targetMaxSide)
                                val h = (page.height * ratio).toInt().coerceIn(400, targetMaxSide)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                val pdPage = PDPage(PDRectangle(page.width.toFloat(), page.height.toFloat()))
                                dst.addPage(pdPage)
                                val pdImg = JPEGFactory.createFromImage(dst, bmp, quality)
                                PDPageContentStream(dst, pdPage).use { cs ->
                                    cs.drawImage(pdImg, 0f, 0f, pdPage.mediaBox.width, pdPage.mediaBox.height)
                                }
                                bmp.recycle()
                            }
                        }
                        dst.save(tempRaster)
                    }
                }
            }

            val rasterSize = if (tempRaster.exists()) tempRaster.length() else Long.MAX_VALUE
            when {
                optSize < before && optSize <= rasterSize -> tempOpt.copyTo(destFile, overwrite = true)
                rasterSize < before -> tempRaster.copyTo(destFile, overwrite = true)
                optSize < Long.MAX_VALUE && optSize <= before * 1.02 -> tempOpt.copyTo(destFile, overwrite = true)
                else -> source.copyTo(destFile, overwrite = true)
            }

            CompressionResult(
                outputFile = destFile,
                beforeBytes = before,
                afterBytes = destFile.length(),
                pageCount = pageCount
            )
        } finally {
            runCatching { tempOpt.delete() }
            runCatching { tempRaster.delete() }
        }
    }

    suspend fun encryptPdf(source: File, destFile: File, password: String): Unit =
        withContext(Dispatchers.IO) {
            ensureInit()
            PDDocument.load(source).use { doc ->
                val access = AccessPermission().apply {
                    setCanPrint(true)
                    setCanExtractContent(false)
                }
                val policy = StandardProtectionPolicy(password, password, access).apply {
                    encryptionKeyLength = 128
                }
                doc.protect(policy)
                doc.save(destFile)
            }
        }

    suspend fun decryptPdf(source: File, destFile: File, password: String): Unit =
        withContext(Dispatchers.IO) {
            ensureInit()
            PDDocument.load(source, password).use { doc ->
                doc.isAllSecurityToBeRemoved = true
                doc.save(destFile)
            }
        }

    suspend fun exportEditedPdf(
        source: File,
        destFile: File,
        overlays: List<PdfAnnotationOverlay>,
        watermarkText: String?,
        addPageNumbers: Boolean
    ): Int = withContext(Dispatchers.IO) {
        ensureInit()
        PDDocument.load(source).use { doc ->
            val total = doc.numberOfPages
            val font = PDType1Font.HELVETICA_BOLD
            val bodyFont = PDType1Font.HELVETICA

            for (pageIdx in 0 until total) {
                val page = doc.getPage(pageIdx)
                val box = page.mediaBox
                val pageOverlays = overlays.filter { it.pageIndex == pageIdx }

                PDPageContentStream(
                    doc,
                    page,
                    PDPageContentStream.AppendMode.APPEND,
                    true,
                    true
                ).use { cs ->
                    if (!watermarkText.isNullOrBlank()) {
                        cs.saveGraphicsState()
                        cs.setNonStrokingColor(195, 195, 205)
                        cs.beginText()
                        cs.setFont(font, 34f)
                        cs.setTextMatrix(
                            com.tom_roush.pdfbox.util.Matrix.getRotateInstance(
                                Math.toRadians(35.0),
                                box.width * 0.2f,
                                box.height * 0.35f
                            )
                        )
                        cs.showText(sanitizePdfText(watermarkText))
                        cs.endText()
                        cs.restoreGraphicsState()
                    }

                    if (addPageNumbers) {
                        cs.beginText()
                        cs.setNonStrokingColor(90, 100, 115)
                        cs.setFont(bodyFont, 10f)
                        val label = "${pageIdx + 1} / $total"
                        cs.newLineAtOffset(box.width - 64f, 18f)
                        cs.showText(label)
                        cs.endText()
                    }

                    for (ov in pageOverlays) {
                        val px = ov.xFraction * box.width
                        val pyTop = ov.yFraction * box.height
                        val pw = ov.widthFraction * box.width
                        val ph = ov.heightFraction * box.height
                        val py = (box.height - pyTop - ph).coerceAtLeast(0f)

                        when (ov.type) {
                            OverlayType.REDACT -> {
                                cs.setNonStrokingColor(0, 0, 0)
                                cs.addRect(px, py, pw.coerceAtLeast(40f), ph.coerceAtLeast(18f))
                                cs.fill()
                            }
                            OverlayType.HIGHLIGHT -> {
                                cs.setNonStrokingColor(255, 232, 115)
                                cs.addRect(px, py, pw.coerceAtLeast(80f), 14f)
                                cs.fill()
                            }
                            OverlayType.UNDERLINE -> {
                                cs.setStrokingColor(18, 48, 85)
                                cs.setLineWidth(1.8f)
                                cs.moveTo(px, py)
                                cs.lineTo(px + pw.coerceAtLeast(80f), py)
                                cs.stroke()
                            }
                            OverlayType.STRIKE -> {
                                cs.setStrokingColor(190, 40, 40)
                                cs.setLineWidth(1.8f)
                                cs.moveTo(px, py + 7f)
                                cs.lineTo(px + pw.coerceAtLeast(80f), py + 7f)
                                cs.stroke()
                            }
                            OverlayType.STICKY_NOTE -> {
                                cs.setNonStrokingColor(255, 245, 190)
                                cs.addRect(px, py, pw.coerceAtLeast(120f), ph.coerceAtLeast(36f))
                                cs.fill()
                                cs.setStrokingColor(198, 146, 58)
                                cs.setLineWidth(1f)
                                cs.addRect(px, py, pw.coerceAtLeast(120f), ph.coerceAtLeast(36f))
                                cs.stroke()
                                cs.beginText()
                                cs.setNonStrokingColor(35, 35, 35)
                                cs.setFont(bodyFont, 10f)
                                cs.newLineAtOffset(px + 6f, py + ph.coerceAtLeast(36f) - 14f)
                                cs.showText(sanitizePdfText(ov.text.ifBlank { "Note" }.take(60)))
                                cs.endText()
                            }
                            OverlayType.TEXT -> {
                                cs.beginText()
                                cs.setNonStrokingColor(
                                    Color.red(ov.colorInt),
                                    Color.green(ov.colorInt),
                                    Color.blue(ov.colorInt)
                                )
                                cs.setFont(font, 13f)
                                cs.newLineAtOffset(px, (box.height - pyTop - 12f).coerceAtLeast(12f))
                                cs.showText(sanitizePdfText(ov.text.ifBlank { "Text" }.take(90)))
                                cs.endText()
                            }
                            OverlayType.SIGNATURE -> {
                                val path = ov.imagePath
                                if (!path.isNullOrBlank() && File(path).exists()) {
                                    val bmp = android.graphics.BitmapFactory.decodeFile(path)
                                    if (bmp != null) {
                                        val pdImg = LosslessFactory.createFromImage(doc, bmp)
                                        val boxW = pw.coerceAtLeast(24f)
                                        val boxH = ph.coerceAtLeast(24f)
                                        val imgRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
                                        val boxRatio = boxW / boxH
                                        val (drawW, drawH) = if (imgRatio > boxRatio) {
                                            boxW to (boxW / imgRatio)
                                        } else {
                                            (boxH * imgRatio) to boxH
                                        }
                                        val drawX = px + (boxW - drawW) / 2f
                                        val drawY = py + (boxH - drawH) / 2f
                                        cs.drawImage(pdImg, drawX, drawY, drawW, drawH)
                                        bmp.recycle()
                                    }
                                }
                            }
                            OverlayType.FREEHAND -> {
                                if (ov.points.size >= 2) {
                                    cs.setStrokingColor(
                                        Color.red(ov.colorInt),
                                        Color.green(ov.colorInt),
                                        Color.blue(ov.colorInt)
                                    )
                                    cs.setLineWidth(2.4f)
                                    val first = ov.points.first()
                                    cs.moveTo(first.first * box.width, box.height - first.second * box.height)
                                    for (pt in ov.points.drop(1)) {
                                        cs.lineTo(pt.first * box.width, box.height - pt.second * box.height)
                                    }
                                    cs.stroke()
                                }
                            }
                        }
                    }
                }
            }
            doc.save(destFile)
            total
        }
    }

    suspend fun generateStructuredPdf(
        title: String,
        subtitle: String,
        sections: List<Pair<String, String>>,
        footerNote: String,
        destFile: File,
        accentHex: String = "#123055"
    ): Int = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas
        val accent = Color.parseColor(accentHex)
        val gold = Color.parseColor("#C6923A")

        // Header bar
        val bgPaint = Paint().apply { color = accent }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 118f, bgPaint)
        val goldLine = Paint().apply { color = gold }
        canvas.drawRect(0f, 118f, pageWidth.toFloat(), 123f, goldLine)

        val titlePaint = TextPaint().apply {
            color = Color.WHITE
            textSize = 24f
            isAntiAlias = true
            isFakeBoldText = true
        }
        canvas.drawText(title, 36f, 58f, titlePaint)

        val subPaint = TextPaint().apply {
            color = Color.parseColor("#DCE6F5")
            textSize = 12.5f
            isAntiAlias = true
        }
        canvas.drawText(subtitle, 36f, 84f, subPaint)

        val brandPaint = TextPaint().apply {
            color = Color.parseColor("#F3DEB6")
            textSize = 11f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("WorkTil Document", pageWidth - 36f, 54f, brandPaint)

        var cursorY = 152f
        val labelPaint = TextPaint().apply {
            color = accent
            textSize = 11.5f
            isAntiAlias = true
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 12f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
        }

        for ((heading, body) in sections) {
            if (cursorY > pageHeight - 90f) break
            val contentWidth = pageWidth - 72
            val layout = StaticLayout.Builder.obtain(
                body.ifBlank { "-" },
                0,
                body.ifBlank { "-" }.length,
                bodyPaint,
                contentWidth - 24
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.0f)
                .build()

            val cardHeight = layout.height + 42f
            val rect = RectF(36f, cursorY, (pageWidth - 36).toFloat(), cursorY + cardHeight)
            canvas.drawRoundRect(rect, 8f, 8f, boxPaint)
            canvas.drawRoundRect(rect, 8f, 8f, Paint(dividerPaint).apply { style = Paint.Style.STROKE })

            canvas.drawText(heading.uppercase(), 48f, cursorY + 21f, labelPaint)
            canvas.save()
            canvas.translate(48f, cursorY + 30f)
            layout.draw(canvas)
            canvas.restore()

            cursorY += cardHeight + 14f
        }

        val footPaint = TextPaint().apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            isAntiAlias = true
        }
        canvas.drawLine(36f, pageHeight - 54f, (pageWidth - 36).toFloat(), pageHeight - 54f, dividerPaint)
        canvas.drawText(footerNote, 36f, pageHeight - 34f, footPaint)

        pdf.finishPage(page)
        FileOutputStream(destFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        1
    }

    private fun sanitizePdfText(input: String): String {
        return input.replace(Regex("[^\\x20-\\x7E]"), " ")
    }
}
