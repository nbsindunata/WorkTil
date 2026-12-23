package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.CompressionLevel
import com.example.core.data.DocType
import com.example.core.data.DocumentRecord
import com.example.core.data.formatFileSize
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.StatusPill
import com.example.core.ui.WorkTilCard
import com.example.ui.WorkTilViewModel
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch

private enum class PdfToolTab(val labelId: String, val labelEn: String) {
    COMPRESS("Kompres", "Compress"),
    MERGE("Gabung", "Merge"),
    SPLIT("Pisah / Urut", "Split / Order"),
    CONVERT("Konversi", "Convert"),
    PROTECT("Sandi PDF", "Security")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfToolsScreen(
    documents: List<DocumentRecord>,
    viewModel: WorkTilViewModel,
    onImportDocument: () -> Unit,
    onOpenDocument: (DocumentRecord) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val lastComp by viewModel.lastCompressionResult.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(PdfToolTab.COMPRESS) }
    val pdfDocs = remember(documents) { documents.filter { it.docType == DocType.PDF } }
    var selectedDoc by remember(documents) { mutableStateOf(documents.firstOrNull()) }
    var selectedLevel by remember(prefs.defaultCompression) { mutableStateOf(prefs.defaultCompression) }

    val mergeSelectedIds = remember { mutableStateListOf<Long>() }
    var mergeName by remember { mutableStateOf("Gabungan_WorkTil") }

    var fromPageText by remember { mutableStateOf("1") }
    var toPageText by remember { mutableStateOf("1") }
    var reorderText by remember { mutableStateOf("1,2") }

    var passwordText by remember { mutableStateOf("") }

    val multiImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val bmps = uris.mapNotNull { viewModel.imageEngine.decodeSampledBitmap(it, 1500) }
                if (bmps.isNotEmpty()) {
                    viewModel.imagesToPdf(bmps, "Images_to_PDF_${System.currentTimeMillis()}") { created ->
                        bmps.forEach { it.recycle() }
                        onOpenDocument(created)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back) }
                },
                title = { Text(if (s.lang == AppLanguage.ID) "Konversi & Alat PDF" else "PDF & Converter Tools") },
                actions = {
                    IconButton(onClick = onImportDocument) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = s.importDoc)
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isBusy) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PdfToolTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(if (s.lang == AppLanguage.ID) tab.labelId else tab.labelEn) },
                            modifier = Modifier.testTag("pdftool_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            when (activeTab) {
                PdfToolTab.COMPRESS -> {
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Compress, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (s.lang == AppLanguage.ID) "Kompresor Pintar (Offline)" else "Smart Compressor (Offline)", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            DocSelectorRow(documents, selectedDoc) { selectedDoc = it }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(if (s.lang == AppLanguage.ID) "Pilih Level Kompresi" else "Compression Level", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CompressionLevel.entries.forEach { lvl ->
                                    val label = when (lvl) {
                                        CompressionLevel.MAX -> s.compMax
                                        CompressionLevel.BALANCED -> s.compBalanced
                                        CompressionLevel.HIGH -> s.compHigh
                                    }
                                    Surface(
                                        onClick = { selectedLevel = lvl },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selectedLevel == lvl) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, if (selectedLevel == lvl) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, style = MaterialTheme.typography.bodyMedium)
                                            Text("Q${lvl.jpegQuality}%", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { selectedDoc?.let { viewModel.compressDocument(it, selectedLevel) } },
                                enabled = selectedDoc != null && !isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("compress_run_btn")
                            ) {
                                Text(if (s.lang == AppLanguage.ID) "Kompres Sekarang" else "Compress Now")
                            }
                        }
                    }

                    lastComp?.let { res ->
                        val ratio = if (res.beforeBytes > 0) ((res.beforeBytes - res.afterBytes) * 100f / res.beforeBytes).coerceIn(-100f, 99f) else 0f
                        item {
                            WorkTilCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(res.outputFile.name, style = MaterialTheme.typography.titleSmall)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(s.beforeSize, style = MaterialTheme.typography.labelSmall)
                                        Text(formatFileSize(res.beforeBytes), fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold)
                                    }
                                    Column {
                                        Text(s.afterSize, style = MaterialTheme.typography.labelSmall)
                                        Text(formatFileSize(res.afterBytes), fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    StatusPill(label = "${s.savedPercent} ${ratio.toInt()}%")
                                }
                            }
                        }
                    }
                }

                PdfToolTab.MERGE -> {
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.MergeType, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (s.lang == AppLanguage.ID) "Gabung Beberapa PDF" else "Merge Multiple PDFs", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (pdfDocs.isEmpty()) {
                                OutlinedButton(onClick = onImportDocument, modifier = Modifier.fillMaxWidth()) { Text(s.importDoc) }
                            } else {
                                pdfDocs.forEach { d ->
                                    val checked = d.id in mergeSelectedIds
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { if (it) mergeSelectedIds.add(d.id) else mergeSelectedIds.remove(d.id) }
                                        )
                                        Text(d.name, modifier = Modifier.weight(1f), maxLines = 1)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = mergeName,
                                    onValueChange = { mergeName = it },
                                    label = { Text(if (s.lang == AppLanguage.ID) "Nama File Hasil" else "Output File Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val list = mergeSelectedIds.mapNotNull { id -> pdfDocs.firstOrNull { it.id == id } }
                                        viewModel.mergeDocuments(list, mergeName) { onOpenDocument(it) }
                                    },
                                    enabled = mergeSelectedIds.size >= 2 && !isBusy,
                                    modifier = Modifier.fillMaxWidth().testTag("merge_run_btn")
                                ) {
                                    Text(if (s.lang == AppLanguage.ID) "Gabungkan (${mergeSelectedIds.size} PDF)" else "Merge (${mergeSelectedIds.size} PDFs)")
                                }
                            }
                        }
                    }
                }

                PdfToolTab.SPLIT -> {
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CallSplit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (s.lang == AppLanguage.ID) "Pisah & Atur Ulang Halaman" else "Split & Reorder Pages", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            DocSelectorRow(pdfDocs, selectedDoc?.takeIf { it.docType == DocType.PDF }) { selectedDoc = it }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = fromPageText,
                                    onValueChange = { fromPageText = it.filter(Char::isDigit) },
                                    label = { Text(if (s.lang == AppLanguage.ID) "Dari Hal" else "From") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = toPageText,
                                    onValueChange = { toPageText = it.filter(Char::isDigit) },
                                    label = { Text(if (s.lang == AppLanguage.ID) "Sampai Hal" else "To") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val target = selectedDoc?.takeIf { it.docType == DocType.PDF } ?: return@Button
                                    viewModel.splitDocument(
                                        target,
                                        fromPageText.toIntOrNull() ?: 1,
                                        toPageText.toIntOrNull() ?: 1
                                    ) { onOpenDocument(it) }
                                },
                                enabled = selectedDoc?.docType == DocType.PDF && !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (s.lang == AppLanguage.ID) "Pisah Rentang Halaman" else "Extract Page Range")
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = reorderText,
                                onValueChange = { reorderText = it },
                                label = { Text(if (s.lang == AppLanguage.ID) "Urutan baru (contoh: 3,1,2)" else "New order (e.g. 3,1,2)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val target = selectedDoc?.takeIf { it.docType == DocType.PDF } ?: return@OutlinedButton
                                    val order = reorderText.split(',')
                                        .mapNotNull { it.trim().toIntOrNull()?.minus(1) }
                                        .filter { it >= 0 }
                                    if (order.isNotEmpty()) {
                                        viewModel.reorderDocument(target, order) { onOpenDocument(it) }
                                    }
                                },
                                enabled = selectedDoc?.docType == DocType.PDF && !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (s.lang == AppLanguage.ID) "Urutkan Ulang PDF" else "Reorder PDF")
                            }
                        }
                    }
                }

                PdfToolTab.CONVERT -> {
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (s.lang == AppLanguage.ID) "Gambar → PDF Multi-Halaman" else "Images → Multi-Page PDF", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    multiImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth().testTag("img_to_pdf_btn")
                            ) {
                                Text(if (s.lang == AppLanguage.ID) "Pilih Foto (Maks 10) → PDF" else "Pick Photos (Up to 10) → PDF")
                            }
                        }
                    }
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (s.lang == AppLanguage.ID) "PDF → Gambar / Teks" else "PDF → Images / Text", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            DocSelectorRow(pdfDocs, selectedDoc?.takeIf { it.docType == DocType.PDF }) { selectedDoc = it }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { selectedDoc?.let { viewModel.pdfToImages(it) } },
                                    enabled = selectedDoc?.docType == DocType.PDF && !isBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("PDF → JPG")
                                }
                                OutlinedButton(
                                    onClick = { selectedDoc?.let { viewModel.pdfToTextFile(it) { txt -> onOpenDocument(txt) } } },
                                    enabled = selectedDoc?.docType == DocType.PDF && !isBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("PDF → TXT")
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (s.lang == AppLanguage.ID) {
                                    "Konversi DOCX/XLSX/PPTX kompleks di perangkat dapat menggunakan tombol Bagikan atau Open With untuk presisi tata letak penuh."
                                } else {
                                    "Complex Office layout conversions can use Share or Open With for full desktop layout fidelity."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                PdfToolTab.PROTECT -> {
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (s.lang == AppLanguage.ID) "Enkripsi & Dekripsi PDF" else "Encrypt & Decrypt PDF", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            DocSelectorRow(pdfDocs, selectedDoc?.takeIf { it.docType == DocType.PDF }) { selectedDoc = it }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = passwordText,
                                onValueChange = { passwordText = it },
                                label = { Text(if (s.lang == AppLanguage.ID) "Kata Sandi PDF" else "PDF Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("pdf_password_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { selectedDoc?.let { viewModel.encryptPdf(it, passwordText) } },
                                    enabled = selectedDoc?.docType == DocType.PDF && passwordText.length >= 3 && !isBusy,
                                    modifier = Modifier.weight(1f).testTag("encrypt_pdf_btn")
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (s.lang == AppLanguage.ID) "Kunci" else "Encrypt")
                                }
                                OutlinedButton(
                                    onClick = { selectedDoc?.let { viewModel.decryptPdf(it, passwordText) } },
                                    enabled = selectedDoc?.docType == DocType.PDF && passwordText.isNotEmpty() && !isBusy,
                                    modifier = Modifier.weight(1f).testTag("decrypt_pdf_btn")
                                ) {
                                    Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (s.lang == AppLanguage.ID) "Buka" else "Decrypt")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocSelectorRow(
    docs: List<DocumentRecord>,
    selected: DocumentRecord?,
    onSelect: (DocumentRecord) -> Unit
) {
    val s = LocalAppStrings.current
    if (docs.isEmpty()) {
        Text(
            if (s.lang == AppLanguage.ID) "Impor file terlebih dahulu dari tombol unggah di kanan atas." else "Import a file first using the upload icon above.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            docs.forEach { d ->
                FilterChip(
                    selected = selected?.id == d.id,
                    onClick = { onSelect(d) },
                    label = { Text(d.name.take(22)) }
                )
            }
        }
    }
}
