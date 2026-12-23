package com.worktil.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.awt.Color as AwtColor
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import javax.imageio.ImageIO

@Composable
fun DesktopCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun DesktopHomeView(
    lang: DesktopLang,
    recentFiles: List<File>,
    onNavigate: (String) -> Unit,
    onOpenFile: (File) -> Unit
) {
    val isId = lang == DesktopLang.ID
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isId) "WorkTil untuk Windows · Offline-First" else "WorkTil for Windows · Offline-First",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    if (isId) "Produktivitas Dokumen Lengkap di Desktop" else "Complete Document Productivity on Desktop",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isId) "Penampil PDF/Office, tanda tangan digital, kompresor, merge/split, enkripsi, template kerja, dan utilitas harian — tanpa iklan."
                    else "PDF/Office viewer, e-Signature, compressor, merge/split, encryption, work templates, and daily utilities — ad-free.",
                    color = Color(0xFFDCE7F5),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onNavigate("viewer") },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) { Text(if (isId) "Buka Dokumen" else "Open Document", color = Color.White) }
                    OutlinedButton(
                        onClick = { onNavigate("pdf_tools") },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                    ) { Text(if (isId) "Alat PDF" else "PDF Tools", color = Color.White) }
                    OutlinedButton(
                        onClick = { onNavigate("signature") },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                    ) { Text(if (isId) "Tanda Tangan" else "e-Signature", color = Color.White) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            QuickDesktopTile(
                title = if (isId) "Konversi & Kompres" else "Convert & Compress",
                subtitle = "PDF, JPG, Merge, Split, AES",
                icon = Icons.Outlined.Compress,
                onClick = { onNavigate("pdf_tools") },
                modifier = Modifier.weight(1f)
            )
            QuickDesktopTile(
                title = if (isId) "Template Kerja" else "Work Templates",
                subtitle = "Invoice, Kwitansi, CV, BAST",
                icon = Icons.Outlined.Description,
                onClick = { onNavigate("templates") },
                modifier = Modifier.weight(1f)
            )
            QuickDesktopTile(
                title = if (isId) "Utilitas Cepat" else "Quick Tools",
                subtitle = "PPN/PPh, QR, Batch ZIP",
                icon = Icons.Outlined.Calculate,
                onClick = { onNavigate("quick") },
                modifier = Modifier.weight(1f)
            )
        }

        DesktopCard {
            Text(
                if (isId) "File Dibuka Sesi Ini (${recentFiles.size})" else "Session Recent Files (${recentFiles.size})",
                style = MaterialTheme.typography.titleMedium
            )
            if (recentFiles.isEmpty()) {
                Text(
                    if (isId) "Belum ada file yang dibuka. Klik 'Buka Dokumen' untuk mulai." else "No files opened yet. Click 'Open Document' to begin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                recentFiles.take(8).forEach { f ->
                    Surface(
                        onClick = { onOpenFile(f) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(f.name, fontWeight = FontWeight.Medium)
                            Text(DesktopEngines.formatBytes(f.length()), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDesktopTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun DesktopViewerView(
    lang: DesktopLang,
    initialFile: File?,
    onFileOpened: (File) -> Unit,
    onNotify: (String) -> Unit
) {
    val isId = lang == DesktopLang.ID
    var file by remember(initialFile) { mutableStateOf(initialFile) }
    var pageIndex by remember { mutableStateOf(0) }
    var pageCount by remember { mutableStateOf(1) }
    var darkRead by remember { mutableStateOf(false) }
    var renderedPdf by remember { mutableStateOf<BufferedImage?>(null) }
    var textPreview by remember { mutableStateOf("") }

    LaunchedEffect(file, pageIndex, darkRead) {
        val f = file ?: return@LaunchedEffect
        runCatching {
            when (f.extension.lowercase()) {
                "pdf" -> {
                    pageCount = DesktopEngines.getPdfPageCount(f).coerceAtLeast(1)
                    renderedPdf = DesktopEngines.renderPdfPage(f, pageIndex, 130f, darkRead)
                    textPreview = ""
                }
                "png", "jpg", "jpeg", "webp" -> {
                    renderedPdf = ImageIO.read(f)
                    textPreview = ""
                }
                else -> {
                    renderedPdf = null
                    textPreview = DesktopEngines.readDocumentText(f)
                }
            }
        }.onFailure { onNotify("Error: ${it.localizedMessage}") }
    }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(file?.name ?: if (isId) "Penampil Dokumen Universal" else "Universal Document Viewer", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = darkRead,
                    onClick = { darkRead = !darkRead },
                    label = { Text(if (isId) "Mode Baca Gelap" else "Dark Read") }
                )
                Button(onClick = {
                    DesktopFileDialogs.pickSingleFile()?.let {
                        file = it
                        pageIndex = 0
                        onFileOpened(it)
                    }
                }) { Text(if (isId) "Pilih File" else "Open File") }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (darkRead) Color(0xFF0D1117) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            val bmp = renderedPdf
            when {
                bmp != null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Image(
                            bitmap = bmp.toComposeImageBitmap(),
                            contentDescription = file?.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                textPreview.isNotBlank() -> {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                        Text(textPreview, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (isId) "Mendukung PDF, DOCX, PPTX, TXT, CSV, ZIP, PNG/JPG"
                            else "Supports PDF, DOCX, PPTX, TXT, CSV, ZIP, PNG/JPG",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (file?.extension?.lowercase() == "pdf" && pageCount > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Prev")
                }
                Text("${pageIndex + 1} / $pageCount", fontFamily = FontFamily.Monospace)
                IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next")
                }
            }
        }
    }
}

@Composable
fun DesktopPdfToolsView(lang: DesktopLang, onNotify: (String) -> Unit) {
    val isId = lang == DesktopLang.ID
    var level by remember { mutableStateOf(DeskCompression.BALANCED) }
    var fromPage by remember { mutableStateOf("1") }
    var toPage by remember { mutableStateOf("1") }
    var reorderInput by remember { mutableStateOf("1,2") }
    var pdfPassword by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(if (isId) "Alat PDF, Konversi & Keamanan" else "PDF Tools, Converter & Security", style = MaterialTheme.typography.headlineSmall)

        DesktopCard {
            Text(if (isId) "Kompresor Pintar (PDF / Gambar)" else "Smart Compressor (PDF / Image)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeskCompression.entries.forEach { lvl ->
                    FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    val src = DesktopFileDialogs.pickSingleFile("Select PDF") ?: return@Button
                    val dst = DesktopFileDialogs.saveFile("Save Compressed PDF", "${src.nameWithoutExtension}_${level.name.lowercase()}.pdf") ?: return@Button
                    runCatching {
                        val (before, after) = DesktopEngines.compressPdf(src, dst, level)
                        val saved = ((before - after) * 100.0 / before.coerceAtLeast(1)).toInt()
                        statusText = "PDF: ${DesktopEngines.formatBytes(before)} → ${DesktopEngines.formatBytes(after)} ($saved%)"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Kompres PDF" else "Compress PDF") }

                OutlinedButton(onClick = {
                    val src = DesktopFileDialogs.pickSingleFile("Select Image") ?: return@OutlinedButton
                    val dst = DesktopFileDialogs.saveFile("Save Compressed JPG", "${src.nameWithoutExtension}_compressed.jpg") ?: return@OutlinedButton
                    runCatching {
                        val (before, after) = DesktopEngines.compressImage(src, dst, level)
                        statusText = "IMG: ${DesktopEngines.formatBytes(before)} → ${DesktopEngines.formatBytes(after)}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Kompres Gambar" else "Compress Image") }
            }
        }

        DesktopCard {
            Text(if (isId) "Gabung, Pisah, Urutkan & Konversi" else "Merge, Split, Reorder & Convert", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    val files = DesktopFileDialogs.pickMultipleFiles("Select PDFs to Merge")
                    if (files.size < 2) { onNotify("Select at least 2 PDF files."); return@Button }
                    val dst = DesktopFileDialogs.saveFile("Save Merged PDF", "WorkTil_Merged.pdf") ?: return@Button
                    runCatching {
                        val pages = DesktopEngines.mergePdfs(files, dst)
                        statusText = "Merged ${files.size} PDFs ($pages pages) → ${dst.name}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Gabung PDF" else "Merge PDF") }

                OutlinedButton(onClick = {
                    val imgs = DesktopFileDialogs.pickMultipleFiles("Select Images")
                    if (imgs.isEmpty()) return@OutlinedButton
                    val dst = DesktopFileDialogs.saveFile("Save PDF", "Images_WorkTil.pdf") ?: return@OutlinedButton
                    runCatching {
                        val pages = DesktopEngines.imagesToPdf(imgs, dst)
                        statusText = "Created PDF ($pages pages) → ${dst.name}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Gambar → PDF" else "Images → PDF") }

                OutlinedButton(onClick = {
                    val src = DesktopFileDialogs.pickSingleFile("Select PDF") ?: return@OutlinedButton
                    val dst = DesktopFileDialogs.saveFile("Save TXT", "${src.nameWithoutExtension}.txt") ?: return@OutlinedButton
                    runCatching {
                        dst.writeText(DesktopEngines.extractPdfText(src), Charsets.UTF_8)
                        statusText = "Exported TXT → ${dst.name}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text("PDF → TXT") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(fromPage, { fromPage = it.filter(Char::isDigit) }, label = { Text("From") }, singleLine = true, modifier = Modifier.width(96.dp))
                OutlinedTextField(toPage, { toPage = it.filter(Char::isDigit) }, label = { Text("To") }, singleLine = true, modifier = Modifier.width(96.dp))
                Button(onClick = {
                    val src = DesktopFileDialogs.pickSingleFile("Select PDF") ?: return@Button
                    val dst = DesktopFileDialogs.saveFile("Save Split PDF", "${src.nameWithoutExtension}_split.pdf") ?: return@Button
                    runCatching {
                        val p = DesktopEngines.splitPdf(src, fromPage.toIntOrNull() ?: 1, toPage.toIntOrNull() ?: 1, dst)
                        statusText = "Extracted $p pages → ${dst.name}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Pisah PDF" else "Split PDF") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(reorderInput, { reorderInput = it }, label = { Text("Order (e.g. 3,1,2)") }, singleLine = true, modifier = Modifier.width(200.dp))
                OutlinedButton(onClick = {
                    val src = DesktopFileDialogs.pickSingleFile("Select PDF") ?: return@OutlinedButton
                    val order = reorderInput.split(',').mapNotNull { it.trim().toIntOrNull()?.minus(1) }
                    val dst = DesktopFileDialogs.saveFile("Save Reordered PDF", "${src.nameWithoutExtension}_reordered.pdf") ?: return@OutlinedButton
                    runCatching {
                        val p = DesktopEngines.reorderPdf(src, order, dst)
                        statusText = "Reordered ($p pages) → ${dst.name}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Urutkan Ulang" else "Reorder") }
            }
        }

        DesktopCard {
            Text(if (isId) "Enkripsi & Dekripsi PDF (AES-128)" else "Encrypt & Decrypt PDF (AES-128)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = pdfPassword,
                    onValueChange = { pdfPassword = it },
                    label = { Text(if (isId) "Kata Sandi" else "Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.width(260.dp)
                )
                Button(onClick = {
                    if (pdfPassword.length < 3) { onNotify("Min 3 chars"); return@Button }
                    val src = DesktopFileDialogs.pickSingleFile("Select PDF") ?: return@Button
                    val dst = DesktopFileDialogs.saveFile("Save Encrypted PDF", "${src.nameWithoutExtension}_locked.pdf") ?: return@Button
                    runCatching {
                        DesktopEngines.encryptPdf(src, dst, pdfPassword)
                        statusText = "Encrypted → ${dst.name}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Kunci PDF" else "Encrypt") }

                OutlinedButton(onClick = {
                    val src = DesktopFileDialogs.pickSingleFile("Select Locked PDF") ?: return@OutlinedButton
                    val dst = DesktopFileDialogs.saveFile("Save Unlocked PDF", "${src.nameWithoutExtension}_unlocked.pdf") ?: return@OutlinedButton
                    runCatching {
                        DesktopEngines.decryptPdf(src, dst, pdfPassword)
                        statusText = "Unlocked → ${dst.name}"
                        onNotify(statusText)
                    }.onFailure { onNotify("Wrong password / Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Buka Sandi" else "Decrypt") }
            }
        }

        if (statusText.isNotBlank()) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(statusText, modifier = Modifier.padding(14.dp), fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun DesktopSignatureView(lang: DesktopLang, onNotify: (String) -> Unit) {
    val isId = lang == DesktopLang.ID
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val active = remember { mutableStateListOf<Offset>() }
    var typedName by remember { mutableStateOf("") }
    var savedSig by remember { mutableStateOf<BufferedImage?>(null) }
    var stampPage by remember { mutableStateOf("1") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(if (isId) "Studio Tanda Tangan Digital" else "Digital Signature Studio", style = MaterialTheme.typography.headlineSmall)

        DesktopCard {
            Text(if (isId) "Gambar dengan Mouse / Stylus" else "Draw with Mouse / Stylus", style = MaterialTheme.typography.titleMedium)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { active.clear(); active.add(it) },
                            onDrag = { change, _ -> change.consume(); active.add(change.position) },
                            onDragEnd = {
                                if (active.size > 1) strokes.add(active.toList())
                                active.clear()
                            }
                        )
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    (strokes + listOf(active.toList())).forEach { pts ->
                        if (pts.size >= 2) {
                            val p = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(p, Color(0xFF123055), style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { strokes.clear(); active.clear() }) { Text(if (isId) "Bersihkan" else "Clear") }
                Button(onClick = {
                    val img = BufferedImage(900, 280, BufferedImage.TYPE_INT_ARGB)
                    val g: Graphics2D = img.createGraphics()
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                    g.color = AwtColor(0x123055)
                    g.stroke = java.awt.BasicStroke(6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND)
                    strokes.forEach { pts ->
                        for (i in 0 until pts.size - 1) {
                            g.drawLine(pts[i].x.toInt(), pts[i].y.toInt(), pts[i + 1].x.toInt(), pts[i + 1].y.toInt())
                        }
                    }
                    g.dispose()
                    savedSig = img
                    onNotify(if (isId) "TTD aktif siap disimpan/ditempel!" else "Signature ready to save or stamp!")
                }) { Text(if (isId) "Gunakan TTD Ini" else "Use Drawn Signature") }
                OutlinedButton(onClick = {
                    val f = DesktopFileDialogs.pickSingleFile("Select Signature Photo") ?: return@OutlinedButton
                    runCatching {
                        val raw = ImageIO.read(f) ?: error("Invalid image")
                        savedSig = DesktopEngines.removeWhiteBackground(raw)
                        onNotify(if (isId) "Latar putih dihapus otomatis!" else "White background removed!")
                    }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                }) { Text(if (isId) "Unggah Foto (Hapus BG)" else "Upload Photo (Remove BG)") }
            }
        }

        DesktopCard {
            Text(if (isId) "Atau Ketik Nama Kaligrafi" else "Or Type Calligraphy Name", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(typedName, { typedName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.width(300.dp))
                Button(onClick = {
                    if (typedName.isNotBlank()) {
                        savedSig = DesktopEngines.renderTypedSignature(typedName.trim())
                        onNotify("Typed signature ready!")
                    }
                }) { Text(if (isId) "Buat" else "Generate") }
            }
        }

        savedSig?.let { sig ->
            DesktopCard {
                Text(if (isId) "TTD Aktif — Simpan PNG / Tempel ke PDF" else "Active Signature — Save PNG / Stamp PDF", style = MaterialTheme.typography.titleMedium)
                Box(modifier = Modifier.height(100.dp).fillMaxWidth().background(Color.White).border(1.dp, MaterialTheme.colorScheme.outlineVariant), contentAlignment = Alignment.Center) {
                    Image(sig.toComposeImageBitmap(), contentDescription = "Active Signature", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(stampPage, { stampPage = it.filter(Char::isDigit) }, label = { Text("Page") }, singleLine = true, modifier = Modifier.width(90.dp))
                    Button(onClick = {
                        val src = DesktopFileDialogs.pickSingleFile("Select PDF to Sign") ?: return@Button
                        val dst = DesktopFileDialogs.saveFile("Save Signed PDF", "${src.nameWithoutExtension}_signed.pdf") ?: return@Button
                        runCatching {
                            DesktopEngines.stampSignatureOnPdf(src, sig, stampPage.toIntOrNull() ?: 1, 0.62f, 0.08f, 0.26f, dst)
                            onNotify("Signed PDF saved: ${dst.name}")
                        }.onFailure { onNotify("Error: ${it.localizedMessage}") }
                    }) { Text(if (isId) "Tempel ke PDF" else "Stamp on PDF") }
                    OutlinedButton(onClick = {
                        val dst = DesktopFileDialogs.saveFile("Save Signature PNG", "worktil_signature.png") ?: return@OutlinedButton
                        ImageIO.write(sig, "png", dst)
                        onNotify("Saved: ${dst.name}")
                    }) { Text("Save PNG") }
                }
            }
        }
    }
}

@Composable
fun DesktopTemplatesView(lang: DesktopLang, onNotify: (String) -> Unit) {
    val isId = lang == DesktopLang.ID
    val templates = listOf("Invoice / Faktur", "Kwitansi", "Surat Izin / Cuti", "Surat Lamaran", "CV Ringkas", "BAST")
    var selected by remember { mutableStateOf(templates.first()) }
    var refNo by remember { mutableStateOf("WT-${System.currentTimeMillis().toString().takeLast(5)}") }
    var sender by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(if (isId) "Template Dokumen Kerja → PDF" else "Work Templates → PDF", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            templates.forEach { tpl ->
                FilterChip(selected = selected == tpl, onClick = { selected = tpl }, label = { Text(tpl) })
            }
        }
        DesktopCard {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(refNo, { refNo = it }, label = { Text("Ref No.") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(amount, { amount = it }, label = { Text(if (isId) "Nominal (Opsional)" else "Amount (Optional)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(sender, { sender = it }, label = { Text(if (isId) "Pengirim / Perusahaan" else "From / Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(recipient, { recipient = it }, label = { Text(if (isId) "Kepada / Klien" else "To / Client") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subject, { subject = it }, label = { Text(if (isId) "Perihal / Deskripsi" else "Subject / Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notes, { notes = it }, label = { Text(if (isId) "Rincian / Catatan" else "Details / Notes") }, minLines = 4, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                val dst = DesktopFileDialogs.saveFile("Export Template PDF", "${selected.replace(" ", "_")}_$refNo.pdf") ?: return@Button
                runCatching {
                    val sections = buildList {
                        add("Reference" to refNo)
                        add("From" to sender)
                        add("To" to recipient)
                        add("Subject" to subject)
                        if (amount.isNotBlank()) add("Total Amount" to amount)
                        add("Details" to notes)
                    }
                    DesktopEngines.createTemplatePdf(selected.uppercase(), refNo, sections, dst)
                    onNotify("Exported PDF: ${dst.name}")
                }.onFailure { onNotify("Error: ${it.localizedMessage}") }
            }) { Text(if (isId) "Ekspor ke PDF" else "Export PDF") }
        }
    }
}

@Composable
fun DesktopQuickToolsView(lang: DesktopLang, onNotify: (String) -> Unit) {
    val isId = lang == DesktopLang.ID
    val fmt = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }
    var base by remember { mutableStateOf("10000000") }
    var disc by remember { mutableStateOf("0") }
    var ppn by remember { mutableStateOf("11") }
    var pph by remember { mutableStateOf("2") }

    var qrText by remember { mutableStateOf("https://worktil.app") }
    var isQr by remember { mutableStateOf(true) }
    var qrBmp by remember { mutableStateOf<BufferedImage?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(if (isId) "Utilitas Harian" else "Daily Quick Tools", style = MaterialTheme.typography.headlineSmall)

        DesktopCard {
            val b = base.toDoubleOrNull() ?: 0.0
            val d = b * ((disc.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0) / 100.0)
            val dpp = (b - d).coerceAtLeast(0.0)
            val ppnVal = dpp * ((ppn.toDoubleOrNull() ?: 0.0) / 100.0)
            val pphVal = dpp * ((pph.toDoubleOrNull() ?: 0.0) / 100.0)
            val total = dpp + ppnVal - pphVal

            Text(if (isId) "Kalkulator Kerja & Pajak (PPN / PPh)" else "Work & Tax Calculator", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(base, { base = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Bruto") }, singleLine = true, modifier = Modifier.weight(2f))
                OutlinedTextField(disc, { disc = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Disc %") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(ppn, { ppn = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("PPN %") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(pph, { pph = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("PPh %") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Text(
                "DPP: Rp ${fmt.format(dpp.toLong())}   |   PPN: +Rp ${fmt.format(ppnVal.toLong())}   |   PPh: -Rp ${fmt.format(pphVal.toLong())}   |   TOTAL: Rp ${fmt.format(total.toLong())}",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        DesktopCard {
            Text("QR Code & Barcode (Code-128)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(isQr, { isQr = true }, { Text("QR Code") })
                FilterChip(!isQr, { isQr = false }, { Text("Barcode 128") })
                OutlinedTextField(qrText, { qrText = it }, label = { Text("Text / URL") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { qrBmp = DesktopEngines.generateQrOrBarcode(qrText, isQr) }) { Text(if (isId) "Buat" else "Generate") }
                OutlinedButton(onClick = {
                    val f = DesktopFileDialogs.pickSingleFile("Select QR/Barcode Image") ?: return@OutlinedButton
                    val res = DesktopEngines.decodeCodeFromImage(f)
                    onNotify(res ?: "No code detected.")
                }) { Text(if (isId) "Pindai" else "Decode") }
            }
            qrBmp?.let { bmp ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(bmp.toComposeImageBitmap(), contentDescription = "QR", modifier = Modifier.size(160.dp).background(Color.White).padding(8.dp))
                    OutlinedButton(onClick = {
                        val dst = DesktopFileDialogs.saveFile("Save PNG", "worktil_code.png") ?: return@OutlinedButton
                        ImageIO.write(bmp, "png", dst)
                        onNotify("Saved: ${dst.name}")
                    }) { Text("Save PNG") }
                }
            }
        }

        DesktopCard {
            Text(if (isId) "Batch Pack ZIP" else "Batch Pack ZIP", style = MaterialTheme.typography.titleMedium)
            Button(onClick = {
                val files = DesktopFileDialogs.pickMultipleFiles("Select files to pack into ZIP")
                if (files.isEmpty()) return@Button
                val dst = DesktopFileDialogs.saveFile("Save ZIP Archive", "WorkTil_Archive.zip") ?: return@Button
                runCatching {
                    DesktopEngines.packZip(files, dst)
                    onNotify("Packed ${files.size} files → ${dst.name}")
                }.onFailure { onNotify("Error: ${it.localizedMessage}") }
            }) { Text(if (isId) "Pilih Banyak File → ZIP" else "Select Multiple Files → ZIP") }
        }
    }
}
