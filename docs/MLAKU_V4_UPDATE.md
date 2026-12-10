# Mlaku V4 — Detailed itinerary (patch untuk V3)

## Instalasi Windows
1. Simpan ZIP di Downloads. Backup perubahan lokal terlebih dahulu; patch menimpa tiga file Java utama dan menambah satu tes.
2. Buka terminal Antigravity di root project yang mempunyai `gradlew.bat`.
3. Jalankan:
   ```powershell
   $patch = Join-Path $env:USERPROFILE 'Downloads\Mlaku_V4_Patch.zip'
   Expand-Archive -LiteralPath $patch -DestinationPath (Get-Location).Path -Force
   .\gradlew.bat assembleDebug
   ```
   Gunakan `$env:USERPROFILE\Downloads` sebagai lokasi ZIP (lihat perintah chat; sesuaikan bila browser menyimpan ke tempat berbeda).
4. Nyalakan emulator Pixel 6 dan jalankan `.\gradlew.bat installDebug`. Buka ulang Mlaku, pilih Buat rencana baru (rencana lama tidak otomatis dihitung ulang).

## Perubahan
- 12 kategori multi-select, waktu mulai/selesai, moda transportasi, lokasi awal dari GPS Surabaya atau katalog/pusat kota asumsi.
- Jadwal per lokasi, waktu tiba/selesai, estimasi transfer, durasi, area, aktivitas dan biaya. Jadwal lebih dulu sebelum rincian budget.
- Kombinasi hanya diterima jika memenuhi kategori terpilih, batas waktu, waktu makan siang/malam dan budget. Alternatif berbeda jika tersedia. Ganti/tambah/hapus melakukan validasi jadwal kembali.
- Mall dibatasi maksimal dua per hari. Maksimalkan Budget dengan kategori Mall & Shopping dapat menyisihkan belanja tambahan opsional sampai Rp200.000/orang, tidak dihitung sebagai tiket atau belanja wajib. Cadangan juga bukan pengeluaran. Jika alokasi 90–98% tidak masuk akal, sisa dipertahankan.
- Rute kendaraan di peta menggunakan lokasi awal yang dipilih, urutan jadwal dan endpoint OSRM V3.

## Batasan
Katalog 39 aktivitas dan 22 opsi makan dari V3 tetap menggunakan estimasi demo, beberapa tempat makan masih berupa rekomendasi kawasan. Waktu perjalanan memakai jarak lurus dikalikan faktor dan asumsi kecepatan, bukan ETA jalan aktual; jam buka dan harga belum diverifikasi. Tidak ada jaminan tiga alternatif untuk kategori sempit. Tidak menambahkan foto per tempat, snack checkbox khusus, navigasi turn-by-turn atau penyesuaian otomatis saat terlambat. AI tetap memerlukan backend yang sudah ada. Tidak ada perubahan Gradle, manifest, atau database eksternal.

Uji JVM dilakukan pada TripPlanner dan TripSchedule dengan stub org.json untuk pengujian model, bukan Android SDK. Tes JUnit baru disertakan namun belum dijalankan melalui Gradle. Build Android dan emulator perlu diuji di laptop.
