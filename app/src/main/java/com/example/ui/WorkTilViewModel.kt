package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.app.AppCheckStatus
import com.example.core.data.AiMessageEntity
import com.example.core.data.AiMode
import com.example.core.data.CompressionLevel
import com.example.core.data.DocType
import com.example.core.data.DocumentBookmark
import com.example.core.data.DocumentRecord
import com.example.core.data.PreferencesRepository
import com.example.core.data.SignatureKind
import com.example.core.data.SignatureProfile
import com.example.core.data.WorkTilDatabase
import com.example.core.data.WorkTilPreferences
import com.example.core.data.WorkTilRepository
import com.example.core.engines.AiAssistantEngine
import com.example.core.engines.CompressionResult
import com.example.core.engines.DocumentReaderEngine
import com.example.core.engines.ImageEngine
import com.example.core.engines.OcrEngine
import com.example.core.engines.PdfAnnotationOverlay
import com.example.core.engines.PdfEngine
import com.example.core.engines.QrEngine
import com.example.core.i18n.AppLanguage
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "WorkTilVM"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val partialText: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class WorkTilViewModel(application: Application) : AndroidViewModel(application) {
    private val db = WorkTilDatabase.getInstance(application)
    val repository = WorkTilRepository(application, db)
    val prefsRepository = PreferencesRepository(application)

    val pdfEngine = PdfEngine(application)
    val readerEngine = DocumentReaderEngine()
    val imageEngine = ImageEngine(application)
    val ocrEngine = OcrEngine()
    val qrEngine = QrEngine()
    private val aiEngine = AiAssistantEngine()

    val preferences: StateFlow<WorkTilPreferences> = prefsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkTilPreferences())

    val documents: StateFlow<List<DocumentRecord>> = repository.documents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val signatures: StateFlow<List<SignatureProfile>> = repository.signatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiMessages: StateFlow<List<AiMessageEntity>> = repository.aiMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _aiAttachedName = MutableStateFlow<String?>(null)
    val aiAttachedName: StateFlow<String?> = _aiAttachedName.asStateFlow()

    private val _aiAttachedText = MutableStateFlow<String?>(null)
    val aiAttachedText: StateFlow<String?> = _aiAttachedText.asStateFlow()

    private data class PendingAiRequest(
        val mode: AiMode,
        val userInput: String,
        val targetLang: String,
        val attachmentName: String?,
        val attachmentText: String?
    )

    private var lastAiRequest: PendingAiRequest? = null

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastCompressionResult = MutableStateFlow<CompressionResult?>(null)
    val lastCompressionResult: StateFlow<CompressionResult?> = _lastCompressionResult.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val _activeDoc = MutableStateFlow<DocumentRecord?>(null)
    val activeDoc: StateFlow<DocumentRecord?> = _activeDoc.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    fun setUnlocked(unlocked: Boolean) {
        _isUnlocked.value = unlocked
    }

    fun selectDocument(doc: DocumentRecord) {
        _activeDoc.value = doc
        viewModelScope.launch { repository.touchOpened(doc.id) }
    }

    fun emitMessage(msg: String) {
        _toastEvent.tryEmit(msg)
    }

    fun setTheme(themeId: AppThemeId) {
        viewModelScope.launch { prefsRepository.setTheme(themeId) }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (preferences.value.language == AppLanguage.ID) AppLanguage.EN else AppLanguage.ID
            prefsRepository.setLanguage(next)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefsRepository.setLanguage(lang) }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setBiometricLock(enabled)
            if (!enabled) _isUnlocked.value = true
        }
    }

    fun setDefaultCompression(level: CompressionLevel) {
        viewModelScope.launch { prefsRepository.setCompressionLevel(level) }
    }

    fun importUri(uri: Uri, onImported: ((DocumentRecord) -> Unit)? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val doc = repository.importUriToWorkspace(uri)
                if (doc != null) {
                    val pages = if (doc.docType == DocType.PDF) {
                        pdfEngine.getPageCount(File(doc.filePath))
                    } else 1
                    val updated = doc.copy(pageCount = pages)
                    db.documentDao().update(updated)
                    _activeDoc.value = updated
                    emitMessage("Imported: ${updated.name}")
                    onImported?.invoke(updated)
                } else {
                    emitMessage("Could not read selected file.")
                }
            }.onFailure {
                Log.e(TAG, "Import failed", it)
                emitMessage(it.localizedMessage ?: "Import failed")
            }
            _isBusy.value = false
        }
    }

    fun toggleFavorite(doc: DocumentRecord) {
        viewModelScope.launch { repository.setFavorite(doc.id, !doc.isFavorite) }
    }

    fun deleteDocument(doc: DocumentRecord) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
            if (_activeDoc.value?.id == doc.id) _activeDoc.value = null
            emitMessage("Deleted ${doc.name}")
        }
    }

    fun renameDocument(doc: DocumentRecord, newName: String, folder: String) {
        viewModelScope.launch {
            if (newName.isBlank()) return@launch
            repository.renameDocument(doc, newName.trim(), folder.trim().ifBlank { "General" })
            emitMessage("Renamed to $newName")
        }
    }

    fun observeBookmarks(docId: Long) = repository.observeBookmarks(docId)

    fun addBookmark(docId: Long, pageIndex: Int, note: String) {
        viewModelScope.launch {
            repository.addBookmark(docId, pageIndex, note.ifBlank { "Page ${pageIndex + 1}" })
            emitMessage("Bookmark saved (P.${pageIndex + 1})")
        }
    }

    fun deleteBookmark(bookmark: DocumentBookmark) {
        viewModelScope.launch { repository.deleteBookmark(bookmark) }
    }

    fun saveSignatureBitmap(
        label: String,
        kind: SignatureKind,
        sourceMode: String,
        bitmap: Bitmap,
        onSaved: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val dest = repository.uniqueFile(
                    repository.signaturesDir,
                    "sig_${System.currentTimeMillis()}.png"
                )
                imageEngine.savePng(bitmap, dest)
                repository.saveSignature(label, kind, sourceMode, dest)
                emitMessage("Signature saved: ${label.ifBlank { kind.labelId }}")
                onSaved?.invoke()
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Failed to save signature")
            }
            _isBusy.value = false
        }
    }

    fun deleteSignature(profile: SignatureProfile) {
        viewModelScope.launch {
            repository.deleteSignature(profile)
            emitMessage("Deleted ${profile.label}")
        }
    }

    fun exportEditedPdf(
        source: DocumentRecord,
        overlays: List<PdfAnnotationOverlay>,
        watermark: String?,
        addPageNumbers: Boolean,
        onDone: (DocumentRecord) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val base = source.name.substringBeforeLast('.')
                val dest = repository.uniqueFile(repository.exportsDir, "${base}_edited.pdf")
                val pages = pdfEngine.exportEditedPdf(
                    File(source.filePath),
                    dest,
                    overlays,
                    watermark,
                    addPageNumbers
                )
                val record = repository.saveDocumentRecord(
                    name = dest.name,
                    file = dest,
                    type = DocType.PDF,
                    pageCount = pages,
                    folder = "Edited",
                    isSigned = overlays.any { it.imagePath != null }
                )
                _activeDoc.value = record
                emitMessage("Saved: ${record.name}")
                onDone(record)
            }.onFailure {
                Log.e(TAG, "Export edited PDF failed", it)
                emitMessage(it.localizedMessage ?: "Export failed")
            }
            _isBusy.value = false
        }
    }

    fun mergeDocuments(docs: List<DocumentRecord>, outputName: String, onDone: (DocumentRecord) -> Unit) {
        viewModelScope.launch {
            if (docs.size < 2) {
                emitMessage("Select at least 2 PDF files.")
                return@launch
            }
            _isBusy.value = true
            runCatching {
                val safeName = outputName.trim().ifBlank { "Merged_${System.currentTimeMillis()}" }
                    .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
                val dest = repository.uniqueFile(repository.exportsDir, safeName)
                val pages = pdfEngine.mergePdfs(docs.map { File(it.filePath) }, dest)
                val rec = repository.saveDocumentRecord(dest.name, dest, DocType.PDF, pages, "Merged")
                emitMessage("Merged $pages pages → ${rec.name}")
                onDone(rec)
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Merge failed")
            }
            _isBusy.value = false
        }
    }

    fun splitDocument(doc: DocumentRecord, fromPage: Int, toPage: Int, onDone: (DocumentRecord) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val base = doc.name.substringBeforeLast('.')
                val dest = repository.uniqueFile(repository.exportsDir, "${base}_p${fromPage}-${toPage}.pdf")
                val pages = pdfEngine.splitPdf(File(doc.filePath), fromPage, toPage, dest)
                val rec = repository.saveDocumentRecord(dest.name, dest, DocType.PDF, pages, "Split")
                emitMessage("Extracted $pages page(s) → ${rec.name}")
                onDone(rec)
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Split failed")
            }
            _isBusy.value = false
        }
    }

    fun reorderDocument(doc: DocumentRecord, newOrderZeroBased: List<Int>, onDone: (DocumentRecord) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val base = doc.name.substringBeforeLast('.')
                val dest = repository.uniqueFile(repository.exportsDir, "${base}_reordered.pdf")
                val pages = pdfEngine.reorderPdf(File(doc.filePath), newOrderZeroBased, dest)
                val rec = repository.saveDocumentRecord(dest.name, dest, DocType.PDF, pages, "Edited")
                emitMessage("Reordered → ${rec.name}")
                onDone(rec)
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Reorder failed")
            }
            _isBusy.value = false
        }
    }

    fun compressDocument(doc: DocumentRecord, level: CompressionLevel) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val src = File(doc.filePath)
                if (doc.docType == DocType.PDF) {
                    val dest = repository.uniqueFile(
                        repository.exportsDir,
                        "${doc.name.substringBeforeLast('.')}_${level.key}.pdf"
                    )
                    val res = pdfEngine.compressPdf(src, dest, level)
                    _lastCompressionResult.value = res
                    repository.saveDocumentRecord(dest.name, dest, DocType.PDF, res.pageCount, "Compressed")
                    emitMessage("Compressed: ${dest.name}")
                } else if (doc.docType == DocType.IMAGE) {
                    val bmp = imageEngine.decodeFileBitmap(src, 2600)
                        ?: throw IllegalStateException("Cannot decode image")
                    val dest = repository.uniqueFile(
                        repository.exportsDir,
                        "${doc.name.substringBeforeLast('.')}_${level.key}.jpg"
                    )
                    val before = src.length()
                    imageEngine.compressImage(bmp, dest, level)
                    bmp.recycle()
                    val res = CompressionResult(dest, before, dest.length(), 1)
                    _lastCompressionResult.value = res
                    repository.saveDocumentRecord(dest.name, dest, DocType.IMAGE, 1, "Compressed")
                    emitMessage("Compressed image: ${dest.name}")
                } else {
                    val dest = repository.uniqueFile(
                        repository.exportsDir,
                        "${doc.name.substringBeforeLast('.')}.zip"
                    )
                    val before = src.length()
                    val after = readerEngine.createZipArchive(listOf(src), dest)
                    _lastCompressionResult.value = CompressionResult(dest, before, after, 1)
                    repository.saveDocumentRecord(dest.name, dest, DocType.ZIP, 1, "Compressed")
                    emitMessage("Packed ZIP: ${dest.name}")
                }
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Compression failed")
            }
            _isBusy.value = false
        }
    }

    fun imagesToPdf(bitmaps: List<Bitmap>, name: String, onDone: (DocumentRecord) -> Unit) {
        viewModelScope.launch {
            if (bitmaps.isEmpty()) return@launch
            _isBusy.value = true
            runCatching {
                val safe = name.trim().ifBlank { "Scan_${System.currentTimeMillis()}" }
                    .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
                val dest = repository.uniqueFile(repository.exportsDir, safe)
                val pages = pdfEngine.imagesToPdf(bitmaps, dest)
                val rec = repository.saveDocumentRecord(dest.name, dest, DocType.PDF, pages, "Scans")
                _activeDoc.value = rec
                emitMessage("Created PDF ($pages pages): ${rec.name}")
                onDone(rec)
            }.onFailure {
                emitMessage(it.localizedMessage ?: "PDF creation failed")
            }
            _isBusy.value = false
        }
    }

    fun pdfToImages(doc: DocumentRecord) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val prefix = doc.name.substringBeforeLast('.')
                val files = pdfEngine.pdfToImages(File(doc.filePath), repository.exportsDir, prefix)
                files.forEach { f ->
                    repository.saveDocumentRecord(f.name, f, DocType.IMAGE, 1, "Converted")
                }
                emitMessage("Exported ${files.size} image(s) to Archive.")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "PDF→Image failed")
            }
            _isBusy.value = false
        }
    }

    fun pdfToTextFile(doc: DocumentRecord, onDone: (DocumentRecord) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val text = pdfEngine.extractText(File(doc.filePath))
                val dest = repository.uniqueFile(
                    repository.exportsDir,
                    "${doc.name.substringBeforeLast('.')}.txt"
                )
                readerEngine.writeTextToFile(text.ifBlank { "(No embedded text found — use OCR for scanned PDFs)" }, dest)
                val rec = repository.saveDocumentRecord(dest.name, dest, DocType.TXT, 1, "Converted")
                emitMessage("Exported text: ${rec.name}")
                onDone(rec)
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Conversion failed")
            }
            _isBusy.value = false
        }
    }

    fun encryptPdf(doc: DocumentRecord, password: String) {
        viewModelScope.launch {
            if (password.length < 3) {
                emitMessage("Password must be at least 3 characters.")
                return@launch
            }
            _isBusy.value = true
            runCatching {
                val dest = repository.uniqueFile(
                    repository.exportsDir,
                    "${doc.name.substringBeforeLast('.')}_locked.pdf"
                )
                pdfEngine.encryptPdf(File(doc.filePath), dest, password)
                repository.saveDocumentRecord(
                    dest.name, dest, DocType.PDF, doc.pageCount, "Protected", isEncrypted = true
                )
                emitMessage("Encrypted: ${dest.name}")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Encryption failed")
            }
            _isBusy.value = false
        }
    }

    fun decryptPdf(doc: DocumentRecord, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val dest = repository.uniqueFile(
                    repository.exportsDir,
                    "${doc.name.substringBeforeLast('.')}_unlocked.pdf"
                )
                pdfEngine.decryptPdf(File(doc.filePath), dest, password)
                repository.saveDocumentRecord(
                    dest.name, dest, DocType.PDF, doc.pageCount, "General", isEncrypted = false
                )
                emitMessage("Unlocked: ${dest.name}")
            }.onFailure {
                emitMessage("Wrong password or cannot decrypt PDF.")
            }
            _isBusy.value = false
        }
    }

    fun createTemplatePdf(
        title: String,
        subtitle: String,
        fileName: String,
        sections: List<Pair<String, String>>,
        footer: String,
        onDone: (DocumentRecord) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val dest = repository.uniqueFile(
                    repository.exportsDir,
                    fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                )
                val pages = pdfEngine.generateStructuredPdf(title, subtitle, sections, footer, dest)
                val rec = repository.saveDocumentRecord(dest.name, dest, DocType.PDF, pages, "Templates")
                _activeDoc.value = rec
                emitMessage("Created: ${rec.name}")
                onDone(rec)
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Template export failed")
            }
            _isBusy.value = false
        }
    }

    fun packZip(docs: List<DocumentRecord>, zipName: String) {
        viewModelScope.launch {
            if (docs.isEmpty()) return@launch
            _isBusy.value = true
            runCatching {
                val safe = zipName.trim().ifBlank { "WorkTil_Archive_${System.currentTimeMillis()}" }
                    .let { if (it.endsWith(".zip", true)) it else "$it.zip" }
                val dest = repository.uniqueFile(repository.exportsDir, safe)
                readerEngine.createZipArchive(docs.map { File(it.filePath) }, dest)
                repository.saveDocumentRecord(dest.name, dest, DocType.ZIP, docs.size, "Archives")
                emitMessage("Packed ${docs.size} files → ${dest.name}")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "ZIP failed")
            }
            _isBusy.value = false
        }
    }

    fun batchRename(docs: List<DocumentRecord>, prefix: String) {
        viewModelScope.launch {
            if (docs.isEmpty() || prefix.isBlank()) return@launch
            docs.forEachIndexed { idx, doc ->
                val ext = doc.name.substringAfterLast('.', "")
                val suffix = if (ext.isNotEmpty()) ".$ext" else ""
                val newName = "${prefix.trim()}_${idx + 1}$suffix"
                repository.renameDocument(doc, newName)
            }
            emitMessage("Renamed ${docs.size} files.")
        }
    }

    // AI Studio functions
    fun attachDocumentForAi(doc: DocumentRecord) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val file = File(doc.filePath)
                val text = when (doc.docType) {
                    DocType.PDF -> {
                        val embedded = pdfEngine.extractText(file)
                        if (embedded.isNotBlank()) {
                            embedded
                        } else {
                            // Scanned or rasterized PDF fallback: run on-device OCR on first 3 pages
                            val totalPages = pdfEngine.getPageCount(file).coerceAtLeast(1)
                            val pagesToScan = minOf(totalPages, 3)
                            val sb = StringBuilder()
                            for (i in 0 until pagesToScan) {
                                val bmp = pdfEngine.renderPage(file, i, 1400, false)
                                if (bmp != null) {
                                    val pageText = runCatching { ocrEngine.recognizeText(bmp) }.getOrDefault("")
                                    bmp.recycle()
                                    if (pageText.isNotBlank()) {
                                        if (sb.isNotEmpty()) sb.append("\n\n")
                                        sb.append(pageText)
                                    }
                                }
                            }
                            sb.toString().trim()
                        }
                    }
                    DocType.IMAGE -> {
                        val bmp = imageEngine.decodeFileBitmap(file, 1600)
                        if (bmp != null) ocrEngine.recognizeText(bmp).also { bmp.recycle() } else ""
                    }
                    else -> readerEngine.readPreview(file, doc.docType).textContent
                }
                _aiAttachedName.value = doc.name
                _aiAttachedText.value = text.ifBlank { "(No extractable text found in ${doc.name})" }
                emitMessage("Attached: ${doc.name}")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Could not read document text")
            }
            _isBusy.value = false
        }
    }

    fun attachRawTextForAi(label: String, text: String) {
        _aiAttachedName.value = label
        _aiAttachedText.value = text
    }

    fun clearAiAttachment() {
        _aiAttachedName.value = null
        _aiAttachedText.value = null
    }

    fun sendAiPrompt(mode: AiMode, userInput: String, targetLang: String = "English") {
        val trimmed = userInput.trim()
        if (trimmed.isEmpty() && _aiAttachedText.value.isNullOrBlank()) {
            emitMessage(
                if (preferences.value.language == AppLanguage.ID) {
                    "Ketik pertanyaan atau lampirkan dokumen terlebih dahulu."
                } else {
                    "Enter text or attach a document first."
                }
            )
            return
        }
        val attachmentName = _aiAttachedName.value
        val attachmentText = _aiAttachedText.value
        val displayPrompt = trimmed.ifBlank { mode.name }
        val req = PendingAiRequest(mode, displayPrompt, targetLang, attachmentName, attachmentText)
        lastAiRequest = req

        viewModelScope.launch {
            repository.addAiMessage("user", mode, displayPrompt, attachmentName)
            executeAiRequest(req)
        }
    }

    fun retryLastAiPrompt() {
        val req = lastAiRequest ?: return
        viewModelScope.launch {
            executeAiRequest(req)
        }
    }

    private suspend fun executeAiRequest(req: PendingAiRequest) {
        _aiState.value = AiUiState.Loading
        try {
            val fullText = aiEngine.streamResponse(
                mode = req.mode,
                userInput = req.userInput,
                attachedDocumentText = req.attachmentText,
                attachedName = req.attachmentName,
                language = preferences.value.language,
                targetTranslationLang = req.targetLang,
                onChunk = { partial ->
                    _aiState.value = AiUiState.Streaming(partial)
                }
            )
            if (fullText.isNotBlank()) {
                repository.addAiMessage("model", req.mode, fullText, req.attachmentName)
                _aiState.value = AiUiState.Idle
            } else {
                _aiState.value = AiUiState.Error(
                    if (preferences.value.language == AppLanguage.ID) {
                        "Model AI mengembalikan respons kosong."
                    } else {
                        "Model returned an empty response."
                    }
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI timed out", e)
            _aiState.value = AiUiState.Error(
                if (preferences.value.language == AppLanguage.ID) {
                    "Waktu tunggu habis. Periksa koneksi internet dan coba lagi."
                } else {
                    "Request timed out. Check connection and try again."
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI request failed", e)
            _aiState.value = AiUiState.Error(formatAiError(e))
        }
    }

    private fun formatAiError(e: Exception): String {
        val isId = preferences.value.language == AppLanguage.ID
        val base = buildString {
            append(e.javaClass.simpleName)
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
            if (msg != null) append(": ").append(msg)
            val causeMsg = e.cause?.localizedMessage?.takeIf { it.isNotBlank() && it != msg }
            if (causeMsg != null) append(" (").append(causeMsg).append(")")
        }
        val lower = base.lowercase()
        val initErr = AppCheckStatus.lastInitError
        val hint = when {
            initErr != null ->
                if (isId) "\n\nInfo App Check: $initErr" else "\n\nApp Check init info: $initErr"
            "app check" in lower || "recaptcha" in lower || "403" in lower || "attestation" in lower ->
                if (isId) {
                    "\n\nKemungkinan penyebab: verifikasi App Check/reCAPTCHA ditolak pada APK Release yang ditandatangani dengan keystore berbeda dari yang terdaftar di Firebase."
                } else {
                    "\n\nLikely cause: App Check/reCAPTCHA attestation was rejected (e.g. a Release APK signed with a keystore not registered in Firebase)."
                }
            "unable to resolve host" in lower || "failed to connect" in lower || "network" in lower ->
                if (isId) "\n\nPeriksa koneksi internet perangkat Anda." else "\n\nPlease check your internet connection."
            else -> ""
        }
        return base + hint
    }

    fun clearAiHistory() {
        viewModelScope.launch {
            repository.clearAiHistory()
            lastAiRequest = null
            _aiState.value = AiUiState.Idle
        }
    }

    fun dismissAiError() {
        _aiState.value = AiUiState.Idle
    }
}
