# MTZet (versi uji)

Aplikasi Android untuk memasang tema **.mtz** di HyperOS dan MIUI, dengan bantuan **Shizuku** atau **iAdb**.
Cabang `pasang-tema` ini terpisah dari MTZ Installer gen Z di `main`, dan bisa terpasang berdampingan.

## Yang sudah berfungsi di kode
- Menghubungkan Shizuku atau iAdb
- Mengimpor .mtz (pilih file, Buka dengan, Bagikan) dan memeriksa isinya
- Memasang semua atau sebagian tema lewat aplikasi Tema bawaan, dengan beberapa cara yang dicoba bergantian
- Menggabungkan bagian dari beberapa tema menjadi .mtz baru
- Menghapus update aplikasi Tema (setelah konfirmasi) dan menyalin laporan aktivitas

- Memasang wallpaper dan nada langsung lewat API Android, tanpa aplikasi Tema

## Belum ada
- Penjaga otomatis, ubah .bak ke .mtz, dan pencadangan tema aktif

## Cara kerja
1. File disalin ke `Download/MTZet`.
2. Aplikasi membuka `ApplyThemeForScreenshot` milik aplikasi Tema secara langsung, tanpa aplikasi tambahan.
   Jika pintu itu tidak ada (misalnya di HyperOS 4), tema ditaruh di koleksi aplikasi Tema lewat Shizuku/iAdb, lalu halamannya dibuka.
   Lisensi tema tidak dibuat atau diubah, jadi aplikasi Tema tetap bisa menolak. Jika dikunci, pengguna dipandu membuka kuncinya, atau memakai Shizuku/iAdb sebagai cadangan.
3. Pengguna menekan Terapkan di aplikasi Tema.

Pintu ini tidak resmi, jadi hasilnya bergantung pada versi aplikasi Tema.

## Build
Setiap push dibangun oleh GitHub Actions. Setelah uji layar lolos, APK terbit di **Releases** dengan tag `pasang-tema-uji`.
Lokal: JDK 17, Android SDK 35, lalu `./gradlew :app:testDebugUnitTest :app:assembleDebug`.

Modul `iadb/` berisi kode penghubung resmi iAdb (lisensi MIT, lihat `iadb/LICENSE`).

`tema-tiruan/` adalah pengganti aplikasi Tema untuk uji di emulator, dan tidak ikut dirilis.
