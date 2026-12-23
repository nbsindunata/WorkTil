package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.data.DocumentRecord
import com.example.core.data.SignatureProfile
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.SectionHeader
import com.example.core.ui.WorkTilCard
import java.io.File

@Composable
fun ArchiveScreen(
    documents: List<DocumentRecord>,
    signatures: List<SignatureProfile>,
    onImportDocument: () -> Unit,
    onOpenDocument: (DocumentRecord) -> Unit,
    onShareDocument: (DocumentRecord) -> Unit,
    onToggleFavorite: (DocumentRecord) -> Unit,
    onRenameDocument: (DocumentRecord, String, String) -> Unit,
    onDeleteDocument: (DocumentRecord) -> Unit,
    onOpenSignatureStudio: () -> Unit,
    onDeleteSignature: (SignatureProfile) -> Unit
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("ALL") }
    var renameTarget by remember { mutableStateOf<DocumentRecord?>(null) }

    val folders = remember(documents) {
        documents.map { it.folder }.distinct().sorted()
    }

    val filtered = remember(documents, query, activeFilter) {
        documents.filter { doc ->
            val matchQuery = query.isBlank() ||
                doc.name.lowercase().contains(query.lowercase()) ||
                doc.folder.lowercase().contains(query.lowercase())
            val matchFilter = when (activeFilter) {
                "ALL" -> true
                "FAV" -> doc.isFavorite
                else -> doc.folder == activeFilter
            }
            matchQuery && matchFilter
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.navArchive,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = onImportDocument,
                        modifier = Modifier.testTag("archive_import_btn")
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (s.lang == AppLanguage.ID) "Impor" else "Import")
                    }
                }
            }

            // Saved Signatures quick strip
            item {
                SectionHeader(
                    title = s.signatures,
                    actionLabel = if (s.lang == AppLanguage.ID) "+ Buat Baru" else "+ New",
                    onAction = onOpenSignatureStudio
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (signatures.isEmpty()) {
                    WorkTilCard(onClick = onOpenSignatureStudio) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (s.lang == AppLanguage.ID) {
                                    "Simpan profil tanda tangan, paraf & stempel"
                                } else {
                                    "Save signature, initial & stamp profiles"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(signatures, key = { it.id }) { sig ->
                            val bmp = remember(sig.imagePath) {
                                runCatching {
                                    if (File(sig.imagePath).exists()) BitmapFactory.decodeFile(sig.imagePath) else null
                                }.getOrNull()
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.width(156.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(58.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = sig.label,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize().padding(4.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = sig.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onDeleteSignature(sig) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = s.delete,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search + Filter Chips
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchFiles) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("archive_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeFilter == "ALL",
                        onClick = { activeFilter = "ALL" },
                        label = { Text("${s.allFiles} (${documents.size})") }
                    )
                    FilterChip(
                        selected = activeFilter == "FAV",
                        onClick = { activeFilter = "FAV" },
                        label = { Text(s.favorites) }
                    )
                    folders.forEach { folder ->
                        FilterChip(
                            selected = activeFilter == folder,
                            onClick = { activeFilter = folder },
                            label = { Text(folder) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    WorkTilCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_empty_archive_1797994444804),
                                contentDescription = null,
                                modifier = Modifier.size(110.dp).clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(s.emptyDocsTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                s.emptyDocsDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { doc ->
                    var menuOpen by remember { mutableStateOf(false) }
                    DocumentListRow(
                        doc = doc,
                        onOpen = { onOpenDocument(doc) },
                        onToggleFavorite = { onToggleFavorite(doc) },
                        trailingAction = {
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "More")
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(if (doc.isFavorite) "Remove Favorite" else s.favorites) },
                                        leadingIcon = {
                                            Icon(
                                                if (doc.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = { menuOpen = false; onToggleFavorite(doc) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(s.share) },
                                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                        onClick = { menuOpen = false; onShareDocument(doc) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (s.lang == AppLanguage.ID) "Ganti Nama / Folder" else "Rename / Folder") },
                                        leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
                                        onClick = { menuOpen = false; renameTarget = doc }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(s.delete, color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        },
                                        onClick = { menuOpen = false; onDeleteDocument(doc) }
                                    )
                                }
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    renameTarget?.let { doc ->
        var newName by remember(doc) { mutableStateOf(doc.name) }
        var newFolder by remember(doc) { mutableStateOf(doc.folder) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(if (s.lang == AppLanguage.ID) "Ganti Nama & Folder" else "Rename & Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(if (s.lang == AppLanguage.ID) "Nama File" else "File Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newFolder,
                        onValueChange = { newFolder = it },
                        label = { Text(if (s.lang == AppLanguage.ID) "Folder" else "Folder") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameDocument(doc, newName, newFolder)
                    renameTarget = null
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(s.cancel) }
            }
        )
    }
}
