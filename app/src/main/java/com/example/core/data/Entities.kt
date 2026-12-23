package com.example.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DocType(val badge: String, val mime: String) {
    PDF("PDF", "application/pdf"),
    DOCX("DOCX", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    XLSX("XLSX", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PPTX("PPTX", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
    TXT("TXT", "text/plain"),
    CSV("CSV", "text/csv"),
    ZIP("ZIP", "application/zip"),
    IMAGE("IMG", "image/*"),
    OTHER("FILE", "*/*");

    companion object {
        fun fromFileName(name: String): DocType {
            val ext = name.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "pdf" -> PDF
                "docx", "doc" -> DOCX
                "xlsx", "xls" -> XLSX
                "pptx", "ppt" -> PPTX
                "txt", "md", "log" -> TXT
                "csv" -> CSV
                "zip", "rar", "7z" -> ZIP
                "jpg", "jpeg", "png", "webp" -> IMAGE
                else -> OTHER
            }
        }
    }
}

enum class SignatureKind(val labelId: String, val labelEn: String) {
    SIGNATURE("Tanda Tangan", "Signature"),
    INITIAL("Paraf", "Initial"),
    STAMP("Stempel", "Stamp")
}

enum class AiMode(val key: String) {
    SUMMARY("summary"),
    CHAT("chat"),
    TRANSLATE("translate"),
    PROOFREAD("proofread")
}

enum class CompressionLevel(val key: String, val jpegQuality: Int, val scaleFactor: Float) {
    MAX("max", 38, 0.55f),
    BALANCED("balanced", 64, 0.78f),
    HIGH("high", 84, 0.95f);

    companion object {
        fun fromKey(key: String): CompressionLevel =
            entries.firstOrNull { it.key == key } ?: BALANCED
    }
}

@Entity(tableName = "documents")
data class DocumentRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val filePath: String,
    val type: String,
    val sizeBytes: Long,
    val pageCount: Int = 1,
    val folder: String = "General",
    val isFavorite: Boolean = false,
    val isEncrypted: Boolean = false,
    val isSigned: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val docType: DocType get() = runCatching { DocType.valueOf(type) }.getOrDefault(DocType.OTHER)
}

@Entity(tableName = "signatures")
data class SignatureProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val kind: String,
    val sourceMode: String,
    val imagePath: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    val signatureKind: SignatureKind
        get() = runCatching { SignatureKind.valueOf(kind) }.getOrDefault(SignatureKind.SIGNATURE)
}

@Entity(tableName = "bookmarks")
data class DocumentBookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val mode: String,
    val content: String,
    val attachmentName: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
