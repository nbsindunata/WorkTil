package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.data.DocumentRecord
import com.example.core.data.SignatureProfile
import com.example.core.engines.OverlayType
import com.example.core.engines.PdfAnnotationOverlay
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.ui.WorkTilViewModel
import com.example.ui.theme.JetBrainsMono
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfEditorScreen(
    doc: DocumentRecord,
    signatures: List<SignatureProfile>,
    viewModel: WorkTilViewModel,
    onBack: () -> Unit,
    onExported: (DocumentRecord) -> Unit,
    onOpenSignatureStudio: () -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(doc.pageCount.coerceAtLeast(1)) }
    var pageBmp by remember { mutableStateOf<Bitmap?>(null) }

    var activeTool by remember { mutableStateOf(OverlayType.SIGNATURE) }
    var selectedSig by remember(signatures) { mutableStateOf(signatures.firstOrNull()) }
    var sigScale by remember { mutableFloatStateOf(0.20f) }
    val overlays = remember { mutableStateListOf<PdfAnnotationOverlay>() }
    val currentStroke = remember { mutableStateListOf<Pair<Float, Float>>() }

    var watermarkText by remember { mutableStateOf("") }
    var addPageNumbers by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var textDialogPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var inputText by remember { mutableStateOf("") }

    LaunchedEffect(doc.id, pageIndex) {
        val file = File(doc.filePath)
        pageCount = viewModel.pdfEngine.getPageCount(file).coerceAtLeast(1)
        pageBmp = viewModel.pdfEngine.renderPage(file, pageIndex.coerceIn(0, pageCount - 1), 1800, false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back) }
                },
                title = {
                    Text(
                        if (s.lang == AppLanguage.ID) "Editor PDF & TTD" else "PDF Editor & Sign",
                        maxLines = 1,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                actions = {
                    IconButton(onClick = { showWatermarkDialog = true }) {
                        Icon(Icons.Outlined.WaterDrop, contentDescription = "Watermark")
                    }
                    IconButton(onClick = {
                        if (overlays.isNotEmpty()) overlays.removeAt(overlays.lastIndex)
                    }) {
                        Icon(Icons.Outlined.Undo, contentDescription = "Undo")
                    }
                    Button(
                        onClick = {
                            viewModel.exportEditedPdf(
                                source = doc,
                                overlays = overlays.toList(),
                                watermark = watermarkText.takeIf { it.isNotBlank() },
                                addPageNumbers = addPageNumbers,
                                onDone = onExported
                            )
                        },
                        modifier = Modifier.padding(end = 8.dp).testTag("editor_export_btn")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.save)
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
        ) {
            // Tool selector bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorToolChip("TTD", Icons.Outlined.Draw, activeTool == OverlayType.SIGNATURE) { activeTool = OverlayType.SIGNATURE }
                EditorToolChip("Text", Icons.Outlined.TextFields, activeTool == OverlayType.TEXT) { activeTool = OverlayType.TEXT }
                EditorToolChip("Freehand", Icons.Outlined.Draw, activeTool == OverlayType.FREEHAND) { activeTool = OverlayType.FREEHAND }
                EditorToolChip("Highlight", Icons.Outlined.Highlight, activeTool == OverlayType.HIGHLIGHT) { activeTool = OverlayType.HIGHLIGHT }
                EditorToolChip("Underline", Icons.Outlined.FormatUnderlined, activeTool == OverlayType.UNDERLINE) { activeTool = OverlayType.UNDERLINE }
                EditorToolChip("Strike", Icons.Outlined.StrikethroughS, activeTool == OverlayType.STRIKE) { activeTool = OverlayType.STRIKE }
                EditorToolChip("Note", Icons.Outlined.StickyNote2, activeTool == OverlayType.STICKY_NOTE) { activeTool = OverlayType.STICKY_NOTE }
                EditorToolChip("Redact", Icons.Outlined.VisibilityOff, activeTool == OverlayType.REDACT) { activeTool = OverlayType.REDACT }
            }

            if (activeTool == OverlayType.SIGNATURE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (signatures.isEmpty()) {
                        TextButton(onClick = onOpenSignatureStudio) {
                            Text(if (s.lang == AppLanguage.ID) "+ Buat Profil TTD Dulu" else "+ Create Signature First")
                        }
                    } else {
                        signatures.forEach { sig ->
                            FilterChip(
                                selected = selectedSig?.id == sig.id,
                                onClick = { selectedSig = sig },
                                label = { Text(sig.label) }
                            )
                        }
                    }
                }
                if (signatures.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (s.lang == AppLanguage.ID) "Ukuran TTD" else "Size",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = sigScale,
                            onValueChange = { sigScale = it },
                            valueRange = 0.08f..0.42f,
                            modifier = Modifier.weight(1f).height(28.dp)
                        )
                        Text(
                            "${(sigScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono
                        )
                    }
                }
            }

            Text(
                text = if (s.lang == AppLanguage.ID) {
                    "Ketuk halaman untuk menempel ${activeTool.name} · Tahan & geser untuk Freehand"
                } else {
                    "Tap page to place ${activeTool.name} · Drag for Freehand draw"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )

            val sigBitmaps = remember(signatures) {
                signatures.mapNotNull { sig ->
                    runCatching {
                        if (File(sig.imagePath).exists()) sig.imagePath to BitmapFactory.decodeFile(sig.imagePath) else null
                    }.getOrNull()
                }.toMap()
            }

            // Interactive Page Canvas with true PDF page aspect ratio
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = pageBmp
                if (bmp == null) {
                    CircularProgressIndicator()
                } else {
                    val pageAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
                    val boxAspect = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
                    val pageBoxModifier = if (pageAspect > boxAspect) {
                        Modifier.fillMaxWidth().aspectRatio(pageAspect)
                    } else {
                        Modifier.fillMaxHeight().aspectRatio(pageAspect)
                    }

                    Box(
                        modifier = pageBoxModifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .pointerInput(activeTool, pageIndex, selectedSig, sigScale, bmp) {
                                if (activeTool == OverlayType.FREEHAND) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            currentStroke.clear()
                                            currentStroke.add((offset.x / size.width).coerceIn(0f, 1f) to (offset.y / size.height).coerceIn(0f, 1f))
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val fx = (change.position.x / size.width).coerceIn(0f, 1f)
                                            val fy = (change.position.y / size.height).coerceIn(0f, 1f)
                                            currentStroke.add(fx to fy)
                                        },
                                        onDragEnd = {
                                            if (currentStroke.size >= 2) {
                                                overlays.add(
                                                    PdfAnnotationOverlay(
                                                        pageIndex = pageIndex,
                                                        type = OverlayType.FREEHAND,
                                                        xFraction = 0f,
                                                        yFraction = 0f,
                                                        points = currentStroke.toList()
                                                    )
                                                )
                                            }
                                            currentStroke.clear()
                                        }
                                    )
                                } else {
                                    detectTapGestures { offset ->
                                        val rawFx = (offset.x / size.width).coerceIn(0f, 1f)
                                        val rawFy = (offset.y / size.height).coerceIn(0f, 1f)
                                        val fx = rawFx.coerceIn(0.02f, 0.86f)
                                        val fy = rawFy.coerceIn(0.02f, 0.90f)
                                        when (activeTool) {
                                            OverlayType.TEXT, OverlayType.STICKY_NOTE -> textDialogPos = fx to fy
                                            OverlayType.SIGNATURE -> {
                                                val sig = selectedSig
                                                if (sig != null) {
                                                    val sBmp = sigBitmaps[sig.imagePath]
                                                    val sigAspect = if (sBmp != null) {
                                                        sBmp.width.toFloat() / sBmp.height.coerceAtLeast(1)
                                                    } else 2.2f
                                                    var wFrac = sigScale.coerceIn(0.08f, 0.42f)
                                                    var hFrac = (wFrac * pageAspect) / sigAspect
                                                    val maxH = 0.28f
                                                    if (hFrac > maxH) {
                                                        hFrac = maxH
                                                        wFrac = (hFrac * sigAspect) / pageAspect
                                                    }
                                                    overlays.add(
                                                        PdfAnnotationOverlay(
                                                            pageIndex = pageIndex,
                                                            type = OverlayType.SIGNATURE,
                                                            xFraction = (rawFx - wFrac / 2f).coerceIn(0f, (1f - wFrac).coerceAtLeast(0f)),
                                                            yFraction = (rawFy - hFrac / 2f).coerceIn(0f, (1f - hFrac).coerceAtLeast(0f)),
                                                            widthFraction = wFrac,
                                                            heightFraction = hFrac,
                                                            imagePath = sig.imagePath
                                                        )
                                                    )
                                                } else {
                                                    viewModel.emitMessage("Create a signature profile first.")
                                                }
                                            }
                                            OverlayType.REDACT -> overlays.add(
                                                PdfAnnotationOverlay(pageIndex, OverlayType.REDACT, fx, fy, 0.28f, 0.045f)
                                            )
                                            OverlayType.HIGHLIGHT -> overlays.add(
                                                PdfAnnotationOverlay(pageIndex, OverlayType.HIGHLIGHT, fx, fy, 0.30f, 0.03f)
                                            )
                                            OverlayType.UNDERLINE -> overlays.add(
                                                PdfAnnotationOverlay(pageIndex, OverlayType.UNDERLINE, fx, fy, 0.28f, 0.015f)
                                            )
                                            OverlayType.STRIKE -> overlays.add(
                                                PdfAnnotationOverlay(pageIndex, OverlayType.STRIKE, fx, fy, 0.28f, 0.02f)
                                            )
                                            OverlayType.FREEHAND -> Unit
                                        }
                                    }
                                }
                            }
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            overlays.filter { it.pageIndex == pageIndex }.forEach { ov ->
                                val x = ov.xFraction * size.width
                                val y = ov.yFraction * size.height
                                val w = ov.widthFraction * size.width
                                val h = ov.heightFraction * size.height
                                when (ov.type) {
                                    OverlayType.REDACT -> drawRect(Color.Black, Offset(x, y), Size(w, h))
                                    OverlayType.HIGHLIGHT -> drawRect(Color(0x88FFE66D), Offset(x, y), Size(w, h))
                                    OverlayType.UNDERLINE -> drawLine(Color(0xFF123055), Offset(x, y + h), Offset(x + w, y + h), strokeWidth = 4f)
                                    OverlayType.STRIKE -> drawLine(Color(0xFFDC2626), Offset(x, y + h / 2), Offset(x + w, y + h / 2), strokeWidth = 4f)
                                    OverlayType.STICKY_NOTE -> {
                                        drawRect(Color(0xEEFEF3C7), Offset(x, y), Size(w.coerceAtLeast(110f), h.coerceAtLeast(48f)))
                                        drawRect(Color(0xFFC6923A), Offset(x, y), Size(w.coerceAtLeast(110f), h.coerceAtLeast(48f)), style = Stroke(2f))
                                    }
                                    OverlayType.TEXT -> drawCircle(Color(0xFF123055), radius = 6f, center = Offset(x, y))
                                    OverlayType.SIGNATURE -> {
                                        val sBmp = ov.imagePath?.let { sigBitmaps[it] }
                                        if (sBmp != null) {
                                            val boxW = w.coerceAtLeast(24f)
                                            val boxH = h.coerceAtLeast(24f)
                                            val imgRatio = sBmp.width.toFloat() / sBmp.height.coerceAtLeast(1)
                                            val boxRatio = boxW / boxH
                                            val (drawW, drawH) = if (imgRatio > boxRatio) {
                                                boxW to (boxW / imgRatio)
                                            } else {
                                                (boxH * imgRatio) to boxH
                                            }
                                            val drawX = x + (boxW - drawW) / 2f
                                            val drawY = y + (boxH - drawH) / 2f
                                            drawImage(
                                                image = sBmp.asImageBitmap(),
                                                dstOffset = IntOffset(drawX.roundToInt(), drawY.roundToInt()),
                                                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(16), drawH.roundToInt().coerceAtLeast(16))
                                            )
                                        }
                                    }
                                    OverlayType.FREEHAND -> {
                                        if (ov.points.size >= 2) {
                                            val path = Path().apply {
                                                moveTo(ov.points.first().first * size.width, ov.points.first().second * size.height)
                                                ov.points.drop(1).forEach { lineTo(it.first * size.width, it.second * size.height) }
                                            }
                                            drawPath(path, Color(0xFF123055), style = Stroke(width = 5f, cap = StrokeCap.Round))
                                        }
                                    }
                                }
                            }
                            if (currentStroke.size >= 2) {
                                val path = Path().apply {
                                    moveTo(currentStroke.first().first * size.width, currentStroke.first().second * size.height)
                                    currentStroke.drop(1).forEach { lineTo(it.first * size.width, it.second * size.height) }
                                }
                                drawPath(path, Color(0xFFC6923A), style = Stroke(width = 5f, cap = StrokeCap.Round))
                            }
                        }
                    }
                }
            }

            if (pageCount > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Prev")
                    }
                    Text("${pageIndex + 1} / $pageCount", fontFamily = JetBrainsMono)
                    IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next")
                    }
                }
            }
        }
    }

    textDialogPos?.let { (fx, fy) ->
        AlertDialog(
            onDismissRequest = { textDialogPos = null; inputText = "" },
            title = { Text(if (activeTool == OverlayType.STICKY_NOTE) "Sticky Note" else "Add Text") },
            text = {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Enter text...") },
                    singleLine = activeTool == OverlayType.TEXT
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (inputText.isNotBlank()) {
                        overlays.add(
                            PdfAnnotationOverlay(
                                pageIndex = pageIndex,
                                type = activeTool,
                                xFraction = fx,
                                yFraction = fy,
                                widthFraction = 0.34f,
                                heightFraction = 0.08f,
                                text = inputText.trim()
                            )
                        )
                    }
                    inputText = ""
                    textDialogPos = null
                }) { Text(s.apply) }
            },
            dismissButton = {
                TextButton(onClick = { textDialogPos = null; inputText = "" }) { Text(s.cancel) }
            }
        )
    }

    if (showWatermarkDialog) {
        AlertDialog(
            onDismissRequest = { showWatermarkDialog = false },
            title = { Text(if (s.lang == AppLanguage.ID) "Watermark & Nomor Halaman" else "Watermark & Page Numbers") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = watermarkText,
                        onValueChange = { watermarkText = it },
                        label = { Text("Watermark (e.g. CONFIDENTIAL)") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = addPageNumbers, onCheckedChange = { addPageNumbers = it })
                        Text(if (s.lang == AppLanguage.ID) "Tambahkan nomor halaman (1/N)" else "Add page numbers (1/N)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWatermarkDialog = false }) { Text(s.done) }
            }
        )
    }
}

@Composable
private fun EditorToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
