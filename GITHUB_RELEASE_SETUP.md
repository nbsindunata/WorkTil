# Panduan Build & Release Otomatis (Android APK + Windows EXE)

Repository ini dilengkapi GitHub Actions workflow di `.github/workflows/android-release.yml` yang otomatis merilis **2 platform** sekaligus ke menu **Releases** (tanpa memakai kuota *Actions Artifacts*):

1. **Android**: `WorkTil-Android-v1.0.<nomor>.apk`
2. **Windows (64-bit, portable)**: `WorkTil-Windows-v1.0.<nomor>-portable.zip` (ekstrak lalu jalankan `WorkTil.exe` langsung — runtime Java sudah dibundel di dalamnya).

## Fitur pada Versi Windows (`windows/`)
- Penampil dokumen universal (PDF dark-read, DOCX, PPTX, TXT, CSV, ZIP, PNG/JPG)
- Gabung, pisah, urutkan ulang PDF, Gambar → PDF, PDF → TXT
- Kompresor pintar PDF & gambar (Kecil / Seimbang / Tinggi)
- Enkripsi & dekripsi PDF (AES-128)
- Studio Tanda Tangan (gambar mouse, ketik kaligrafi, unggah foto hapus latar putih) & tempel langsung ke PDF
- Template kerja siap ekspor PDF (Invoice, Kwitansi, Cuti, Lamaran, CV, BAST)
- Kalkulator pajak PPN/PPh/Diskon, QR/Barcode Generator & Decoder, Batch Pack ZIP
- 4 tema profesional & dwibahasa (ID/EN)

> Catatan: Fitur berbasis perangkat keras/SDK khusus Android (CameraX, Biometrik sidik jari, ML Kit OCR, dan Firebase AI Logic Android) tetap eksklusif di build Android APK.

## Cara Pakai
1. Push ke branch `main` (atau buat tag `v*`, atau jalankan manual lewat **Actions → Build & Release (Android + Windows) → Run workflow**).
2. Setelah selesai, kedua file (`APK` dan `Windows ZIP`) otomatis tersedia di halaman **Releases**.

## Opsional: Tanda Tangan Rilis Android Permanen
Tambahkan 3 **Repository Secrets** di GitHub (**Settings → Secrets and variables → Actions**):
- `KEYSTORE_BASE64`: hasil `base64 -w 0 my-upload-key.jks` (alias key `upload`)
- `STORE_PASSWORD`: password keystore
- `KEY_PASSWORD`: password key alias `upload`
