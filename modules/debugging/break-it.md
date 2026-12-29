# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu, dan pastikan tugas mandiri lolos
review. Jangan beri tahu mentee isi `aset/rusak.sh` atau bagian akar masalah sebelum ia mendiagnosis.

## Skenario 1: "Struk perpustakaan berhenti di tengah"
- **Prasyarat:** tugas mandiri selesai.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/debugging
  sh <path-repo>/modules/debugging/aset/rusak.sh 1
  cd breakit/1
  java Perpus
  ```
  Ceritakan: "Tiga buku dipinjam hari ini. Struknya hanya keluar sebagian."
- **Gejala:** tiga baris `Buku keluar`, satu struk (`Budi meminjam Algoritma`), lalu
  `NullPointerException: Cannot read field "nama" because "p.anggota" is null` di `Perpus.cetakStruk`.
- **Petunjuk 1 (penuntun):** Apa yang `null`, dan data pinjaman ke berapa? Kapan nilai itu diisi?
- **Petunjuk 2 (arah):** Telusuri mundur: di mana `Pinjaman` dibuat, dan apa hasil `cari` untuk data itu?
- **Akar masalah:** NIM di data pinjaman kedua tertulis `23O3` (huruf O), bukan `2303`. `cari` tidak
  menemukannya, mengembalikan `null`, dan `null` itu disimpan diam-diam. Error baru muncul saat dipakai.
- **Perbaikan benar:** perbaiki NIM, lalu `javac -g Perpus.java && java Perpus`: tiga struk keluar. Lebih
  baik lagi bila `muat` atau `cari` langsung melapor saat NIM tidak ditemukan.
  **Bukan perbaikan:** `if (p.anggota == null) continue;` di `cetakStruk` (buku hilang dari struk).
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/debugging
  sh <path-repo>/modules/debugging/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Di mana seharusnya data yang tidak ditemukan ketahuan?"

## Skenario 2: "Rekap poin tidak masuk akal"
- **Prasyarat:** skenario 1 dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/debugging
  sh <path-repo>/modules/debugging/aset/rusak.sh 2
  cd breakit/2
  java Poin
  ```
  Ceritakan: "Poin keaktifan menurut lembar panitia: Ayu 10, 20, 15; Budi 5, 10, 10; Citra 20, 20, 20.
  Periksa rekap program."
- **Gejala:** `Ayu: 45`, `Budi: 70`, `Citra: 130`, tanpa error. Harapan: 45, 25, 60.
- **Petunjuk 1 (penuntun):** Hitung dengan tangan. Baris mana yang benar, dan berapa selisih yang lain?
- **Petunjuk 2 (arah):** Di `jdb`, `stop at Poin:18`, lalu `print jumlah` tiap kali berhenti (`cont`).
  Berapa `jumlah` saat mulai menghitung orang kedua?
- **Akar masalah:** `int jumlah = 0;` berada di luar loop orang, sehingga poin orang sebelumnya terbawa.
- **Perbaikan benar:** pindahkan `int jumlah = 0;` ke dalam loop `i`, compile ulang: 45, 25, 60.
  **Bukan perbaikan:** mengurangi total sebelumnya saat mencetak.
- **Pemulihan lab:** sama seperti skenario 1.
- **Pertanyaan pencegahan:** "Uji apa yang akan menangkap ini? Mengapa menguji satu orang saja tidak cukup?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
