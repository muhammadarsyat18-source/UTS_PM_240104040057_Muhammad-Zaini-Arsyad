# KampusCare

Aplikasi Android untuk mencatat temuan fasilitas kampus di perangkat. Muhammad Zaini Arsyad · 240104040057 · TI24B. UTS Pemrograman Mobile, Muhayat, M.IT.

## Membuka dan menjalankan

1. Di Android Studio, pilih **Open** dan buka folder ini (berisi `settings.gradle.kts`).
2. Gunakan **Gradle JDK 17** di pengaturan Gradle. SDK Platform 36 diperlukan untuk build. Tunggu proses sinkronisasi.
3. Pilih konfigurasi **app**, pilih Android API 26 atau lebih tinggi, lalu tekan **Run**. Pengujian proyek menggunakan Pixel 7, Android 17/API 37.
4. Untuk build dari terminal Windows dengan JDK 17, jalankan `.\gradlew.bat assembleDebug testDebugUnitTest`. APK tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

Gradle Wrapper 8.13 · Android Gradle Plugin 8.13.1 · Kotlin 2.2.21 · KSP 2.3.12 · Room 3.0.3 · compileSdk 36 · targetSdk 36 · minSdk 26. Package aplikasi `id.antasari.uts.kampuscare.zaini`.

## Alur aplikasi

Beranda memperlihatkan jumlah dalam database, tombol tambah, tautan daftar, dan pengaturan. Pada daftar, pilih baris untuk membaca rincian. Formulir dibuka dengan explicit Intent saat menambah atau mengubah. Menyimpan atau membatalkan formulir membawa pengguna ke layar asal. Penghapusan meminta konfirmasi. Pengaturan memuat pilihan urutan dan identitas pengembang.

Judul menerima 5–100 karakter, lokasi 3–80, dan deskripsi 20–500 setelah spasi tepi dihapus. Kategori wajib dipilih dari Penerangan, Kebersihan, Perabot, Jaringan, atau Lainnya. Pada pemasangan baru, pengguna membuat catatannya lewat formulir. Database dan preferensi disimpan lokal; aplikasi tidak meminta akses internet.

## Struktur

| Berkas | Tanggung jawab |
|---|---|
| `MainActivity.kt`, `Layar.kt` | Beranda, Daftar, Rincian, Pengaturan, riwayat navigasi dan adapter RecyclerView. Binding pada Fragment hanya hidup bersama view dan pengamat memakai viewLifecycleOwner. |
| `FormActivity.kt` | Menangani isian dan menampilkan kesalahan. Intent untuk penyuntingan membawa ID. Pemulihan tampilan mempertahankan draf saat rotasi. |
| `Data.kt` | Entity Catatan, DAO, database SQLite berbasis file, Repository dengan validasi, serta penyedia preferensi. UPDATE hanya menyentuh empat kolom yang dapat disunting. |
| `Model.kt` | ViewModel mengamati perubahan Room serta urutan, memuat data untuk edit, dan mencegah ketukan simpan ganda ketika operasi berlangsung. |
| `app/src/main/res/layout/` | XML kelima layar dan baris daftar. |
| `app/schemas/` | Skema Room versi 1 yang dihasilkan saat build. |

DAO membaca menurut waktu pembuatan lalu ID. ViewModel membalik urutan itu untuk pilihan terbaru. SharedPreferences menyimpan pilihan urutan. Room menyimpan ID, judul, kategori, lokasi, deskripsi, dan waktu pembuatan.

## Rancangan dan pengujian

- [Sketsa lima layar dan tiga keputusan desain](docs/Sketsa_KampusCare.pdf)
- [Hasil aktual U01–U15 dan nama screenshot](docs/pengujian/hasil-aktual.md)
- [Bukti visual dan catatan lifecycle](docs/pengujian/)
- [Uji batas validasi Repository](app/src/test/java/id/antasari/uts/kampuscare/zaini/RepositoryTest.kt)

Hasil sesi 29 November 2026: seluruh 15 skenario perangkat dan 5 unit test lulus. U13 diuji ulang pada APK akhir setelah memperbaiki posisi isian di atas keyboard. Perbandingan sebelum dan sesudah tersedia di catatan hasil aktual.

Untuk mengulang uji pada emulator khusus, pasang APK debug di emulator dengan database KampusCare kosong. Dari folder proyek, jalankan `python tools/uji_emulator.py SERIAL` menggunakan serial dari `adb devices`. Skrip mengoperasikan formulir, mencocokkan database melalui run-as pada APK debug, mengubah orientasi, ukuran layar, skala font, dan mode pesawat. Gunakan emulator terpisah dari perangkat harian. Bukti dari ulangan menggantikan berkas bernama sama; arsipkan dahulu bila ingin membandingkan dua sesi. U10 menghentikan proses lalu membuka ulang aplikasi dengan data tetap di tempat.

Untuk menyiapkan lima contoh pada pemasangan debug baru tanpa mengulang seluruh matriks, jalankan `python tools/uji_emulator.py SERIAL --demo` saat emulator menyala. Lima judul ditambahkan melalui formulir. Skrip berhenti jika sudah ada catatan lain.

Untuk demonstrasi ID yang hilang, buka aplikasi dari keadaan berhenti dengan `adb shell am start -n id.antasari.uts.kampuscare.zaini/.MainActivity --el catatan_id -99`. Tombol kembali membawa pengguna ke Beranda. Alur normal meneruskan ID yang diambil dari baris yang dipilih.

## Batas lingkup

Pengujian perangkat menggunakan emulator Pixel 7. Pemasangan pada perangkat lain dimulai dengan database kosong. Catatan disimpan per instalasi; penghapusan data aplikasi menghapus catatan lokal.

