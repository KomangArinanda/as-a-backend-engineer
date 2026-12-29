# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/0-01`.

## Hasil akhir
Folder `tugas` yang rapi: catatan dan tugas berada di folder mata kuliahnya, jadwal punya cadangan,
berkas sementara terhapus, dan sebuah `LAPORAN.txt` mencatat apa yang dilakukan.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring (mentor memberikannya). Jika path itu mengandung
spasi, apit seluruh path dengan tanda kutip.

```
mkdir -p ~/labs/dasar/0-01
cd ~/labs/dasar/0-01
sh <path-repo>/modules/0-01-terminal-dan-filesystem/aset/siapkan.sh
```

`sh` menjalankan berkas yang berisi daftar perintah. Skrip ini hanya membuat folder `tugas` di dalam
folder Anda sekarang, dan menolak berjalan bila `tugas` sudah ada.

## Aturan yang harus berlaku di akhir
Semua path di bawah dibaca dari folder `tugas`.
- `kuliah/kalkulus/catatan-kalkulus.txt` ada.
- `kuliah/algoritma/catatan-algoritma.txt` ada.
- `kuliah/algoritma/tugas-algoritma.txt` ada. Berkas ini "hilang": ia sudah ada di suatu tempat di dalam
  `unduhan`, dan Anda harus menemukannya lalu memindahkannya.
- `kuliah/jadwal.txt` dan `arsip/jadwal kuliah.txt` sama isinya.
- Tidak ada lagi `unduhan/sampah.tmp`.
- `LAPORAN.txt` berisi tiga baris buatan Anda: baris berawalan `lokasi:` (path relatif tempat berkas
  hilang ditemukan), `perintah:` (perintah yang Anda pakai untuk menemukannya), dan `hati-hati:` (satu
  hal yang Anda periksa sebelum menghapus).

## Langkah
1. Lihat seluruh isi `tugas` sebelum mengubah apa pun. Gambar pohonnya di kertas.
2. Buat folder yang belum ada.
3. Pindahkan kedua catatan.
4. Temukan dan pindahkan berkas tugas yang hilang. Baca isinya untuk memastikan.
5. Buat salinan jadwal ke `arsip`, lalu pindahkan yang asli menjadi `kuliah/jadwal.txt`.
6. Hapus berkas sementara dengan cara yang bertanya dulu.
7. Tulis `LAPORAN.txt` dengan `echo` (baris pertama `>`, baris berikutnya `>>`).

## Petunjuk khusus modul
- `No such file or directory`: "Anda sedang berada di folder mana? Apakah path itu dibaca dari sana?"
- Jadwal tidak bisa disalin: "Menurut shell, ada berapa argumen di baris yang Anda ketik?"
- Berkas hilang tidak ketemu: "Perintah apa yang menampilkan isi folder sampai ke dalam-dalamnya?"
- `LAPORAN.txt` hanya satu baris: "Apa beda `>` dan `>>`?"
