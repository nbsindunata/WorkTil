package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.data.DocumentRecord
import com.example.core.data.formatFileSize
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.DocTypeBadge
import com.example.core.ui.SectionHeader
import com.example.core.ui.StatusPill
import com.example.core.ui.ToolTile
import com.example.core.ui.WorkTilCard
import com.example.ui.theme.JetBrainsMono

@Composable
fun HomeScreen(
    documents: List<DocumentRecord>,
    signatureCount: Int,
    onImportDocument: () -> Unit,
    onOpenDocument: (DocumentRecord) -> Unit,
    onToggleFavorite: (DocumentRecord) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = LocalAppStrings.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF123055)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.worktil_icon_fg_1797994443355),
                                contentDescription = s.appName,
                                modifier = Modifier.size(34.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = s.appName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (s.lang == AppLanguage.ID) "Utilitas Dokumen Cerdas" else "Smart Document Utility",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = onToggleLanguage,
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("home_lang_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Language,
                                    contentDescription = s.languageTitle,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = s.lang.code.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                Icons.Outlined.Palette,
                                contentDescription = s.themeTitle,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_more_settings_button")
                        ) {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = s.settings,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF123055))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_workspace_1797994443371),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE60B1E38),
                                        Color(0xB80E2747),
                                        Color(0x33123055)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(label = s.offlineReady, color = Color(0xFFF3CA7E))
                        Column {
                            Text(
                                text = s.heroTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.heroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDDE7F5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HeroPillButton(
                                label = s.actionScan,
                                icon = Icons.Outlined.DocumentScanner,
                                onClick = { onNavigateRoute("scanner") },
                                modifier = Modifier.weight(1f).testTag("hero_scan_btn")
                            )
                            HeroPillButton(
                                label = s.actionSign,
                                icon = Icons.Outlined.Draw,
                                onClick = { onNavigateRoute("signature") },
                                modifier = Modifier.weight(1f).testTag("hero_sign_btn")
                            )
                            HeroPillButton(
                                label = s.actionCompress,
                                icon = Icons.Outlined.Compress,
                                onClick = { onNavigateRoute("pdf_tools") },
                                modifier = Modifier.weight(1f).testTag("hero_compress_btn")
                            )
                            HeroPillButton(
                                label = s.actionMerge,
                                icon = Icons.Outlined.MergeType,
                                onClick = { onNavigateRoute("pdf_tools") },
                                modifier = Modifier.weight(1f).testTag("hero_merge_btn")
                            )
                        }
                    }
                }
            }

            // Metrics Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricChip(
                        value = documents.size.toString(),
                        label = if (s.lang == AppLanguage.ID) "Dokumen" else "Documents",
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        value = signatureCount.toString(),
                        label = s.signatures,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        value = formatFileSize(documents.sumOf { it.sizeBytes }),
                        label = if (s.lang == AppLanguage.ID) "Lokal" else "Local",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Productivity Grid
            item {
                SectionHeader(
                    title = s.quickActions,
                    actionLabel = s.seeAll,
                    onAction = { onNavigateRoute("tab_tools") }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToolTile(
                            title = if (s.lang == AppLanguage.ID) "Buka Dokumen" else "Open Viewer",
                            subtitle = "PDF, DOCX, XLSX, ZIP",
                            icon = Icons.Outlined.UploadFile,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onImportDocument,
                            modifier = Modifier.weight(1f).testTag("home_tile_import")
                        )
                        ToolTile(
                            title = if (s.lang == AppLanguage.ID) "Konversi & PDF" else "PDF & Convert",
                            subtitle = if (s.lang == AppLanguage.ID) "Gabung, Pisah, Kompres" else "Merge, Split, Compress",
                            icon = Icons.Outlined.PictureAsPdf,
                            accent = Color(0xFFB91C1C),
                            onClick = { onNavigateRoute("pdf_tools") },
                            modifier = Modifier.weight(1f).testTag("home_tile_pdf")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToolTile(
                            title = if (s.lang == AppLanguage.ID) "Template Kerja" else "Work Templates",
                            subtitle = "Invoice, CV, BAST, Surat",
                            icon = Icons.Outlined.Description,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { onNavigateRoute("templates") },
                            modifier = Modifier.weight(1f).testTag("home_tile_templates")
                        )
                        ToolTile(
                            title = "OCR & Scanner",
                            subtitle = if (s.lang == AppLanguage.ID) "Salin teks offline" else "Offline text extract",
                            icon = Icons.Outlined.TextFields,
                            accent = Color(0xFF0F766E),
                            onClick = { onNavigateRoute("scanner") },
                            modifier = Modifier.weight(1f).testTag("home_tile_ocr")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToolTile(
                            title = if (s.lang == AppLanguage.ID) "Enkripsi PDF" else "Protect PDF",
                            subtitle = if (s.lang == AppLanguage.ID) "Kunci & buka sandi" else "Encrypt & decrypt",
                            icon = Icons.Outlined.Lock,
                            accent = Color(0xFF334155),
                            onClick = { onNavigateRoute("pdf_tools") },
                            modifier = Modifier.weight(1f).testTag("home_tile_security")
                        )
                        ToolTile(
                            title = if (s.lang == AppLanguage.ID) "Utilitas Cepat" else "Quick Tools",
                            subtitle = if (s.lang == AppLanguage.ID) "PPN/PPh, QR, Batch" else "Tax Calc, QR, Batch",
                            icon = Icons.Outlined.Calculate,
                            accent = Color(0xFF4338CA),
                            onClick = { onNavigateRoute("quick_tools") },
                            modifier = Modifier.weight(1f).testTag("home_tile_quick")
                        )
                    }
                }
            }

            // AI Callout Card
            item {
                Surface(
                    onClick = { onNavigateRoute("tab_ai") },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_ai_callout")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = s.aiBannerTitle,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.aiBannerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = s.aiBannerDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Recent Files
            item {
                SectionHeader(
                    title = s.recentDocs,
                    actionLabel = s.seeAll,
                    onAction = { onNavigateRoute("tab_archive") }
                )
            }

            if (documents.isEmpty()) {
                item {
                    WorkTilCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_empty_archive_1797994444804),
                                contentDescription = s.emptyDocsTitle,
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = s.emptyDocsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.emptyDocsDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onImportDocument,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("empty_import_btn")
                                ) {
                                    Text(s.importDoc)
                                }
                                OutlinedButton(
                                    onClick = { onNavigateRoute("templates") },
                                    modifier = Modifier.testTag("empty_template_btn")
                                ) {
                                    Text(s.createTemplate)
                                }
                            }
                        }
                    }
                }
            } else {
                items(documents.take(5), key = { it.id }) { doc ->
                    DocumentListRow(
                        doc = doc,
                        onOpen = { onOpenDocument(doc) },
                        onToggleFavorite = { onToggleFavorite(doc) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeroPillButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricChip(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DocumentListRow(
    doc: DocumentRecord,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("doc_row_${doc.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DocTypeBadge(doc.docType)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = doc.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (doc.isEncrypted) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Encrypted",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatFileSize(doc.sizeBytes),
                        fontFamily = JetBrainsMono,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "· ${doc.folder}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    if (doc.isSigned) {
                        StatusPill(label = "TTD", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (trailingAction != null) {
                trailingAction()
            } else {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (doc.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (doc.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
