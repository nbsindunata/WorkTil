package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatchPrediction
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.SectionHeader
import com.example.core.ui.ToolTile

private data class ToolEntry(
    val titleId: String,
    val titleEn: String,
    val descId: String,
    val descEn: String,
    val icon: ImageVector,
    val accent: Color,
    val route: String
)

@Composable
fun ToolsHubScreen(
    onImportDocument: () -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }

    val categories = remember {
        listOf(
            (s.catDocs) to listOf(
                ToolEntry("Buka Dokumen", "Universal Viewer", "PDF, DOCX, XLSX, PPTX, ZIP", "PDF, DOCX, XLSX, PPTX, ZIP", Icons.Outlined.UploadFile, Color(0xFF123055), "import"),
                ToolEntry("Gabung PDF", "Merge PDF", "Satukan beberapa file PDF", "Combine multiple PDFs", Icons.Outlined.MergeType, Color(0xFFB91C1C), "pdf_tools"),
                ToolEntry("Pisah & Urutkan", "Split & Reorder", "Ambil & atur halaman PDF", "Extract & reorder pages", Icons.Outlined.CallSplit, Color(0xFFC2410C), "pdf_tools"),
                ToolEntry("Konversi File", "File Converter", "PDF↔Gambar, Gambar→PDF, Teks", "PDF↔Image, Img→PDF, Text", Icons.Outlined.SwapHoriz, Color(0xFF1D4ED8), "pdf_tools"),
                ToolEntry("Kompres Pintar", "Smart Compressor", "Kecil, Seimbang, Tinggi", "Max, Balanced, High", Icons.Outlined.Compress, Color(0xFF047857), "pdf_tools")
            ),
            (s.catSign) to listOf(
                ToolEntry("Tanda Tangan", "Signature Studio", "Gambar, foto hapus BG, kaligrafi", "Draw, photo bg-remove, type", Icons.Outlined.Draw, Color(0xFFC6923A), "signature"),
                ToolEntry("Editor PDF", "PDF Editor", "Teks, highlight, redact, TTD", "Text, highlight, redact, sign", Icons.Outlined.EditNote, Color(0xFF1E3A5F), "editor_pick")
            ),
            (s.catScan) to listOf(
                ToolEntry("Smart Scanner", "Smart Scanner", "Kamera, filter B&W & Magic", "Camera, B&W & Magic filters", Icons.Outlined.DocumentScanner, Color(0xFF0F766E), "scanner"),
                ToolEntry("Ekstrak OCR", "OCR Extract", "Teks foto → siap salin/AI", "Photo text → copy or AI", Icons.Outlined.TextFields, Color(0xFF0D9488), "scanner")
            ),
            (s.catTemplates) to listOf(
                ToolEntry("Template Kerja", "Work Templates", "Invoice, Kwitansi, Cuti, CV, BAST", "Invoice, Receipt, Leave, CV", Icons.Outlined.Description, Color(0xFFB45309), "templates")
            ),
            (s.catSecurity) to listOf(
                ToolEntry("Kunci PDF", "Encrypt PDF", "Tambahkan sandi AES-128", "Add AES-128 password", Icons.Outlined.Lock, Color(0xFF334155), "pdf_tools"),
                ToolEntry("Buka Sandi PDF", "Decrypt PDF", "Hapus proteksi PDF", "Remove PDF password", Icons.Outlined.LockOpen, Color(0xFF475569), "pdf_tools")
            ),
            (s.catQuick) to listOf(
                ToolEntry("Kalkulator Pajak", "Tax Calculator", "PPN, PPh, diskon & margin", "VAT, WHT, discount & margin", Icons.Outlined.Calculate, Color(0xFF4338CA), "quick_tools"),
                ToolEntry("QR & Barcode", "QR & Barcode", "Buat & pindai kode cepat", "Generate & scan codes", Icons.Outlined.QrCode2, Color(0xFF6D28D9), "quick_tools"),
                ToolEntry("Batch & ZIP", "Batch & ZIP", "Rename banyak file & arsip", "Multi rename & ZIP pack", Icons.Outlined.FolderZip, Color(0xFF0369A1), "quick_tools"),
                ToolEntry("AI Studio", "AI Studio", "Ringkas, Tanya PDF, Koreksi", "Summarize, Chat, Proofread", Icons.Outlined.AutoAwesome, Color(0xFF123055), "tab_ai")
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = s.navTools,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchTools) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tools_search_input")
                )
            }

            val q = query.trim().lowercase()
            categories.forEach { (catTitle, items) ->
                val filtered = if (q.isEmpty()) items else items.filter {
                    it.titleId.lowercase().contains(q) ||
                        it.titleEn.lowercase().contains(q) ||
                        it.descId.lowercase().contains(q) ||
                        it.descEn.lowercase().contains(q)
                }
                if (filtered.isNotEmpty()) {
                    item {
                        SectionHeader(title = catTitle)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filtered.chunked(2).forEach { rowItems ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    rowItems.forEach { entry ->
                                        ToolTile(
                                            title = if (s.lang == AppLanguage.ID) entry.titleId else entry.titleEn,
                                            subtitle = if (s.lang == AppLanguage.ID) entry.descId else entry.descEn,
                                            icon = entry.icon,
                                            accent = entry.accent,
                                            onClick = {
                                                if (entry.route == "import") onImportDocument()
                                                else onNavigateRoute(entry.route)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
