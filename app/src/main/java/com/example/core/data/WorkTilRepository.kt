package com.example.core.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class WorkTilRepository(
    private val context: Context,
    private val database: WorkTilDatabase
) {
    val documentsDir: File get() = File(context.filesDir, "documents").apply { mkdirs() }
    val signaturesDir: File get() = File(context.filesDir, "signatures").apply { mkdirs() }
    val exportsDir: File get() = File(context.filesDir, "exports").apply { mkdirs() }

    val documents: Flow<List<DocumentRecord>> = database.documentDao().observeAll()
    val signatures: Flow<List<SignatureProfile>> = database.signatureDao().observeAll()
    val aiMessages: Flow<List<AiMessageEntity>> = database.aiMessageDao().observeAll()

    fun observeBookmarks(documentId: Long): Flow<List<DocumentBookmark>> =
        database.bookmarkDao().observeForDocument(documentId)

    suspend fun getDocumentById(id: Long): DocumentRecord? =
        database.documentDao().getById(id)

    suspend fun touchOpened(id: Long) = database.documentDao().touchOpened(id)

    suspend fun setFavorite(id: Long, favorite: Boolean) =
        database.documentDao().setFavorite(id, favorite)

    suspend fun renameDocument(doc: DocumentRecord, newName: String, folder: String = doc.folder) {
        database.documentDao().updateMeta(doc.id, newName, folder)
    }

    suspend fun saveDocumentRecord(
        name: String,
        file: File,
        type: DocType = DocType.fromFileName(name),
        pageCount: Int = 1,
        folder: String = "General",
        isEncrypted: Boolean = false,
        isSigned: Boolean = false
    ): DocumentRecord = withContext(Dispatchers.IO) {
        val record = DocumentRecord(
            name = name,
            filePath = file.absolutePath,
            type = type.name,
            sizeBytes = file.length(),
            pageCount = pageCount,
            folder = folder,
            isEncrypted = isEncrypted,
            isSigned = isSigned
        )
        val id = database.documentDao().insert(record)
        record.copy(id = id)
    }

    suspend fun deleteDocument(doc: DocumentRecord) = withContext(Dispatchers.IO) {
        runCatching { File(doc.filePath).delete() }
        database.documentDao().delete(doc)
    }

    suspend fun saveSignature(
        label: String,
        kind: SignatureKind,
        sourceMode: String,
        imageFile: File
    ): SignatureProfile = withContext(Dispatchers.IO) {
        val profile = SignatureProfile(
            label = label.ifBlank { kind.labelId },
            kind = kind.name,
            sourceMode = sourceMode,
            imagePath = imageFile.absolutePath
        )
        val id = database.signatureDao().insert(profile)
        profile.copy(id = id)
    }

    suspend fun deleteSignature(profile: SignatureProfile) = withContext(Dispatchers.IO) {
        runCatching { File(profile.imagePath).delete() }
        database.signatureDao().delete(profile)
    }

    suspend fun addBookmark(docId: Long, pageIndex: Int, note: String) {
        database.bookmarkDao().insert(
            DocumentBookmark(documentId = docId, pageIndex = pageIndex, note = note)
        )
    }

    suspend fun deleteBookmark(bookmark: DocumentBookmark) {
        database.bookmarkDao().delete(bookmark)
    }

    suspend fun addAiMessage(
        role: String,
        mode: AiMode,
        content: String,
        attachmentName: String? = null
    ) {
        database.aiMessageDao().insert(
            AiMessageEntity(
                role = role,
                mode = mode.key,
                content = content,
                attachmentName = attachmentName
            )
        )
    }

    suspend fun clearAiHistory() {
        database.aiMessageDao().clearAll()
    }

    suspend fun importUriToWorkspace(uri: Uri, folder: String = "Imported"): DocumentRecord? =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val displayName = queryDisplayName(uri) ?: "doc_${System.currentTimeMillis()}.pdf"
            val sanitized = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = uniqueFile(documentsDir, sanitized)
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            val docType = DocType.fromFileName(displayName)
            saveDocumentRecord(
                name = displayName,
                file = destFile,
                type = docType,
                folder = folder
            )
        }

    fun uniqueFile(dir: File, fileName: String): File {
        dir.mkdirs()
        val base = fileName.substringBeforeLast('.', fileName)
        val ext = fileName.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
        var candidate = File(dir, "$base$ext")
        var idx = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_${idx}$ext")
            idx++
        }
        return candidate
    }

    fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    fun shareFile(file: File, mimeType: String = "*/*") {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, file.name).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openExternally(file: File, mimeType: String) {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format("%.2f MB", mb)
}
