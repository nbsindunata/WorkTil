package com.worktil.desktop

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.apache.pdfbox.io.MemoryUsageSetting
import org.apache.pdfbox.multipdf.PDFMergerUtility
import org.apache.pdfbox.multipdf.Splitter
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.encryption.AccessPermission
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.text.PDFTextStripper
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

enum class DeskCompression(val label: String, val quality: Float, val scale: Float) {
    MAX("Kecil / Maksimal", 0.68f, 0.80f),
    BALANCED("Seimbang", 0.82f, 0.92f),
    HIGH("Tinggi", 0.92f, 1.0f)
}

object DesktopEngines {
    fun getPdfPageCount(file: File): Int =
        PDDocument.load(file).use { it.numberOfPages }

    fun renderPdfPage(file: File, pageIndex: Int, dpi: Float = 130f, darkInvert: Boolean = false): BufferedImage {
        PDDocument.load(file).use { doc ->
            val safeIdx = pageIndex.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0))
            val img = PDFRenderer(doc).renderImageWithDPI(safeIdx, dpi)
            return if (darkInvert) invertImage(img) else img
        }
    }

    private fun invertImage(src: BufferedImage): BufferedImage {
        val out = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until src.height) {
            for (x in 0 until src.width) {
                val rgb = src.getRGB(x, y)
                val a = (rgb ushr 24) and 0xFF
                val r = (255 - ((rgb ushr 16) and 0xFF)).coerceIn(13, 240)
                val g = (255 - ((rgb ushr 8) and 0xFF)).coerceIn(17, 240)
                val b = (255 - (rgb and 0xFF)).coerceIn(23, 245)
                out.setRGB(x, y, (a shl 24) or (r shl 16) or (g shl 8) or b)
            }
        }
        return out
    }

    fun extractPdfText(file: File): String =
        PDDocument.load(file).use { PDFTextStripper().getText(it).orEmpty().trim() }

    fun mergePdfs(sources: List<File>, dest: File): Int {
        val merger = PDFMergerUtility()
        merger.destinationFileName = dest.absolutePath
        sources.forEach { merger.addSource(it) }
        merger.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
        return getPdfPageCount(dest)
    }

    fun splitPdf(source: File, fromOneBased: Int, toOneBased: Int, dest: File): Int {
        PDDocument.load(source).use { src ->
            val total = src.numberOfPages
            val start = fromOneBased.coerceIn(1, total)
            val end = toOneBased.coerceIn(start, total)
            val splitter = Splitter().apply {
                setStartPage(start)
                setEndPage(end)
                setSplitAtPage(end - start + 1)
            }
            val list = splitter.split(src)
            val first = list.firstOrNull() ?: error("No pages extracted")
            try {
                first.save(dest)
                return first.numberOfPages
            } finally {
                list.forEach { runCatching { it.close() } }
            }
        }
    }

    fun reorderPdf(source: File, newOrderZeroBased: List<Int>, dest: File): Int {
        PDDocument.load(source).use { src ->
            PDDocument().use { dst ->
                newOrderZeroBased.filter { it in 0 until src.numberOfPages }.forEach { idx ->
                    dst.importPage(src.getPage(idx))
                }
                dst.save(dest)
                return dst.numberOfPages
            }
        }
    }

    fun encryptPdf(source: File, dest: File, password: String) {
        PDDocument.load(source).use { doc ->
            val ap = AccessPermission().apply {
                setCanPrint(true)
                setCanExtractContent(false)
            }
            val policy = StandardProtectionPolicy(password, password, ap).apply {
                encryptionKeyLength = 128
            }
            doc.protect(policy)
            doc.save(dest)
        }
    }

    fun decryptPdf(source: File, dest: File, password: String) {
        PDDocument.load(source, password).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            doc.save(dest)
        }
    }

    fun compressPdf(source: File, dest: File, level: DeskCompression): Pair<Long, Long> {
        val before = source.length()
        PDDocument.load(source).use { src ->
            val renderer = PDFRenderer(src)
            PDDocument().use { dst ->
                val dpi = (210f * level.scale).coerceIn(145f, 210f)
                for (i in 0 until src.numberOfPages) {
                    val bmp = renderer.renderImageWithDPI(i, dpi)
                    val box = src.getPage(i).mediaBox
                    val page = PDPage(PDRectangle(box.width, box.height))
                    dst.addPage(page)
                    val pdImg = JPEGFactory.createFromImage(dst, bmp, level.quality)
                    PDPageContentStream(dst, page).use { cs ->
                        cs.drawImage(pdImg, 0f, 0f, box.width, box.height)
                    }
                }
                dst.save(dest)
            }
        }
        return before to dest.length()
    }

    fun compressImage(source: File, dest: File, level: DeskCompression): Pair<Long, Long> {
        val before = source.length()
        val src = ImageIO.read(source) ?: error("Unsupported image format")
        val w = (src.width * level.scale).toInt().coerceAtLeast(240)
        val h = (src.height * level.scale).toInt().coerceAtLeast(240)
        val scaled = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        val g = scaled.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.color = Color.WHITE
        g.fillRect(0, 0, w, h)
        g.drawImage(src, 0, 0, w, h, null)
        g.dispose()

        val writer = ImageIO.getImageWritersByFormatName("jpg").next()
        val param = writer.defaultWriteParam.apply {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = level.quality
        }
        ImageIO.createImageOutputStream(dest).use { ios ->
            writer.output = ios
            writer.write(null, IIOImage(scaled, null, null), param)
        }
        writer.dispose()
        return before to dest.length()
    }

    fun imagesToPdf(files: List<File>, dest: File): Int {
        PDDocument().use { doc ->
            files.forEach { f ->
                val img = ImageIO.read(f) ?: return@forEach
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                val pdImg = JPEGFactory.createFromImage(doc, img, 0.85f)
                val margin = 24f
                val aw = page.mediaBox.width - margin * 2
                val ah = page.mediaBox.height - margin * 2
                val r = minOf(aw / img.width.coerceAtLeast(1), ah / img.height.coerceAtLeast(1))
                val dw = img.width * r
                val dh = img.height * r
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(pdImg, (page.mediaBox.width - dw) / 2f, (page.mediaBox.height - dh) / 2f, dw, dh)
                }
            }
            doc.save(dest)
            return doc.numberOfPages
        }
    }

    fun stampSignatureOnPdf(
        sourcePdf: File,
        sigImage: BufferedImage,
        pageIndexOneBased: Int,
        xFraction: Float,
        yFractionFromBottom: Float,
        widthFraction: Float,
        destPdf: File
    ) {
        PDDocument.load(sourcePdf).use { doc ->
            val page = doc.getPage((pageIndexOneBased - 1).coerceIn(0, doc.numberOfPages - 1))
            val box = page.mediaBox
            val pdImg = LosslessFactory.createFromImage(doc, sigImage)
            val w = (box.width * widthFraction).coerceAtLeast(80f)
            val h = w * (sigImage.height.toFloat() / sigImage.width.coerceAtLeast(1))
            val x = (box.width * xFraction).coerceIn(8f, (box.width - w).coerceAtLeast(8f))
            val y = (box.height * yFractionFromBottom).coerceIn(8f, (box.height - h).coerceAtLeast(8f))
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.drawImage(pdImg, x, y, w, h)
            }
            doc.save(destPdf)
        }
    }

    fun removeWhiteBackground(src: BufferedImage, threshold: Int = 212): BufferedImage {
        val out = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until src.height) {
            for (x in 0 until src.width) {
                val rgb = src.getRGB(x, y)
                val r = (rgb ushr 16) and 0xFF
                val g = (rgb ushr 8) and 0xFF
                val b = rgb and 0xFF
                val lum = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
                if (lum >= threshold) {
                    out.setRGB(x, y, 0x00000000)
                } else {
                    val alpha = ((threshold - lum) * 3).coerceIn(120, 255)
                    out.setRGB(x, y, (alpha shl 24) or (r shl 16) or (g shl 8) or b)
                }
            }
        }
        return out
    }

    fun renderTypedSignature(name: String, colorHex: Int = 0x123055): BufferedImage {
        val img = BufferedImage(900, 280, BufferedImage.TYPE_INT_ARGB)
        val g: Graphics2D = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = Color(colorHex)
        g.font = Font("Serif", Font.ITALIC or Font.BOLD, 96)
        val fm = g.fontMetrics
        val x = (img.width - fm.stringWidth(name)) / 2
        val y = (img.height - fm.height) / 2 + fm.ascent
        g.drawString(name, x.coerceAtLeast(16), y)
        g.dispose()
        return img
    }

    fun createTemplatePdf(
        title: String,
        subtitle: String,
        sections: List<Pair<String, String>>,
        dest: File
    ) {
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            val box = page.mediaBox
            PDPageContentStream(doc, page).use { cs ->
                cs.setNonStrokingColor(18, 48, 85)
                cs.addRect(0f, box.height - 96f, box.width, 96f)
                cs.fill()
                cs.setNonStrokingColor(198, 146, 58)
                cs.addRect(0f, box.height - 101f, box.width, 5f)
                cs.fill()

                cs.beginText()
                cs.setNonStrokingColor(255, 255, 255)
                cs.setFont(PDType1Font.HELVETICA_BOLD, 22f)
                cs.newLineAtOffset(36f, box.height - 46f)
                cs.showText(cleanAscii(title))
                cs.endText()

                cs.beginText()
                cs.setNonStrokingColor(220, 232, 248)
                cs.setFont(PDType1Font.HELVETICA, 11f)
                cs.newLineAtOffset(36f, box.height - 70f)
                cs.showText(cleanAscii(subtitle))
                cs.endText()

                var cursorY = box.height - 134f
                sections.forEach { (heading, body) ->
                    if (cursorY < 80f) return@forEach
                    cs.beginText()
                    cs.setNonStrokingColor(18, 48, 85)
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 10.5f)
                    cs.newLineAtOffset(36f, cursorY)
                    cs.showText(cleanAscii(heading.uppercase()))
                    cs.endText()
                    cursorY -= 16f

                    val lines = cleanAscii(body.ifBlank { "-" }).chunked(86).take(12)
                    lines.forEach { line ->
                        cs.beginText()
                        cs.setNonStrokingColor(30, 41, 59)
                        cs.setFont(PDType1Font.HELVETICA, 11f)
                        cs.newLineAtOffset(36f, cursorY)
                        cs.showText(line)
                        cs.endText()
                        cursorY -= 14f
                    }
                    cursorY -= 12f
                }

                cs.beginText()
                cs.setNonStrokingColor(100, 116, 139)
                cs.setFont(PDType1Font.HELVETICA, 9.5f)
                cs.newLineAtOffset(36f, 34f)
                cs.showText("Generated offline by WorkTil for Windows")
                cs.endText()
            }
            doc.save(dest)
        }
    }

    fun readDocumentText(file: File): String {
        val ext = file.extension.lowercase()
        return when (ext) {
            "pdf" -> extractPdfText(file)
            "txt", "md", "csv", "log" -> file.readText(Charsets.UTF_8).take(40_000)
            "docx" -> extractZipXmlText(file, "word/document.xml", "</w:p>")
            "pptx" -> extractPptxSlides(file)
            "zip" -> listZipEntries(file)
            else -> "Preview format .$ext is not supported inline."
        }
    }

    private fun extractZipXmlText(file: File, targetEntry: String, breakTag: String): String {
        var xml = ""
        ZipInputStream(FileInputStream(file)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (e.name == targetEntry) {
                    xml = zis.bufferedReader(Charsets.UTF_8).readText()
                    break
                }
                e = zis.nextEntry
            }
        }
        return xml.replace(breakTag, "\n").replace(Regex("<[^>]+>"), "").trim().take(40_000)
    }

    private fun extractPptxSlides(file: File): String {
        val slides = mutableListOf<Pair<Int, String>>()
        ZipInputStream(FileInputStream(file)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                val m = Regex("ppt/slides/slide(\\d+)\\.xml").matchEntire(e.name)
                if (m != null) {
                    val xml = zis.bufferedReader(Charsets.UTF_8).readText()
                    val t = Regex("<a:t>(.*?)</a:t>", RegexOption.DOT_MATCHES_ALL)
                        .findAll(xml).joinToString("\n") { it.groupValues[1].trim() }
                    slides.add((m.groupValues[1].toIntOrNull() ?: 0) to t)
                }
                e = zis.nextEntry
            }
        }
        return slides.sortedBy { it.first }.joinToString("\n\n") { "--- Slide ${it.first} ---\n${it.second}" }
    }

    private fun listZipEntries(file: File): String {
        val lines = mutableListOf<String>()
        ZipInputStream(FileInputStream(file)).use { zis ->
            var e = zis.nextEntry
            while (e != null && lines.size < 200) {
                lines.add("${e.name}  (${formatBytes(e.size.coerceAtLeast(0))})")
                e = zis.nextEntry
            }
        }
        return lines.joinToString("\n")
    }

    fun packZip(files: List<File>, destZip: File) {
        ZipOutputStream(FileOutputStream(destZip)).use { zos ->
            files.filter { it.exists() }.forEach { f ->
                zos.putNextEntry(ZipEntry(f.name))
                FileInputStream(f).use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

    fun generateQrOrBarcode(content: String, isQr: Boolean): BufferedImage? {
        if (content.isBlank()) return null
        val w = if (isQr) 520 else 720
        val h = if (isQr) 520 else 220
        val fmt = if (isQr) BarcodeFormat.QR_CODE else BarcodeFormat.CODE_128
        val matrix = MultiFormatWriter().encode(content, fmt, w, h)
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until h) {
            for (x in 0 until w) {
                img.setRGB(x, y, if (matrix.get(x, y)) 0x123055 else 0xFFFFFF)
            }
        }
        return img
    }

    fun decodeCodeFromImage(file: File): String? {
        val img = ImageIO.read(file) ?: return null
        val pixels = IntArray(img.width * img.height)
        img.getRGB(0, 0, img.width, img.height, pixels, 0, img.width)
        val src = RGBLuminanceSource(img.width, img.height, pixels)
        return runCatching { MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(src))).text }.getOrNull()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        return String.format("%.2f MB", kb / 1024.0)
    }

    private fun cleanAscii(s: String): String =
        s.replace("\r", "").replace("\n", " ").replace(Regex("[^\\x20-\\x7E]"), " ")
}
