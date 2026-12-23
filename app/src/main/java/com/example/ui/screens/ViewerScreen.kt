package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.DocType
import com.example.core.data.DocumentRecord
import com.example.core.data.formatFileSize
import com.example.core.engines.DocumentPreviewContent
import com.example.core.engines.DocumentReaderEngine
import com.example.core.engines.ImageEngine
import com.example.core.engines.PdfEngine
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.WorkTilCard
import com.example.ui.WorkTilViewModel
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    doc: DocumentRecord,
    allDocuments: List<DocumentRecord>,
    viewModel: WorkTilViewModel,
    onBack: () -> Unit,
    onOpenEditor: (DocumentRecord) -> Unit,
    onSendToAi: (DocumentRecord) -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val pdfEngine: PdfEngine = viewModel.pdfEngine
    val readerEngine: DocumentReaderEngine = viewModel.readerEngine
    val imageEngine: ImageEngine = viewModel.imageEngine

    val bookmarks by viewModel.observeBookmarks(doc.id).collectAsStateWithLifecycle(emptyList())

    var darkRead by remember { mutableStateOf(false) }
    var splitMode by remember { mutableStateOf(false) }
    var compareDoc by remember { mutableStateOf<DocumentRecord?>(null) }
    var showComparePicker by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<Int>>(emptyList()) }

    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(doc.pageCount.coerceAtLeast(1)) }
    var renderedBmp by remember { mutableStateOf<Bitmap?>(null) }
    var compareBmp by remember { mutableStateOf<Bitmap?>(null) }
    var previewContent by remember { mutableStateOf<DocumentPreviewContent?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var imageBoxSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampViewerOffset(raw: Offset, targetScale: Float, bmp: Bitmap?): Offset {
        if (targetScale <= 1.01f || bmp == null || imageBoxSize.width <= 0 || imageBoxSize.height <= 0) {
            return Offset.Zero
        }
        val fitScale = minOf(
            imageBoxSize.width.toFloat() / bmp.width.coerceAtLeast(1),
            imageBoxSize.height.toFloat() / bmp.height.coerceAtLeast(1)
        )
        val dispW = bmp.width * fitScale * targetScale
        val dispH = bmp.height * fitScale * targetScale
        val maxX = ((dispW - imageBoxSize.width) / 2f).coerceAtLeast(0f)
        val maxY = ((dispH - imageBoxSize.height) / 2f).coerceAtLeast(0f)
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
        scale = nextScale
        offset = clampViewerOffset(offset + panChange, nextScale, renderedBmp)
    }

    LaunchedEffect(doc.id, pageIndex, darkRead) {
        isLoading = true
        scale = 1f
        offset = Offset.Zero
        val file = File(doc.filePath)
        when (doc.docType) {
            DocType.PDF -> {
                val count = pdfEngine.getPageCount(file)
                pageCount = count.coerceAtLeast(1)
                renderedBmp = pdfEngine.renderPage(file, pageIndex.coerceIn(0, pageCount - 1), 2000, darkRead)
            }
            DocType.IMAGE -> {
                renderedBmp = imageEngine.decodeFileBitmap(file, 2200)
            }
            else -> {
                previewContent = readerEngine.readPreview(file, doc.docType)
            }
        }
        isLoading = false
    }

    LaunchedEffect(compareDoc, splitMode) {
        val cDoc = compareDoc
        if (splitMode && cDoc != null && cDoc.docType == DocType.PDF) {
            compareBmp = pdfEngine.renderPage(File(cDoc.filePath), 0, 900, darkRead)
        } else {
            compareBmp = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("viewer_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                },
                title = {
                    Column {
                        Text(doc.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${doc.docType.badge} · ${formatFileSize(doc.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (doc.docType == DocType.PDF) {
                        IconButton(onClick = { darkRead = !darkRead }) {
                            Icon(
                                Icons.Outlined.Contrast,
                                contentDescription = "Dark read mode",
                                tint = if (darkRead) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { showSearch = !showSearch }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Find text")
                        }
                        IconButton(onClick = { viewModel.addBookmark(doc.id, pageIndex, "P.${pageIndex + 1}") }) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Bookmark")
                        }
                    }
                    IconButton(onClick = { viewModel.repository.shareFile(File(doc.filePath), doc.docType.mime) }) {
                        Icon(Icons.Outlined.Share, contentDescription = s.share)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (doc.docType == DocType.PDF) {
                        ViewerChip(
                            label = if (s.lang == AppLanguage.ID) "Edit / TTD" else "Edit / Sign",
                            icon = Icons.Outlined.EditNote,
                            onClick = { onOpenEditor(doc) }
                        )
                        ViewerChip(
                            label = if (s.lang == AppLanguage.ID) "Bandingkan" else "Split View",
                            icon = Icons.AutoMirrored.Outlined.CompareArrows,
                            onClick = {
                                if (splitMode) {
                                    splitMode = false
                                } else {
                                    showComparePicker = true
                                }
                            }
                        )
                    }
                    ViewerChip(
                        label = "AI Studio",
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = { onSendToAi(doc) }
                    )
                    ViewerChip(
                        label = if (s.lang == AppLanguage.ID) "Aplikasi Lain" else "Open With",
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        onClick = { viewModel.repository.openExternally(File(doc.filePath), doc.docType.mime) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showSearch && doc.docType == DocType.PDF) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(if (s.lang == AppLanguage.ID) "Cari teks di PDF..." else "Find text in PDF...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(onClick = {
                        scope.launch {
                            searchHits = pdfEngine.searchPages(File(doc.filePath), searchQuery)
                            if (searchHits.isNotEmpty()) pageIndex = searchHits.first()
                            else viewModel.emitMessage("Text not found.")
                        }
                    }) { Text("Find") }
                }
                if (searchHits.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        searchHits.forEach { hit ->
                            Surface(
                                onClick = { pageIndex = hit },
                                shape = RoundedCornerShape(8.dp),
                                color = if (hit == pageIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    "P.${hit + 1}",
                                    color = if (hit == pageIndex) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            if (bookmarks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bookmarks.forEach { bm ->
                        Surface(
                            onClick = { pageIndex = bm.pageIndex },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                "★ ${bm.note}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(if (darkRead) Color(0xFF0D1117) else MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> CircularProgressIndicator()
                    doc.docType == DocType.PDF || doc.docType == DocType.IMAGE -> {
                        if (splitMode && compareBmp != null) {
                            Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White)) {
                                    renderedBmp?.let {
                                        Image(it.asImageBitmap(), contentDescription = doc.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                    }
                                    Text(doc.name, modifier = Modifier.align(Alignment.TopStart).background(Color(0x99000000)).padding(6.dp), color = Color.White, fontSize = 10.sp)
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White)) {
                                    compareBmp?.let {
                                        Image(it.asImageBitmap(), contentDescription = compareDoc?.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                    }
                                    Text(compareDoc?.name.orEmpty(), modifier = Modifier.align(Alignment.TopStart).background(Color(0x99000000)).padding(6.dp), color = Color.White, fontSize = 10.sp)
                                }
                            }
                        } else {
                            renderedBmp?.let { bmp ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clipToBounds()
                                        .transformable(
                                            state = transformState,
                                            canPan = { scale > 1.01f }
                                        )
                                        .pointerInput(bmp) {
                                            detectTapGestures(
                                                onDoubleTap = {
                                                    if (scale > 1.15f) {
                                                        scale = 1f
                                                        offset = Offset.Zero
                                                    } else {
                                                        scale = 2.5f
                                                        offset = Offset.Zero
                                                    }
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = doc.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp)
                                            .onSizeChanged { imageBoxSize = it }
                                            .graphicsLayer(
                                                scaleX = scale,
                                                scaleY = scale,
                                                translationX = offset.x,
                                                translationY = offset.y
                                            )
                                    )
                                }
                            } ?: Text(
                                if (s.lang == AppLanguage.ID) "Tidak dapat menampilkan halaman." else "Unable to render page.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    previewContent != null -> {
                        val content = previewContent!!
                        if (content.zipEntries.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(content.zipEntries) { entry ->
                                    WorkTilCard {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(formatFileSize(entry.sizeBytes), fontFamily = JetBrainsMono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                content.note?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (content.tableRows.isNotEmpty()) {
                                    Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        content.tableRows.forEachIndexed { rIdx, row ->
                                            Row(
                                                modifier = Modifier
                                                    .background(
                                                        if (rIdx == 0) MaterialTheme.colorScheme.primaryContainer
                                                        else if (rIdx % 2 == 0) MaterialTheme.colorScheme.surface
                                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                                    )
                                                    .padding(vertical = 8.dp, horizontal = 8.dp)
                                            ) {
                                                row.forEach { cell ->
                                                    Text(
                                                        text = cell,
                                                        modifier = Modifier.width(116.dp).padding(horizontal = 4.dp),
                                                        fontWeight = if (rIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                    }
                                } else {
                                    WorkTilCard {
                                        Text(
                                            text = content.textContent.ifBlank { "(Empty document)" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = if (doc.docType == DocType.TXT) JetBrainsMono else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (doc.docType == DocType.PDF && pageCount > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Prev")
                    }
                    Text(
                        "${pageIndex + 1} / $pageCount",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelLarge
                    )
                    IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next")
                    }
                }
            }
        }
    }

    if (showComparePicker) {
        val pdfOthers = allDocuments.filter { it.docType == DocType.PDF && it.id != doc.id }
        AlertDialog(
            onDismissRequest = { showComparePicker = false },
            title = { Text(if (s.lang == AppLanguage.ID) "Pilih Dokumen Pembanding" else "Select Document to Compare") },
            text = {
                if (pdfOthers.isEmpty()) {
                    Text(if (s.lang == AppLanguage.ID) "Impor minimal 2 file PDF untuk perbandingan split-screen." else "Import at least 2 PDF files for split-screen compare.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pdfOthers.take(6).forEach { other ->
                            Text(
                                other.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        compareDoc = other
                                        splitMode = true
                                        showComparePicker = false
                                    }
                                    .padding(10.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showComparePicker = false }) { Text(s.close) }
            }
        )
    }
}

@Composable
private fun ViewerChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
