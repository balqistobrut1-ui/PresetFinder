# PresetDrop

Aplikasi Android pencari & pengunduh preset Alight Motion dari tautan TikTok dengan penyimpanan lokal di perangkat.

## Cara Build APK Otomatis di GitHub

Repository ini sudah dilengkapi workflow GitHub Actions di `.github/workflows/build-apk.yml`.

1. **Push kode ke GitHub** (ke branch `main` atau `master`), atau jalankan manual lewat tab **Actions** → **Build Android APK** → **Run workflow**.
2. Tunggu hingga proses **Build PresetDrop APK** selesai (centang hijau).
3. Buka hasil workflow tersebut lalu unduh file pada bagian **Artifacts** → **PresetDrop-APK** (berisi `PresetDrop.apk`).
4. Jika kamu membuat tag versi (misalnya `v1.0.0`), workflow juga otomatis membuat **GitHub Release** berisi file `PresetDrop.apk` yang siap diunduh langsung.
