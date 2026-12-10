# Mlaku V5 — UI redesign dan integrasi perangkat

Versi ini dibangun dari V3 Full Project + V4 Classic UI + Classic UI Fix + V4.1, dengan perubahan V5 di atasnya. Native Android Java, Roboto (font sistem), namespace/applicationId com.tripmind.app, Gradle 9.6.0. Tidak mengganti konfigurasi Gradle dalam patch.

## Cara instalasi

**Patch terintegrasi (disarankan untuk repository yang sedang digunakan):** simpan Mlaku_V5_Patch.zip di Downloads. Backup/commit perubahan lokal sebelum ekstraksi. Di PowerShell root repository (folder yang mempunyai gradlew.bat):

```powershell
$patch = Join-Path $env:USERPROFILE 'Downloads\Mlaku_V5_Patch.zip'
Expand-Archive -LiteralPath $patch -DestinationPath (Get-Location).Path -Force
.\gradlew.bat clean assembleDebug
```

Nyalakan Pixel 6 dari Device Manager, kemudian `.\gradlew.bat installDebug`. Buka Mlaku dari daftar aplikasi. Buat rencana baru; rencana lama tetap tersimpan. Patch berisi app/src/main, tes planner, backend Java dan dokumentasi; tidak menimpa .git, gradle, local.properties atau file rahasia. Tidak perlu menjalankan skrip ikon lagi. Jika ikon launcher lama masih di-cache, restart emulator.

**Full project**: ekstrak Mlaku_V5_Full.zip ke folder baru, buka folder Mlaku_V5 di Android Studio/Antigravity. Konfigurasi SDK lokal (compileSdk 36, minSdk 26) dan JDK sesuai konfigurasi repository. Jangan mengganti folder Git aktif dengan folder baru jika ingin mempertahankan riwayat Git. Full project tidak menyertakan local.properties dan API key.

## Yang diimplementasikan
- Splash layar penuh: logo, slogan, ilustrasi Surabaya; header melengkung, logo launcher, navigasi bawah dengan ikon garis kustom; font sistem, hijau/lime/krem.
- Beranda dengan shortcut, hero, dan rekomendasi; Jelajah dengan chip kategori, pencarian, grid 2 kolom, favorit lokal, serta akses peta. Tugu memakai aset foto yang sudah ada; tiga gambar kecil diambil dari mockup sebagai ilustrasi (diberi label); destinasi tanpa gambar memakai ikon kategori agar tidak salah foto.
- Buat Perjalanan: kartu asal, GPS, tanggal, cerita, budget total/per orang, stepper peserta, kategori chip multiselect, jam, moda, makan dan mode anggaran. Tanggal disimpan dalam model; belum memvalidasi jam operasional menurut tanggal.
- Itinerary: hero, timeline, lokasi/jam/aktivitas/biaya, tab rute/budget, alternatif, edit destinasi, simpan. Budget di bawah timeline; cadangan dan belanja opsional bukan pengeluaran wajib.
- Rute: marker itinerary aktif, A/1/2/L/D, ringkas/segmen, fokus tujuan, tombol fokus GPS, jarak dan ETA kendaraan dari OSRM bila tersedia; tidak mengarang rute ketika jaringan gagal. Jalan kaki/angkutan umum belum mempunyai routing aktual.
- Tripku: tab Rencana/Selesai/Favorit, kartu dan favorit, riwayat SQLite; status selesai saat tracking diakhiri. Aktivitas: tiga kartu statistik, status sensor yang diperbarui ketika event diterima, tanpa angka langkah dummy.
- Foto: kamera/galeri, preview, konfirmasi pengiriman gambar, endpoint backend /api/vision, hasil prediksi Gemini yang cocok dengan katalog, tambah ke itinerary jika valid. Hasil adalah state pada halaman foto, bukan screenshot statis. Pengaturan AI lanjutan dan pemeriksaan /health.
- GPS: izin fine/coarse, pemeriksaan setting lokasi, requestLocationUpdates GPS/network, getCurrentLocation pada API 30+, umur fix, akurasi, geocoder jika tersedia, lokasi manual. Lokasi perangkat di luar wilayah pilot tetap terlihat tetapi tidak otomatis dijadikan asal wisata Surabaya. Tidak ada lokasi palsu sebagai hasil GPS.

## Uji GPS

Pixel 6 bukan GPS HP asli. Emulator mengirim lokasi simulasi dari Extended Controls > Location. Pilih titik Surabaya dan Set Location, atau PowerShell:

```powershell
adb emu geo fix 112.7945 -7.2819
```

Bila adb tidak dikenali:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" emu geo fix 112.7945 -7.2819
```

Buka Buat Perjalanan > Gunakan lokasi saat ini, izinkan lokasi presisi. GPS status harus menunjukkan koordinat dari Android. Untuk HP asli: aktifkan lokasi, izinkan saat aplikasi digunakan, uji di tempat terbuka. Alamat reverse geocoding bergantung layanan perangkat/jaringan; koordinat tetap ditampilkan bila alamat gagal. Tidak memakai lokasi browser/laptop sebagai GPS Android. Simulasi emulator bukan bukti GPS fisik berhasil.

## AI backend

Terminal terpisah pada root project:

```powershell
$env:GEMINI_API_KEY = 'ISI_KEY_MILIKMU_DI_TERMINAL_LOKAL'
.\gradlew.bat :backend:run
```

Jangan commit API key atau menempel key ke APK. Default backend emulator http://10.0.2.2:8787. Pada HP asli, 10.0.2.2 tidak berlaku; gunakan backend HTTPS yang dapat dijangkau. Endpoint lokal default bind 127.0.0.1. Penggunaan di luar laptop/emulator memerlukan autentikasi dan konfigurasi deployment yang aman. /health memeriksa konfigurasi backend, bukan menjamin request Gemini berhasil. Tanpa API key, planner lokal tetap bekerja; hasil identifikasi foto tidak dipalsukan. Foto hanya dikirim setelah konfirmasi. Tidak mengklaim model Gemini cocok jika belum diuji; model diatur lewat GEMINI_MODEL bila diperlukan.

## Pengujian dan batasan

14 file Java diparse menggunakan javac compiler API (syntax only), 13 XML diparse, referensi drawable dari MainActivity tersedia, dan model TripPlanner/TripSchedule dikompilasi serta diuji pada JVM memakai stub org.json. Lima kasus budget/group dengan jadwal, biaya, kebutuhan makan dan round-trip model tanggal/asal lulus. Lihat docs/v5-model-test.txt. Android SDK dan emulator tidak tersedia di lingkungan pembuatan; build Android keseluruhan, GPS fisik, kamera, geocoder, OSRM, Gemini Vision dan render piksel belum diuji. Katalog harga/koordinat adalah estimasi, tidak ada tarif dan jam buka real-time, Firebase belum terintegrasi. Tidak ada turn-by-turn atau adaptive delay otomatis. Beberapa fitur mockup adalah adaptasi native, bukan jaminan piksel identik. Foto ilustrasi bukan dokumentasi destinasi. Jalankan build dan uji di perangkat sebelum merge ke main.
