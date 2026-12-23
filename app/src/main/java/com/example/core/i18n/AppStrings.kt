package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    ID("id", "Bahasa Indonesia"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ID
    }
}

data class AppStrings(
    val lang: AppLanguage,
    val appName: String = "WorkTil",
    val navHome: String = if (lang == AppLanguage.ID) "Beranda" else "Home",
    val navTools: String = if (lang == AppLanguage.ID) "Alat" else "Tools",
    val navAi: String = if (lang == AppLanguage.ID) "AI Studio" else "AI Studio",
    val navArchive: String = if (lang == AppLanguage.ID) "Arsip" else "Archive",
    val offlineReady: String = if (lang == AppLanguage.ID) "Ruang Kerja Privat · Offline Siap" else "Private Workspace · Offline Ready",
    val heroTitle: String = if (lang == AppLanguage.ID) "Produktivitas Dokumen Tanpa Batas" else "Seamless Document Productivity",
    val heroSubtitle: String = if (lang == AppLanguage.ID) "Cepat, terenkripsi lokal, bebas iklan & watermark." else "Fast, locally secured, ad-free & no watermarks.",
    val quickActions: String = if (lang == AppLanguage.ID) "Aksi Cepat" else "Quick Actions",
    val actionScan: String = if (lang == AppLanguage.ID) "Pindai" else "Scan",
    val actionSign: String = if (lang == AppLanguage.ID) "TTD" else "Sign",
    val actionCompress: String = if (lang == AppLanguage.ID) "Kompres" else "Compress",
    val actionMerge: String = if (lang == AppLanguage.ID) "Gabung" else "Merge",
    val recentDocs: String = if (lang == AppLanguage.ID) "Dokumen Terbaru" else "Recent Documents",
    val seeAll: String = if (lang == AppLanguage.ID) "Lihat Semua" else "See All",
    val emptyDocsTitle: String = if (lang == AppLanguage.ID) "Belum ada dokumen di ruang kerja" else "No documents in your workspace yet",
    val emptyDocsDesc: String = if (lang == AppLanguage.ID) "Impor PDF/Office, pindai kertas, atau buat dokumen dari template kerja." else "Import PDF/Office, scan paper, or create a file from a work template.",
    val importDoc: String = if (lang == AppLanguage.ID) "Impor Dokumen" else "Import Document",
    val createTemplate: String = if (lang == AppLanguage.ID) "Buat Template" else "From Template",
    val searchTools: String = if (lang == AppLanguage.ID) "Cari alat dokumen..." else "Search document tools...",
    val searchFiles: String = if (lang == AppLanguage.ID) "Cari nama file atau folder..." else "Search file name or folder...",
    val settings: String = if (lang == AppLanguage.ID) "Pengaturan" else "Settings",
    val themeTitle: String = if (lang == AppLanguage.ID) "Tema Tampilan" else "Visual Theme",
    val languageTitle: String = if (lang == AppLanguage.ID) "Bahasa Antarmuka" else "Interface Language",
    val securityTitle: String = if (lang == AppLanguage.ID) "Keamanan & Biometrik" else "Security & Biometrics",
    val appLockLabel: String = if (lang == AppLanguage.ID) "Kunci Aplikasi (Sidik Jari / PIN)" else "App Lock (Biometric / PIN)",
    val appLockDesc: String = if (lang == AppLanguage.ID) "Minta verifikasi saat membuka WorkTil" else "Require verification when opening WorkTil",
    val compressionDefault: String = if (lang == AppLanguage.ID) "Level Kompresi Default" else "Default Compression Level",
    val proTitle: String = if (lang == AppLanguage.ID) "Model Freemium Etis WorkTil" else "WorkTil Ethical Freemium",
    val proSubtitle: String = if (lang == AppLanguage.ID) "Seluruh fitur dasar offline gratis selamanya tanpa iklan & tanpa watermark. Paket Pro dirancang untuk kuota AI & cloud lanjutan." else "Core offline tools stay free forever with no ads or watermarks. Pro tier covers unlimited AI and future cloud sync.",
    val unlockTitle: String = if (lang == AppLanguage.ID) "WorkTil Terkunci" else "WorkTil Locked",
    val unlockDesc: String = if (lang == AppLanguage.ID) "Gunakan sidik jari, wajah, atau PIN perangkat untuk mengakses dokumen Anda." else "Use fingerprint, face, or device PIN to access your documents.",
    val unlockBtn: String = if (lang == AppLanguage.ID) "Buka Kunci" else "Unlock",
    // Tool categories
    val catDocs: String = if (lang == AppLanguage.ID) "Dokumen & PDF" else "Documents & PDF",
    val catSign: String = if (lang == AppLanguage.ID) "Tanda Tangan & Editor" else "Signature & Editor",
    val catScan: String = if (lang == AppLanguage.ID) "Scanner & OCR" else "Scanner & OCR",
    val catTemplates: String = if (lang == AppLanguage.ID) "Template Dokumen Kerja" else "Work Templates",
    val catSecurity: String = if (lang == AppLanguage.ID) "Keamanan Dokumen" else "Document Security",
    val catQuick: String = if (lang == AppLanguage.ID) "Utilitas Harian" else "Daily Quick Tools",
    // Common actions
    val open: String = if (lang == AppLanguage.ID) "Buka" else "Open",
    val save: String = if (lang == AppLanguage.ID) "Simpan" else "Save",
    val share: String = if (lang == AppLanguage.ID) "Bagikan" else "Share",
    val exportPdf: String = if (lang == AppLanguage.ID) "Ekspor PDF" else "Export PDF",
    val delete: String = if (lang == AppLanguage.ID) "Hapus" else "Delete",
    val copy: String = if (lang == AppLanguage.ID) "Salin" else "Copy",
    val copied: String = if (lang == AppLanguage.ID) "Disalin ke papan klip" else "Copied to clipboard",
    val cancel: String = if (lang == AppLanguage.ID) "Batal" else "Cancel",
    val close: String = if (lang == AppLanguage.ID) "Tutup" else "Close",
    val done: String = if (lang == AppLanguage.ID) "Selesai" else "Done",
    val processing: String = if (lang == AppLanguage.ID) "Memproses..." else "Processing...",
    val favorites: String = if (lang == AppLanguage.ID) "Favorit" else "Favorites",
    val allFiles: String = if (lang == AppLanguage.ID) "Semua" else "All",
    val folders: String = if (lang == AppLanguage.ID) "Folder" else "Folders",
    val signatures: String = if (lang == AppLanguage.ID) "Profil TTD" else "Signatures",
    val back: String = if (lang == AppLanguage.ID) "Kembali" else "Back",
    val retry: String = if (lang == AppLanguage.ID) "Coba Lagi" else "Retry",
    val clear: String = if (lang == AppLanguage.ID) "Bersihkan" else "Clear",
    val apply: String = if (lang == AppLanguage.ID) "Terapkan" else "Apply",
    val beforeSize: String = if (lang == AppLanguage.ID) "Sebelum" else "Before",
    val afterSize: String = if (lang == AppLanguage.ID) "Sesudah" else "After",
    val savedPercent: String = if (lang == AppLanguage.ID) "Hemat" else "Saved",
    // AI Studio
    val aiBannerTitle: String = if (lang == AppLanguage.ID) "Asisten Dokumen AI" else "AI Document Assistant",
    val aiBannerDesc: String = if (lang == AppLanguage.ID) "Ringkas, tanya isi PDF, terjemahkan & perbaiki tata bahasa secara instan." else "Summarize, chat with PDF, translate & proofread instantly.",
    val aiModeSummary: String = if (lang == AppLanguage.ID) "Ringkas" else "Summarize",
    val aiModeChat: String = if (lang == AppLanguage.ID) "Tanya PDF" else "Chat PDF",
    val aiModeTranslate: String = if (lang == AppLanguage.ID) "Terjemah" else "Translate",
    val aiModeProofread: String = if (lang == AppLanguage.ID) "Perbaiki Teks" else "Proofread",
    val aiPlaceholder: String = if (lang == AppLanguage.ID) "Tulis pertanyaan atau tempel teks dokumen..." else "Ask a question or paste document text...",
    val aiAttachDoc: String = if (lang == AppLanguage.ID) "Lampirkan PDF/TXT" else "Attach PDF/TXT",
    val aiSend: String = if (lang == AppLanguage.ID) "Kirim" else "Send",
    val aiNoContextHint: String = if (lang == AppLanguage.ID) "Tips: Lampirkan file PDF atau teks agar AI menjawab sesuai isi dokumen Anda." else "Tip: Attach a PDF or text file so AI answers from your document.",
    // Signature
    val sigDraw: String = if (lang == AppLanguage.ID) "Gambar" else "Draw",
    val sigUpload: String = if (lang == AppLanguage.ID) "Foto" else "Photo",
    val sigType: String = if (lang == AppLanguage.ID) "Ketik" else "Type",
    val sigProfileLabel: String = if (lang == AppLanguage.ID) "Nama Profil (mis. TTD Utama, Paraf, Stempel)" else "Profile Name (e.g. Main Signature, Initial, Stamp)",
    val sigRemoveBg: String = if (lang == AppLanguage.ID) "Hapus latar putih otomatis" else "Auto remove white background",
    // Quick Tools
    val calcTitle: String = if (lang == AppLanguage.ID) "Kalkulator Kerja & Pajak" else "Work & Tax Calculator",
    val qrTitle: String = if (lang == AppLanguage.ID) "QR Code & Barcode" else "QR Code & Barcode",
    val batchTitle: String = if (lang == AppLanguage.ID) "Batch Rename & ZIP" else "Batch Rename & ZIP",
    // Compression levels
    val compMax: String = if (lang == AppLanguage.ID) "Kecil / Maksimal" else "Small / Maximum",
    val compBalanced: String = if (lang == AppLanguage.ID) "Sedang / Seimbang" else "Medium / Balanced",
    val compHigh: String = if (lang == AppLanguage.ID) "Tinggi / Minim Turun" else "High / Best Quality"
)

val LocalAppStrings = staticCompositionLocalOf { AppStrings(AppLanguage.ID) }
