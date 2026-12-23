package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.DocumentRecord
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.WorkTilCard
import com.example.ui.WorkTilViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WorkTemplateType(val labelId: String, val labelEn: String) {
    INVOICE("Invoice / Faktur", "Invoice"),
    KWITANSI("Kwitansi", "Receipt"),
    CUTI("Surat Izin / Cuti", "Leave Letter"),
    LAMARAN("Surat Lamaran", "Cover Letter"),
    CV("CV Ringkas", "Resume / CV"),
    BAST("BAST", "Handover (BAST)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    viewModel: WorkTilViewModel,
    onBack: () -> Unit,
    onCreated: (DocumentRecord) -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val today = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()) }

    var active by remember { mutableStateOf(WorkTemplateType.INVOICE) }
    var docNumber by remember { mutableStateOf("WT-${System.currentTimeMillis().toString().takeLast(5)}") }
    var sender by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back) }
                },
                title = { Text(s.catTemplates) }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkTemplateType.entries.forEach { tpl ->
                        FilterChip(
                            selected = active == tpl,
                            onClick = { active = tpl },
                            label = { Text(if (s.lang == AppLanguage.ID) tpl.labelId else tpl.labelEn) },
                            modifier = Modifier.testTag("tpl_chip_${tpl.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                WorkTilCard {
                    Text(
                        text = if (s.lang == AppLanguage.ID) active.labelId else active.labelEn,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = docNumber,
                            onValueChange = { docNumber = it },
                            label = { Text(if (s.lang == AppLanguage.ID) "Nomor" else "Ref No.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = date,
                            onValueChange = { date = it },
                            label = { Text(if (s.lang == AppLanguage.ID) "Tanggal" else "Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        label = {
                            Text(
                                when (active) {
                                    WorkTemplateType.CV -> if (s.lang == AppLanguage.ID) "Nama Lengkap & Kontak" else "Full Name & Contact"
                                    else -> if (s.lang == AppLanguage.ID) "Pengirim / Perusahaan" else "From / Company"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tpl_sender_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = {
                            Text(
                                when (active) {
                                    WorkTemplateType.CV -> if (s.lang == AppLanguage.ID) "Posisi yang Dituju" else "Target Role"
                                    else -> if (s.lang == AppLanguage.ID) "Kepada / Klien / Atasan" else "To / Client / Manager"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = {
                            Text(
                                when (active) {
                                    WorkTemplateType.INVOICE, WorkTemplateType.KWITANSI -> if (s.lang == AppLanguage.ID) "Deskripsi Jasa / Barang" else "Item / Service Description"
                                    WorkTemplateType.CV -> if (s.lang == AppLanguage.ID) "Pendidikan & Keahlian" else "Education & Skills"
                                    else -> if (s.lang == AppLanguage.ID) "Perihal / Jabatan" else "Subject / Title"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (active == WorkTemplateType.INVOICE || active == WorkTemplateType.KWITANSI) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = { Text(if (s.lang == AppLanguage.ID) "Nominal Total (Rp)" else "Total Amount") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = {
                            Text(
                                if (s.lang == AppLanguage.ID) "Rincian Isi / Pengalaman / Catatan" else "Details / Experience / Notes"
                            )
                        },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val title = if (s.lang == AppLanguage.ID) active.labelId.uppercase() else active.labelEn.uppercase()
                            val sections = buildList {
                                add("Reference" to "No: $docNumber\nDate: $date")
                                add("From / Identity" to sender.ifBlank { "-" })
                                add("To / Target" to recipient.ifBlank { "-" })
                                add("Subject / Summary" to subject.ifBlank { "-" })
                                if (active == WorkTemplateType.INVOICE || active == WorkTemplateType.KWITANSI) {
                                    add("Total Amount" to amount.ifBlank { "-" })
                                }
                                add("Details" to body.ifBlank { "-" })
                            }
                            viewModel.createTemplatePdf(
                                title = title,
                                subtitle = "$docNumber · $date",
                                fileName = "${active.name}_${docNumber}.pdf",
                                sections = sections,
                                footer = "Generated offline by WorkTil · Ready for e-Signature",
                                onDone = onCreated
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("tpl_export_btn")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.exportPdf)
                    }
                }
            }
        }
    }
}
