package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.data.SignatureKind
import com.example.core.data.SignatureProfile
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.SectionHeader
import com.example.core.ui.WorkTilCard
import com.example.ui.WorkTilViewModel
import com.example.ui.theme.DancingScript
import com.example.ui.theme.GreatVibes
import kotlinx.coroutines.launch
import java.io.File

private enum class SigInputMode { DRAW, UPLOAD, TYPE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureStudioScreen(
    signatures: List<SignatureProfile>,
    viewModel: WorkTilViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(SigInputMode.DRAW) }
    var profileLabel by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf(SignatureKind.SIGNATURE) }
    var inkColor by remember { mutableStateOf(Color(0xFF0F2647)) }

    // Draw state
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val activeStroke = remember { mutableStateListOf<Offset>() }
    var canvasWidthPx by remember { mutableIntStateOf(900) }
    var canvasHeightPx by remember { mutableIntStateOf(420) }

    // Upload photo state
    var uploadedRaw by remember { mutableStateOf<Bitmap?>(null) }
    var uploadedProcessed by remember { mutableStateOf<Bitmap?>(null) }
    var removeWhiteBg by remember { mutableStateOf(true) }

    // Type calligraphy state
    var typedName by remember { mutableStateOf("") }
    var useGreatVibes by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = viewModel.imageEngine.decodeSampledBitmap(uri, 1600)
                if (bmp != null) {
                    uploadedRaw = bmp
                    uploadedProcessed = if (removeWhiteBg) {
                        viewModel.imageEngine.removeWhiteBackground(bmp)
                    } else bmp
                }
            }
        }
    }

    val inkChoices = listOf(Color(0xFF0F2647), Color(0xFF111827), Color(0xFF1D4ED8), Color(0xFFB91C1C))

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back) }
                },
                title = { Text(if (s.lang == AppLanguage.ID) "Studio Tanda Tangan" else "Signature Studio") }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == SigInputMode.DRAW,
                        onClick = { mode = SigInputMode.DRAW },
                        label = { Text(s.sigDraw) },
                        modifier = Modifier.testTag("sig_mode_draw")
                    )
                    FilterChip(
                        selected = mode == SigInputMode.UPLOAD,
                        onClick = { mode = SigInputMode.UPLOAD },
                        label = { Text(s.sigUpload) },
                        modifier = Modifier.testTag("sig_mode_upload")
                    )
                    FilterChip(
                        selected = mode == SigInputMode.TYPE,
                        onClick = { mode = SigInputMode.TYPE },
                        label = { Text(s.sigType) },
                        modifier = Modifier.testTag("sig_mode_type")
                    )
                }
            }

            item {
                WorkTilCard {
                    OutlinedTextField(
                        value = profileLabel,
                        onValueChange = { profileLabel = it },
                        label = { Text(s.sigProfileLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sig_label_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SignatureKind.entries.forEach { kind ->
                            FilterChip(
                                selected = selectedKind == kind,
                                onClick = { selectedKind = kind },
                                label = { Text(if (s.lang == AppLanguage.ID) kind.labelId else kind.labelEn) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (s.lang == AppLanguage.ID) "Warna Tinta" else "Ink Color", style = MaterialTheme.typography.labelMedium)
                        inkChoices.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (inkColor == c) 3.dp else 1.dp,
                                        color = if (inkColor == c) MaterialTheme.colorScheme.secondary else Color.LightGray,
                                        shape = CircleShape
                                    )
                                    .clickable { inkColor = c }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    when (mode) {
                        SigInputMode.DRAW -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                canvasWidthPx = size.width.coerceAtLeast(1)
                                                canvasHeightPx = size.height.coerceAtLeast(1)
                                                activeStroke.clear()
                                                activeStroke.add(start)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                activeStroke.add(change.position)
                                            },
                                            onDragEnd = {
                                                if (activeStroke.size > 1) strokes.add(activeStroke.toList())
                                                activeStroke.clear()
                                            }
                                        )
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    // subtle baseline
                                    drawLine(
                                        Color(0xFFE2E8F0),
                                        Offset(32f, size.height * 0.78f),
                                        Offset(size.width - 32f, size.height * 0.78f),
                                        strokeWidth = 2f
                                    )
                                    val drawList = strokes + listOf(activeStroke.toList())
                                    drawList.forEach { pts ->
                                        if (pts.size >= 2) {
                                            val p = Path().apply {
                                                moveTo(pts.first().x, pts.first().y)
                                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                                            }
                                            drawPath(
                                                p,
                                                color = inkColor,
                                                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { strokes.clear(); activeStroke.clear() },
                                    modifier = Modifier.weight(1f)
                                ) { Text(s.clear) }
                                Button(
                                    onClick = {
                                        if (strokes.isEmpty()) {
                                            viewModel.emitMessage("Draw a signature first.")
                                            return@Button
                                        }
                                        val bmp = renderStrokesToBitmap(
                                            strokes = strokes,
                                            srcW = canvasWidthPx,
                                            srcH = canvasHeightPx,
                                            colorInt = inkColor.toArgb()
                                        )
                                        viewModel.saveSignatureBitmap(
                                            label = profileLabel.ifBlank { selectedKind.labelId },
                                            kind = selectedKind,
                                            sourceMode = "DRAW",
                                            bitmap = bmp
                                        ) {
                                            strokes.clear()
                                            profileLabel = ""
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("sig_save_btn")
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.save)
                                }
                            }
                        }

                        SigInputMode.UPLOAD -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                uploadedProcessed?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Uploaded Signature",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(12.dp)
                                    )
                                } ?: Text(
                                    if (s.lang == AppLanguage.ID) "Pilih foto tanda tangan di kertas putih" else "Pick a photo of your signature on white paper",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = removeWhiteBg,
                                    onCheckedChange = { checked ->
                                        removeWhiteBg = checked
                                        uploadedRaw?.let { raw ->
                                            scope.launch {
                                                uploadedProcessed = if (checked) viewModel.imageEngine.removeWhiteBackground(raw) else raw
                                            }
                                        }
                                    }
                                )
                                Text(s.sigRemoveBg, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(s.sigUpload)
                                }
                                Button(
                                    onClick = {
                                        uploadedProcessed?.let { bmp ->
                                            viewModel.saveSignatureBitmap(
                                                label = profileLabel.ifBlank { selectedKind.labelId },
                                                kind = selectedKind,
                                                sourceMode = "IMAGE",
                                                bitmap = bmp
                                            ) {
                                                profileLabel = ""
                                            }
                                        }
                                    },
                                    enabled = uploadedProcessed != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(s.save)
                                }
                            }
                        }

                        SigInputMode.TYPE -> {
                            OutlinedTextField(
                                value = typedName,
                                onValueChange = { typedName = it },
                                label = { Text(if (s.lang == AppLanguage.ID) "Ketik Nama Lengkap / Inisial" else "Type Full Name / Initials") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("sig_type_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !useGreatVibes,
                                    onClick = { useGreatVibes = false },
                                    label = { Text("Dancing Script") }
                                )
                                FilterChip(
                                    selected = useGreatVibes,
                                    onClick = { useGreatVibes = true },
                                    label = { Text("Great Vibes") }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = typedName.ifBlank { "WorkTil Signature" },
                                    fontFamily = if (useGreatVibes) GreatVibes else DancingScript,
                                    fontSize = 38.sp,
                                    color = inkColor
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val text = typedName.trim()
                                    if (text.isEmpty()) return@Button
                                    val fontRes = if (useGreatVibes) R.font.great_vibes else R.font.dancing_script
                                    val tf = ResourcesCompat.getFont(context, fontRes) ?: Typeface.SERIF
                                    val bmp = renderTextToBitmap(text, tf, inkColor.toArgb())
                                    viewModel.saveSignatureBitmap(
                                        label = profileLabel.ifBlank { text },
                                        kind = selectedKind,
                                        sourceMode = "TYPED",
                                        bitmap = bmp
                                    ) {
                                        profileLabel = ""
                                    }
                                },
                                enabled = typedName.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.save)
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "${s.signatures} (${signatures.size})")
            }

            items(signatures, key = { it.id }) { sig ->
                val bmp = remember(sig.imagePath) {
                    runCatching {
                        if (File(sig.imagePath).exists()) android.graphics.BitmapFactory.decodeFile(sig.imagePath) else null
                    }.getOrNull()
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            bmp?.let {
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = sig.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sig.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${sig.signatureKind.let { if (s.lang == AppLanguage.ID) it.labelId else it.labelEn }} · ${sig.sourceMode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteSignature(sig) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete)
                        }
                    }
                }
            }
        }
    }
}

private fun renderStrokesToBitmap(
    strokes: List<List<Offset>>,
    srcW: Int,
    srcH: Int,
    colorInt: Int
): Bitmap {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var maxY = Float.MIN_VALUE
    strokes.forEach { pts ->
        pts.forEach { pt ->
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.x > maxX) maxX = pt.x
            if (pt.y > maxY) maxY = pt.y
        }
    }
    if (minX > maxX || minY > maxY) {
        minX = 0f; minY = 0f
        maxX = srcW.toFloat().coerceAtLeast(100f)
        maxY = srcH.toFloat().coerceAtLeast(100f)
    }

    val pad = 20f
    val cropLeft = minX - pad
    val cropTop = minY - pad
    val cropW = (maxX - minX + pad * 2f).coerceAtLeast(48f)
    val cropH = (maxY - minY + pad * 2f).coerceAtLeast(48f)

    // Uniform scale factor preserves exact 1:1 stroke aspect ratio
    val uniformScale = (900f / maxOf(cropW, cropH)).coerceIn(1f, 3.5f)
    val outW = (cropW * uniformScale).toInt().coerceIn(120, 1200)
    val outH = (cropH * uniformScale).toInt().coerceIn(120, 1200)

    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(AndroidColor.TRANSPARENT)
    val canvas = AndroidCanvas(bmp)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorInt
        strokeWidth = 7f * uniformScale
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    strokes.forEach { pts ->
        if (pts.size >= 2) {
            val path = AndroidPath()
            path.moveTo((pts.first().x - cropLeft) * uniformScale, (pts.first().y - cropTop) * uniformScale)
            pts.drop(1).forEach {
                path.lineTo((it.x - cropLeft) * uniformScale, (it.y - cropTop) * uniformScale)
            }
            canvas.drawPath(path, paint)
        }
    }
    return bmp
}

private fun renderTextToBitmap(text: String, typeface: Typeface, colorInt: Int): Bitmap {
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorInt
        textSize = 112f
        this.typeface = typeface
        textAlign = AndroidPaint.Align.CENTER
    }
    val fm = paint.fontMetrics
    val textW = paint.measureText(text).coerceAtLeast(80f)
    val textH = (fm.descent - fm.ascent).coerceAtLeast(60f)
    val outW = (textW + 64f).toInt().coerceIn(180, 1600)
    val outH = (textH + 40f).toInt().coerceIn(100, 600)
    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(AndroidColor.TRANSPARENT)
    val canvas = AndroidCanvas(bmp)
    val y = (outH / 2f) - ((fm.descent + fm.ascent) / 2f)
    canvas.drawText(text, outW / 2f, y, paint)
    return bmp
}
