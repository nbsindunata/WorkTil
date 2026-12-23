package com.example.core.engines

import com.example.core.data.DocType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ZipItemInfo(
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

data class DocumentPreviewContent(
    val title: String,
    val textContent: String,
    val zipEntries: List<ZipItemInfo> = emptyList(),
    val tableRows: List<List<String>> = emptyList(),
    val note: String? = null
)

class DocumentReaderEngine {
    suspend fun readPreview(file: File, docType: DocType): DocumentPreviewContent =
        withContext(Dispatchers.IO) {
            if (!file.exists()) {
                return@withContext DocumentPreviewContent(file.name, "", note = "File not found")
            }
            runCatching {
                when (docType) {
                    DocType.TXT -> DocumentPreviewContent(
                        title = file.name,
                        textContent = file.readText(Charsets.UTF_8).take(40_000)
                    )
                    DocType.CSV -> {
                        val raw = file.readText(Charsets.UTF_8).take(40_000)
                        val rows = raw.lines()
                            .filter { it.isNotBlank() }
                            .take(100)
                            .map { line -> line.split(',', ';').map { it.trim().trim('"') } }
                        DocumentPreviewContent(
                            title = file.name,
                            textContent = raw,
                            tableRows = rows
                        )
                    }
                    DocType.DOCX -> readDocxText(file)
                    DocType.XLSX -> readXlsxSummary(file)
                    DocType.PPTX -> readPptxText(file)
                    DocType.ZIP -> readZipArchive(file)
                    else -> DocumentPreviewContent(
                        title = file.name,
                        textContent = "",
                        note = "Use Open Externally or Convert to view this format."
                    )
                }
            }.getOrElse { err ->
                DocumentPreviewContent(
                    title = file.name,
                    textContent = "",
                    note = "Preview unavailable: ${err.localizedMessage ?: "unsupported binary format"}"
                )
            }
        }

    private fun readDocxText(file: File): DocumentPreviewContent {
        var xml = ""
        ZipInputStream(FileInputStream(file)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    xml = zis.bufferedReader(Charsets.UTF_8).readText()
                    break
                }
                entry = zis.nextEntry
            }
        }
        val cleaned = if (xml.isNotBlank()) {
            xml.replace(Regex("</w:p>"), "\n")
                .replace(Regex("<w:tab/>"), "\t")
                .replace(Regex("<[^>]+>"), "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .trim()
        } else {
            ""
        }
        return DocumentPreviewContent(
            title = file.name,
            textContent = cleaned.take(40_000),
            note = if (cleaned.isBlank()) "Legacy binary .doc files require an external Office viewer." else null
        )
    }

    private fun readXlsxSummary(file: File): DocumentPreviewContent {
        val sharedStrings = mutableListOf<String>()
        var sheetXml = ""
        ZipInputStream(FileInputStream(file)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> {
                        val content = zis.bufferedReader(Charsets.UTF_8).readText()
                        Regex("<t[^>]*>(.*?)</t>", RegexOption.DOT_MATCHES_ALL)
                            .findAll(content)
                            .forEach { sharedStrings.add(it.groupValues[1].trim()) }
                    }
                    "xl/worksheets/sheet1.xml" -> {
                        sheetXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
                entry = zis.nextEntry
            }
        }
        val rows = mutableListOf<List<String>>()
        if (sheetXml.isNotBlank()) {
            Regex("<row[^>]*>(.*?)</row>", RegexOption.DOT_MATCHES_ALL)
                .findAll(sheetXml)
                .take(80)
                .forEach { rowMatch ->
                    val cells = mutableListOf<String>()
                    Regex("<c([^>]*)>(.*?)</c>", RegexOption.DOT_MATCHES_ALL)
                        .findAll(rowMatch.groupValues[1])
                        .forEach { cellMatch ->
                            val attrs = cellMatch.groupValues[1]
                            val body = cellMatch.groupValues[2]
                            val value = Regex("<v>(.*?)</v>").find(body)?.groupValues?.get(1).orEmpty()
                            val cellText = if (attrs.contains("t=\"s\"")) {
                                value.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            } else {
                                value
                            }
                            cells.add(cellText)
                        }
                    if (cells.isNotEmpty()) rows.add(cells)
                }
        }
        val text = if (rows.isNotEmpty()) {
            rows.joinToString("\n") { it.joinToString(" | ") }
        } else {
            sharedStrings.joinToString("\n")
        }
        return DocumentPreviewContent(
            title = file.name,
            textContent = text.take(40_000),
            tableRows = rows,
            note = if (text.isBlank()) "Legacy binary .xls files require an external spreadsheet app." else null
        )
    }

    private fun readPptxText(file: File): DocumentPreviewContent {
        val slides = mutableListOf<Pair<Int, String>>()
        ZipInputStream(FileInputStream(file)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val match = Regex("ppt/slides/slide(\\d+)\\.xml").matchEntire(entry.name)
                if (match != null) {
                    val idx = match.groupValues[1].toIntOrNull() ?: 0
                    val xml = zis.bufferedReader(Charsets.UTF_8).readText()
                    val text = Regex("<a:t>(.*?)</a:t>", RegexOption.DOT_MATCHES_ALL)
                        .findAll(xml)
                        .map { it.groupValues[1].trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString("\n")
                    slides.add(idx to text)
                }
                entry = zis.nextEntry
            }
        }
        val joined = slides.sortedBy { it.first }
            .joinToString("\n\n") { (num, body) -> "--- Slide $num ---\n$body" }
        return DocumentPreviewContent(
            title = file.name,
            textContent = joined.take(40_000),
            note = if (joined.isBlank()) "Legacy binary .ppt files require an external presentation app." else null
        )
    }

    private fun readZipArchive(file: File): DocumentPreviewContent {
        val entries = mutableListOf<ZipItemInfo>()
        runCatching {
            ZipInputStream(FileInputStream(file)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null && entries.size < 200) {
                    entries.add(
                        ZipItemInfo(
                            name = entry.name,
                            sizeBytes = entry.size.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory
                        )
                    )
                    entry = zis.nextEntry
                }
            }
        }
        return DocumentPreviewContent(
            title = file.name,
            textContent = entries.joinToString("\n") { it.name },
            zipEntries = entries,
            note = if (entries.isEmpty()) "Archive is empty or uses RAR/7z compression." else null
        )
    }

    suspend fun createZipArchive(files: List<File>, destZip: File): Long =
        withContext(Dispatchers.IO) {
            ZipOutputStream(FileOutputStream(destZip)).use { zos ->
                files.filter { it.exists() }.forEach { f ->
                    zos.putNextEntry(ZipEntry(f.name))
                    FileInputStream(f).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            destZip.length()
        }

    suspend fun writeTextToFile(text: String, destFile: File): File = withContext(Dispatchers.IO) {
        destFile.writeText(text, Charsets.UTF_8)
        destFile
    }
}
