# Mlaku V4 – Classic UI
Patch kumulatif untuk instalasi Mlaku V3/V4. Gunakan font default Android (bukan Poppins). Header berlogo, foto Surabaya, kartu budget, shortcut itinerary/rute/budget, urutan lokasi bernomor dengan jam dan biaya, peta itinerary aktif dan kontrol segmen.

Backup perubahan lokal sebelum ekstrak ZIP ke root project. Jangan ekstrak ke folder app. Nyalakan emulator dan jalankan `.\gradlew.bat installDebug`. Buat rencana baru untuk menguji.

Tidak mengganti Gradle atau manifest. Membutuhkan resource asli V3 (surabaya_hero, dll), Ui.java, dan modul pendukung. Patch memuat planner V4 tanpa perubahan algoritma. GPS aktif, fallback kelompok, dan harga aktual belum diperbaiki. Tidak ada font tambahan. Data dan routing tetap mengikuti V4. Tampilan merupakan adaptasi mockup, bukan replika piksel. Pemeriksaan sintaks Java berhasil; kompilasi Android dan emulator belum diuji.
