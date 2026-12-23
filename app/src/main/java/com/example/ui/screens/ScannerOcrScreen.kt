package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.core.data.DocumentRecord
import com.example.core.engines.ScanFilter
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.WorkTilCard
import com.example.ui.WorkTilViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerOcrScreen(
    viewModel: WorkTilViewModel,
    onBack: () -> Unit,
    onPdfCreated: (DocumentRecord) -> Unit,
    onSendTextToAi: (String, String) -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var activeFilter by remember { mutableStateOf(ScanFilter.MAGIC_COLOR) }
    var rawPreview by remember { mutableStateOf<Bitmap?>(null) }
    var filteredPreview by remember { mutableStateOf<Bitmap?>(null) }
    val scanPages = remember { mutableStateListOf<Bitmap>() }
    var scanName by remember { mutableStateOf("Scan_WorkTil") }

    var ocrText by remember { mutableStateOf("") }
    var isOcrRunning by remember { mutableStateOf(false) }

    val imageCapture = remember { ImageCapture.Builder().build() }

    LaunchedEffect(rawPreview, activeFilter) {
        val raw = rawPreview
        if (raw != null) {
            filteredPreview = viewModel.imageEngine.applyScanFilter(raw, activeFilter)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = viewModel.imageEngine.decodeSampledBitmap(uri, 1600)
                if (bmp != null) rawPreview = bmp
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back) }
                },
                title = { Text("Smart Scanner & OCR") }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Camera / Preview Frame
            item {
                if (filteredPreview != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = filteredPreview!!.asImageBitmap(),
                            contentDescription = "Scan preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else if (hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val provider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.setSurfaceProvider(previewView.surfaceProvider)
                                    }
                                    runCatching {
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imageCapture
                                        )
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    WorkTilCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                if (s.lang == AppLanguage.ID) {
                                    "Izinkan kamera untuk scan langsung, atau pilih foto dokumen dari galeri."
                                } else {
                                    "Allow camera access to scan directly, or pick a document photo."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                                    Text(if (s.lang == AppLanguage.ID) "Izinkan Kamera" else "Allow Camera")
                                }
                                OutlinedButton(onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) {
                                    Text(if (s.lang == AppLanguage.ID) "Pilih Foto" else "Pick Photo")
                                }
                            }
                        }
                    }
                }
            }

            // Capture / Filter controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasCameraPermission && filteredPreview == null) {
                        Button(
                            onClick = {
                                imageCapture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val buffer = image.planes[0].buffer
                                            val bytes = ByteArray(buffer.remaining())
                                            buffer.get(bytes)
                                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                            image.close()
                                            if (bmp != null) rawPreview = bmp
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            viewModel.emitMessage("Capture failed: ${exception.localizedMessage}")
                                        }
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("scanner_capture_btn")
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (s.lang == AppLanguage.ID) "Potret" else "Capture")
                        }
                    } else if (filteredPreview != null) {
                        Button(
                            onClick = {
                                filteredPreview?.let { scanPages.add(it) }
                                rawPreview = null
                                filteredPreview = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (s.lang == AppLanguage.ID) "Tambah Halaman" else "Add Page")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("scanner_gallery_btn")
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (s.lang == AppLanguage.ID) "Galeri" else "Gallery")
                    }
                }
            }

            if (rawPreview != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScanFilter.entries.forEach { f ->
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text(if (s.lang == AppLanguage.ID) f.labelId else f.labelEn) }
                            )
                        }
                    }
                }
            }

            // OCR Action & Output
            item {
                WorkTilCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("OCR (Offline ML Kit)", style = MaterialTheme.typography.titleMedium)
                        }
                        if (isOcrRunning) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val target = filteredPreview ?: scanPages.lastOrNull()
                            if (target == null) {
                                viewModel.emitMessage("Capture or pick a photo first.")
                                return@Button
                            }
                            scope.launch {
                                isOcrRunning = true
                                runCatching {
                                    ocrText = viewModel.ocrEngine.recognizeText(target)
                                    if (ocrText.isBlank()) viewModel.emitMessage("No text detected.")
                                }.onFailure {
                                    viewModel.emitMessage("OCR failed: ${it.localizedMessage}")
                                }
                                isOcrRunning = false
                            }
                        },
                        enabled = (filteredPreview != null || scanPages.isNotEmpty()) && !isOcrRunning,
                        modifier = Modifier.fillMaxWidth().testTag("scanner_ocr_btn")
                    ) {
                        Text(if (s.lang == AppLanguage.ID) "Ekstrak Teks dari Gambar" else "Extract Text from Image")
                    }
                    if (ocrText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = ocrText,
                            onValueChange = { ocrText = it },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(ocrText))
                                    viewModel.emitMessage(s.copied)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.copy)
                            }
                            Button(
                                onClick = { onSendTextToAi("OCR_Scan.txt", ocrText) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AI Studio")
                            }
                        }
                    }
                }
            }

            // Export scanned pages to PDF
            if (scanPages.isNotEmpty()) {
                item {
                    WorkTilCard {
                        Text(
                            if (s.lang == AppLanguage.ID) "Antrean Scan (${scanPages.size} halaman)" else "Scan Queue (${scanPages.size} pages)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(scanPages) { idx, bmp ->
                                Box(modifier = Modifier.size(width = 80.dp, height = 104.dp)) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Page ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                    )
                                    Surface(
                                        onClick = { scanPages.removeAt(idx) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xAA000000),
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = Color.White, modifier = Modifier.padding(4.dp).size(16.dp))
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = scanName,
                            onValueChange = { scanName = it },
                            label = { Text(if (s.lang == AppLanguage.ID) "Nama PDF" else "PDF Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                viewModel.imagesToPdf(scanPages.toList(), scanName) { rec ->
                                    scanPages.clear()
                                    onPdfCreated(rec)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.exportPdf)
                        }
                    }
                }
            }
        }
    }
}
