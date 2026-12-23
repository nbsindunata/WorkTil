package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.DocumentRecord
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.WorkTilCard
import com.example.ui.WorkTilViewModel
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private enum class QuickToolTab { TAX_CALC, QR_CODE, BATCH_ZIP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickToolsScreen(
    documents: List<DocumentRecord>,
    viewModel: WorkTilViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val numFmt = remember { NumberFormat.getNumberInstance(Locale("in", "ID")) }

    var activeTab by remember { mutableStateOf(QuickToolTab.TAX_CALC) }

    // Tax calculator state
    var baseAmountText by remember { mutableStateOf("10000000") }
    var discountPctText by remember { mutableStateOf("0") }
    var ppnPctText by remember { mutableStateOf("11") }
    var pphPctText by remember { mutableStateOf("2") }

    // QR state
    var qrInput by remember { mutableStateOf("https://worktil.app") }
    var isQrMode by remember { mutableStateOf(true) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scannedResult by remember { mutableStateOf<String?>(null) }

    // Batch rename & ZIP state
    val batchSelectedIds = remember { mutableStateListOf<Long>() }
    var renamePrefix by remember { mutableStateOf("Dokumen_Kerja") }
    var zipName by remember { mutableStateOf("Arsip_WorkTil") }

    val qrScannerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = viewModel.imageEngine.decodeSampledBitmap(uri, 1200)
                if (bmp != null) {
                    val decoded = viewModel.qrEngine.decodeFromBitmap(bmp)
                    scannedResult = decoded ?: "No QR/Barcode detected."
                    bmp.recycle()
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
                title = { Text(s.catQuick) }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == QuickToolTab.TAX_CALC,
                        onClick = { activeTab = QuickToolTab.TAX_CALC },
                        label = { Text(s.calcTitle) },
                        modifier = Modifier.testTag("qt_tab_calc")
                    )
                    FilterChip(
                        selected = activeTab == QuickToolTab.QR_CODE,
                        onClick = { activeTab = QuickToolTab.QR_CODE },
                        label = { Text(s.qrTitle) },
                        modifier = Modifier.testTag("qt_tab_qr")
                    )
                    FilterChip(
                        selected = activeTab == QuickToolTab.BATCH_ZIP,
                        onClick = { activeTab = QuickToolTab.BATCH_ZIP },
                        label = { Text(s.batchTitle) },
                        modifier = Modifier.testTag("qt_tab_batch")
                    )
                }
            }

            when (activeTab) {
                QuickToolTab.TAX_CALC -> {
                    val base = baseAmountText.toDoubleOrNull() ?: 0.0
                    val discPct = (discountPctText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                    val ppnPct = (ppnPctText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0)
                    val pphPct = (pphPctText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0)
                    val discountVal = base * (discPct / 100.0)
                    val dpp = (base - discountVal).coerceAtLeast(0.0)
                    val ppnVal = dpp * (ppnPct / 100.0)
                    val pphVal = dpp * (pphPct / 100.0)
                    val netTotal = dpp + ppnVal - pphVal

                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.calcTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = baseAmountText,
                                onValueChange = { baseAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(if (s.lang == AppLanguage.ID) "Nilai Bruto / Harga Awal (Rp)" else "Base Amount") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("calc_base_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = discountPctText,
                                    onValueChange = { discountPctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("Diskon %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = ppnPctText,
                                    onValueChange = { ppnPctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("PPN %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pphPctText,
                                    onValueChange = { pphPctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("PPh %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(10.dp))
                            CalcRow("DPP (Net Base)", "Rp ${numFmt.format(dpp.toLong())}")
                            CalcRow("Diskon (${discPct}%)", "- Rp ${numFmt.format(discountVal.toLong())}")
                            CalcRow("PPN (${ppnPct}%)", "+ Rp ${numFmt.format(ppnVal.toLong())}")
                            CalcRow("PPh (${pphPct}%)", "- Rp ${numFmt.format(pphVal.toLong())}")
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (s.lang == AppLanguage.ID) "Total Terima / Bayar" else "Net Payable", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Rp ${numFmt.format(netTotal.toLong())}",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                QuickToolTab.QR_CODE -> {
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.qrTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = isQrMode, onClick = { isQrMode = true }, label = { Text("QR Code") })
                                FilterChip(selected = !isQrMode, onClick = { isQrMode = false }, label = { Text("Barcode 128") })
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = qrInput,
                                onValueChange = { qrInput = it },
                                label = { Text(if (s.lang == AppLanguage.ID) "Teks / URL / Kode Produk" else "Text / URL / SKU") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("qr_text_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            qrBitmap = viewModel.qrEngine.generateCode(qrInput.trim(), isQrMode)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("qr_generate_btn")
                                ) {
                                    Text(if (s.lang == AppLanguage.ID) "Buat Kode" else "Generate")
                                }
                                OutlinedButton(
                                    onClick = {
                                        qrScannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (s.lang == AppLanguage.ID) "Pindai Foto" else "Scan Photo")
                                }
                            }
                            qrBitmap?.let { bmp ->
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White)
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Generated code",
                                        modifier = Modifier.size(if (isQrMode) 200.dp else 240.dp, if (isQrMode) 200.dp else 100.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val f = viewModel.repository.uniqueFile(
                                                viewModel.repository.exportsDir,
                                                "worktil_code_${System.currentTimeMillis()}.png"
                                            )
                                            viewModel.imageEngine.savePng(bmp, f)
                                            viewModel.repository.shareFile(f, "image/png")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.share)
                                }
                            }
                            scannedResult?.let { res ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(res, modifier = Modifier.weight(1f), fontFamily = JetBrainsMono, fontSize = 12.sp)
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(res))
                                            viewModel.emitMessage(s.copied)
                                        }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = s.copy, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                QuickToolTab.BATCH_ZIP -> {
                    item {
                        WorkTilCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.batchTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (documents.isEmpty()) {
                                Text(s.emptyDocsTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                documents.forEach { doc ->
                                    val checked = doc.id in batchSelectedIds
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { if (it) batchSelectedIds.add(doc.id) else batchSelectedIds.remove(doc.id) }
                                        )
                                        Text(doc.name, modifier = Modifier.weight(1f), maxLines = 1)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = renamePrefix,
                                    onValueChange = { renamePrefix = it },
                                    label = { Text(if (s.lang == AppLanguage.ID) "Prefix Nama Baru" else "Rename Prefix") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        val selected = documents.filter { it.id in batchSelectedIds }
                                        viewModel.batchRename(selected, renamePrefix)
                                    },
                                    enabled = batchSelectedIds.isNotEmpty() && renamePrefix.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (s.lang == AppLanguage.ID) "Batch Rename (${batchSelectedIds.size} file)" else "Batch Rename (${batchSelectedIds.size} files)")
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = zipName,
                                    onValueChange = { zipName = it },
                                    label = { Text(if (s.lang == AppLanguage.ID) "Nama Arsip ZIP" else "ZIP Archive Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        val selected = documents.filter { it.id in batchSelectedIds }
                                        viewModel.packZip(selected, zipName)
                                    },
                                    enabled = batchSelectedIds.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (s.lang == AppLanguage.ID) "Kompres ke ZIP" else "Pack into ZIP")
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
private fun CalcRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
