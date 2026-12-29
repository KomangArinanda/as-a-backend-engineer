# Break-it

Hanya di lab (`~/labs/spring/api-design`). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan
`TAHAP 4 LULUS`, `A` terisi, `. $A/bantu.sh` sudah dijalankan, dan aplikasi menyala. Jangan beri tahu mentee
isi `aset/rusak.sh`, `aset/ekspor.py`, atau berkas ini sebelum dia mendiagnosis.

## Skenario 1: data dobel dan terlewat antar halaman
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  bash $A/rusak.sh 1
  ```
  Beri tahu mentee: "Bendahara mengunduh semua pengumuman halaman demi halaman saat admin sedang bekerja.
  Hasilnya ada yang dobel dan ada yang hilang. Tidak ada error. Jelaskan mengapa."
- **Gejala:** keluaran diakhiri baris `dobel: [..]` dan `terlewat: [..]` yang masing-masing tidak kosong
  (nomornya bergantung isi data).
- **Petunjuk 1 (penuntun):** Tulis isi tiap halaman di kertas. Baris mana yang pindah, dan sesudah kejadian apa?
- **Petunjuk 2 (arah):** Apa arti `page=2` bagi database: baris tertentu atau posisi tertentu?
- **Akar masalah:** offset menghitung posisi pada saat query berjalan. Baris baru di depan menggeser baris
  lama ke belakang (dobel); baris yang dihapus di depan menggeser baris ke depan (terlewat).
- **Perbaikan benar:** pengunduhan penuh memakai cursor, dengan urutan unik (waktu lalu `id`). Offset tetap
  dipakai untuk layar yang perlu lompat halaman, dengan keterbatasannya ditulis di dokumentasi.
  Bukti (sesudah mentee menjelaskan): `python3 $A/ekspor.py cursor` menutup dengan `dobel: []` dan
  `terlewat: []`.
  **Bukan perbaikan:** `size` sangat besar, membuang duplikat di client (baris terlewat tetap hilang), atau
  melarang admin bekerja.
- **Pemulihan lab:** tidak ada kode yang berubah. Pengumuman "Susulan" boleh tetap, atau hapus dengan
  `api /api/pengumuman/<id> -X DELETE`.
- **Pertanyaan pencegahan:** "Endpoint mana di aplikasi yang Anda kenal yang dibaca habis oleh program lain?"

## Skenario 2: client lama rusak sesudah field diganti nama
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  bash $A/klien-lama.sh
  bash $A/rusak.sh 2
  nyala
  bash $A/klien-lama.sh
  ```
  Beri tahu mentee: "Sesudah rilis hari ini, pengguna aplikasi ponsel versi lama melihat daftar tanpa judul.
  Server tidak melaporkan error apa pun."
- **Gejala:** baris `32 | (tanpa judul)` (nomor bisa berbeda); status HTTP tetap `200`.
- **Petunjuk 1 (penuntun):** Bandingkan `api /api/pengumuman/1` dengan field yang dibaca klien.
- **Petunjuk 2 (arah):** Siapa yang bisa Anda perbarui hari ini: server atau aplikasi di ponsel orang lain?
- **Akar masalah:** field `judul` di response diganti menjadi `title`. Server tetap dapat di-compile,
  tetapi kontrak dengan client yang sudah terpasang rusak.
- **Perbaikan benar:** kembalikan `judul`. Bila `title` memang diperlukan, kirim **keduanya** selama masa
  transisi dengan tenggat, atau buat versi baru. Bukti: klien lama menampilkan judul lagi.
  **Bukan perbaikan:** meminta semua pengguna memperbarui aplikasi.
- **Pemulihan lab:**
  ```
  bash $A/rusak.sh pulih
  nyala
  bash $A/uji.sh 4
  ```
- **Pertanyaan pencegahan:** "Bagaimana perubahan ini bisa terlihat saat review, sebelum rilis?" (arah:
  bandingkan `openapi.json` lama dan baru).

## Catatan mentor
TODO(mentor): cerita nyata perubahan kontrak yang merusak client.
