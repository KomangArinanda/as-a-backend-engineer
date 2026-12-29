# K1. Struktur data Redis [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Redis adalah server penyimpanan key-value yang menaruh data di
  memori. Value bukan hanya teks: ia bisa berupa struktur data (string, hash,
  list, set, sorted set), dan server menyediakan operasi untuk tiap struktur.
  Struktur dipilih dari operasi yang dibutuhkan.
- **Mekanisme:** Semua akses dimulai dari key. Redis tidak mencari "value yang
  harganya di atas sepuluh ribu" tanpa struktur yang Anda siapkan. Satu
  perintah dijalankan sampai selesai sebelum perintah berikutnya, sehingga
  `INCR` dari banyak client tidak saling menimpa. Akibatnya, perintah yang
  lama (misalnya `KEYS *` pada jutaan key) menahan semua client lain.
  String: cache JSON, counter. Hash: field sebuah objek yang diubah satu per
  satu. List: antrean atau N item terbaru. Set: keanggotaan unik. Sorted set:
  anggota berurut menurut skor.
- **Analogi:** Deretan laci berlabel. Tiap laci punya bentuk isi sendiri:
  satu catatan, map berkolom, antrean kartu, atau papan peringkat. Analogi
  berhenti di sini: Redis menolak operasi yang tidak sesuai bentuk isinya.
- **Contoh konkret:** "Lima produk terlaris hari ini" adalah sorted set
  (`ZINCRBY` saat terjual, `ZRANGE ... REV` saat dibaca), bukan JSON yang
  dibaca, diubah, lalu ditulis ulang.
- **Salah kaprah umum:** (1) "Redis hanya cache string." Ada struktur lain.
  (2) "Simpan semua sebagai satu JSON." Dua penulis bisa saling menimpa.
  (3) "`KEYS` untuk mencari data tidak masalah." Gunakan `SCAN`, dan lebih baik
  rancang key yang bisa dihitung dari request.
- **Pendalaman:** [B] Stream dan probabilistic data structures.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi antrean klinik perlu: (a) nomor antrean berikutnya,
  (b) daftar pasien darurat yang dilayani menurut tingkat keparahan, (c) daftar
  dokter yang sedang bertugas tanpa duplikat. Struktur apa untuk masing-masing,
  dan operasi apa yang membuatnya cocok?
- **Pertanyaan varian:** Sebuah forum ingin menampilkan "pengguna yang aktif
  dalam lima menit terakhir". Struktur apa, apa isi skor atau value-nya, dan
  bagaimana pengguna yang sudah lama diam dikeluarkan?
- **Kriteria tuntas:** (a) string dengan `INCR` (atomik), (b) sorted set dengan
  skor keparahan, (c) set. Varian: sorted set dengan skor waktu aktivitas
  terakhir (`ZADD` memperbarui skor tanpa membuat duplikat), lalu buang yang
  lebih tua dengan `ZREMRANGEBYSCORE`.
- **Jawaban keliru yang lazim:** "Pakai list untuk semuanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sebuah key berisi hash. Apa yang terjadi
  bila Anda menjalankan `GET` padanya?
- **Perintah:** (di `~/labs/track9/9-02`, `rc` sudah didefinisikan)
  ```
  rc FLUSHDB
  rc INCR latihan:dilihat
  rc INCRBY latihan:dilihat 5
  rc HSET latihan:produk:7 nama "Produk 7" harga 10700
  rc HINCRBY latihan:produk:7 harga 300
  rc LPUSH latihan:terakhir 3 8 7
  rc LTRIM latihan:terakhir 0 1
  rc LRANGE latihan:terakhir 0 -1
  rc SADD latihan:pembeli:7 ani budi ani
  rc ZINCRBY latihan:terlaris 5 produk:7
  rc ZINCRBY latihan:terlaris 9 produk:3
  rc ZINCRBY latihan:terlaris 6 produk:7
  rc ZRANGE latihan:terlaris 0 -1 REV WITHSCORES
  rc TYPE latihan:produk:7
  rc GET latihan:produk:7
  rc --scan --pattern 'latihan:*'
  ```
- **Hasil diharapkan:** `INCR` `1`, `INCRBY` `6`, `HINCRBY` `11000`, `LRANGE`
  `7` lalu `8`, `SADD` `2` (duplikat diabaikan), peringkat `produk:7 11` lalu
  `produk:3 9`, `TYPE` `hash`, dan `GET` gagal dengan `WRONGTYPE`. `--scan`
  menampilkan lima key; urutannya bisa berbeda.
- **Gerbang 2:** Struktur menentukan operasi yang sah. Kerjakan perhitungan di
  server Redis, bukan dengan baca, ubah, tulis di aplikasi.
