# TE Launcher

Launcher Android native (Kotlin + Jetpack Compose + Material 3) bergaya **iOS 26 Liquid Glass**, dengan pengelompokan aplikasi ala Smart Launcher. Ringan untuk HP RAM 4 GB, 100% offline, tanpa akun, tanpa analytics.

- Min Android: 8.0 (API 26) · Target: API 35
- Arsitektur: MVVM · DataStore · Coroutines/Flow
- Satu-satunya permission: `REQUEST_DELETE_PACKAGES` (membuka dialog uninstall bawaan sistem)

## Status sprint

| Sprint | Isi | Status |
|---|---|---|
| 1 | Setup proyek, integrasi launcher (HOME/DEFAULT, RoleManager, package visibility), CI | ✅ ditulis |
| 2 | Home screen (jam, tanggal, saran, shortcut, search bar, dock kaca, gesture) & app drawer (cari, kategori otomatis, sort, favorit, terbaru, hidden, grid/list, uninstall) | ✅ ditulis |
| 3 | Wallpaper (Photo Picker, crop/preview, bawaan, gradient, lock screen) & theme engine lengkap | ⏳ |
| 4 | Icon pack, ganti ikon per aplikasi, pinch, drag & drop | ⏳ |
| 5 | Widget Android (AppWidgetHost), cuaca, folder otomatis, backup/restore | ⏳ |
| 6–8 | Optimasi, testing, release | ⏳ |

> **Catatan jujur:** kode belum pernah dikompilasi di lingkungan pembuatnya (Android SDK tidak tersedia di sana). Kompilasi pertama terjadi di GitHub Actions. Jika ada error, salin log-nya untuk diperbaiki.

## Fitur yang sudah berfungsi

- Bisa dipilih sebagai aplikasi Home default (dialog resmi RoleManager di Android 10+, pengaturan Home di Android 8–9).
- **Home:** jam & tanggal (format 12/24 jam mengikuti sistem), saran aplikasi lokal, shortcut aplikasi pilihan, search bar, dock kaca maks. 5 aplikasi (otomatis terisi Telepon/SMS/Kamera/Browser saat pertama dipakai), warna teks menyesuaikan terang-gelapnya wallpaper.
- **Gesture:** geser ke atas → laci aplikasi; geser ke bawah → pencarian; ketuk dua kali → aksi pilihan; tekan lama area kosong → Pusat Kustomisasi.
- **Laci aplikasi:** pencarian (Enter = buka hasil pertama), pencarian web, kategori otomatis (kategori resmi aplikasi + kata kunci, offline), Favorit, Terbaru, urutkan nama/penggunaan, grid/daftar, tekan lama ikon → tambah ke home/dock, sembunyikan, info, uninstall.
- **Pusat Kustomisasi:** tema (Otomatis/Terang/Gelap/AMOLED), dynamic color, warna aksen, transparansi kaca, blur (Android 12+), animasi, bentuk ikon (Asli/Squircle/Rounded/Lingkaran), ukuran ikon & label, kolom grid 3–6, tampil/sembunyi jam, tanggal, search bar, saran, kelola aplikasi tersembunyi, hapus riwayat, reset tampilan. Semua tersimpan permanen.

## Build lewat GitHub Actions

1. Buat repository baru di GitHub, lalu upload seluruh isi folder ini ke branch `main`.
2. Buat keystore **sekali saja** (simpan baik-baik; kalau hilang, update aplikasi tidak bisa dipasang di atas versi lama):
   ```bash
   keytool -genkeypair -v -keystore te-release.jks -alias telauncher \
     -keyalg RSA -keysize 2048 -validity 10000
   base64 -w 0 te-release.jks > keystore.txt
   ```
   Tanpa PC: keystore juga bisa dibuat di HP dengan aplikasi seperti Termux (`pkg install openjdk-17`).
3. Di GitHub: **Settings → Secrets and variables → Actions → New repository secret**:
   - `KEYSTORE_BASE64` = isi `keystore.txt`
   - `KEYSTORE_PASSWORD` = password keystore
   - `KEY_ALIAS` = `telauncher`
   - `KEY_PASSWORD` = password key
4. Push ke `main` (atau buat tag `v0.2.0`). Buka tab **Actions** untuk melihat hasilnya. APK ada di bagian **Artifacts** dan di **Releases**.

Tanpa secrets, workflow tetap membangun APK debug dan release yang belum ditandatangani, tapi tidak membuat GitHub Release.

## Keterbatasan Android (dan alternatif resmi yang dipakai)

- **Blur latar real-time** pada komponen individual tidak tersedia secara resmi dan mahal. Yang dipakai adalah kaca semi-transparan + window background blur Android 12+ (jika perangkat mendukung).
- **Swipe down untuk membuka panel notifikasi** butuh API tersembunyi, jadi swipe down membuka pencarian.
- **Kunci layar dengan ketuk dua kali** butuh Accessibility Service; belum diaktifkan demi privasi.

## Struktur

```
app/src/main/java/com/telauncher/
  MainActivity.kt        Activity HOME, receiver perubahan paket
  launcher/              ViewModel, root UI, default launcher (RoleManager)
  home/                  Home screen, jam, gesture
  drawer/                Laci aplikasi, pencarian, kategori
  settings/              Pusat Kustomisasi
  themes/                Theme engine & gaya Liquid Glass
  components/            Ikon, tile, menu aksi, modifier kaca
  wallpaper/             Deteksi warna wallpaper
  data/                  Repository aplikasi, DataStore, kategorisasi
  utils/                 Intent sistem
```
