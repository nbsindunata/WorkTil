# Panduan Build & Release APK Otomatis di GitHub

Repository ini sudah dilengkapi GitHub Actions workflow di `.github/workflows/android-release.yml`.

## Cara Pakai (Langsung Jalan)
1. Push project ke branch `main` (atau buat tag versi seperti `v1.0.0`).
2. GitHub Actions akan otomatis membangun file APK (`WorkTil-v1.0.<nomor>.apk` atau `WorkTil-<tag>.apk`).
3. Setelah selesai, file APK langsung tersedia di menu **Releases** repository GitHub Anda (tanpa memakai kuota *Actions Artifacts*).
4. Anda juga bisa memicu build manual kapan saja lewat **Actions → Build & Release APK → Run workflow**.

## Opsional: Tanda Tangan Rilis Permanen (Direkomendasikan untuk Update / Play Store)
Jika belum disetel, workflow otomatis membuat keystore sementara agar build pertama tetap berhasil. Untuk tanda tangan permanen agar APK versi baru bisa menimpa versi lama tanpa *uninstall*, tambahkan 3 **Repository Secrets** di GitHub (**Settings → Secrets and variables → Actions**):

- `KEYSTORE_BASE64`: hasil encode base64 dari file `.jks` Anda (dengan alias key `upload`).
  ```bash
  base64 -w 0 my-upload-key.jks
  ```
- `STORE_PASSWORD`: password keystore.
- `KEY_PASSWORD`: password key alias `upload`.

> **Penting:** Jangan pernah commit file `.jks` atau `.keystore` ke repository GitHub (sudah otomatis dicegah oleh `.gitignore`).
