# Hasil aktual KampusCare

Pixel 7, Android 17 (API 37). APK debug. Langkah melalui antarmuka emulator. Isi database diperiksa pada salinan SQLite debug.

| ID | Status | Observasi | Bukti |
|---|---|---|---|
| U01 | Lulus | Beranda menunjukkan nol; daftar menawarkan Tambah Catatan. | U01_beranda.png, U01_kosong.png |
| U02 | Lulus | Judul dua karakter ditolak, teks Ab tetap ada dan database masih kosong. | U02_validasi.png |
| U03 | Lulus | Catatan pertama memperoleh ID 2; semua field cocok. | U03_simpan.png |
| U04 | Lulus | Lima catatan dari formulir, lima kategori berbeda; jumlah dan isi SQLite cocok. | U04_lima.png |
| U05 | Lulus | Rincian kursi diskusi sesuai judul, lokasi, kategori dan deskripsi record ID 4. | U05_rincian.png |
| U06 | Lulus | Judul berubah; ID 4 dan waktuDibuat 1795945681185 tetap. Jumlah tetap lima. | U06_ubah.png |
| U07 | Lulus | Batal menutup dialog dan kelima record tetap sama. | U07_dialog.png |
| U08 | Lulus | Konfirmasi menghapus catatan tirai; empat record lain tetap ada. | U08_hapus.png |
| U09 | Lulus | Pilihan terlama menampilkan empat catatan menurut waktu pembuatan menaik. | U09_pengaturan.png, U09_urutan.png |
| U10 | Lulus | Setelah force-stop tanpa memasang ulang, empat record termasuk hasil edit, penghapusan dan urutan terlama tetap sesuai. | U10_mulai_ulang.png |
| U11 | Lulus | Draf penyuntingan tetap berisi akhiran diperiksa setelah rotasi ke landscape lalu portrait. | U11_rotasi.png |
| U12 | Lulus | Back dari formulir menuju rincian, lalu daftar dan Beranda. | U12_kembali.png |
| U13 | Lulus | Uji ulang pada 640 × 360 dp, font 1,4×. Judul Uji tampak di atas keyboard. Gulir mencapai tombol Simpan dengan keyboard tetap terbuka. | U13_keyboard.png, U13_gulir.png |
| U14 | Lulus | Dua ketukan Simpan pada mode pesawat menambah satu record. Lima catatan tersisa untuk demonstrasi. | U14_offline.png |
| U15 | Lulus | ID -99 memunculkan pesan aman, kembali ke Beranda dan database tetap sama. | U15_id.png |

## Perbaikan antarmuka dan uji ulang

Pada formulir awal, batas judul dan lokasi baru diketahui setelah Simpan ditolak. Label pada versi berikutnya menjelaskan rentang karakter bahkan setelah isian diketik. Bandingkan UX_form_sebelum.png dengan form_tambah.png dan U02_validasi.png.

Pada percobaan pertama U13, keyboard menutupi kolom judul meskipun masukan diterima (UX_keyboard_sebelum.png). Area aman kini diterapkan pada wadah formulir dan area gulir mengarahkan isian yang aktif ke ruang yang terlihat. Pada APK akhir, U13_keyboard.png memperlihatkan tulisan Uji di atas keyboard dan U13_gulir.png memperlihatkan tombol Simpan ketika keyboard masih terbuka. U13 diulang setelah perbaikan; alur fungsional lain pada tabel berasal dari rangkaian sebelumnya. Lima catatan tetap tersedia setelah pembaruan APK.
