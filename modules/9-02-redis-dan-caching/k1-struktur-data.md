# K1. Struktur data Redis [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Di kantin, jumlah porsi terjual dicatat di kertas. Dua kasir
  membaca "10", masing-masing menambah satu, lalu menulis "11". Seharusnya 12.
- **Inti:** Titipkan catatan itu kepada satu petugas yang cepat. Kasir cukup
  berkata "tambah satu", dan petugas mengerjakannya bergiliran. Petugas itu
  adalah Redis.
- **Istilah (maksimal 3 per pesan):** *server* (program yang menunggu dan
  menjawab permintaan program lain), *client* (program yang meminta), *memori*
  (tempat simpan sementara yang cepat), *key* (nama data), *value* (isi data),
  *atomik* (dikerjakan utuh, tidak bisa disela).
- **Analogi:** Deretan laci berlabel. Label adalah key, isi laci adalah value.
  Analogi berhenti di sini: Redis menolak cara pakai yang tidak cocok dengan
  bentuk isi laci.
- **Mekanisme:**
  1. Client mengirim perintah dan key.
  2. Redis mencari key itu di memori.
  3. Redis menjalankan satu perintah sampai selesai, baru perintah berikutnya.
     Karena itu dua "tambah satu" tidak saling menimpa.
  4. Akibat lainnya, satu perintah yang lama (misalnya `KEYS *` pada jutaan
     key) membuat semua client menunggu. Gunakan `SCAN`, yang mencari sedikit
     demi sedikit.
- **Lima bentuk value:** string (satu teks atau angka), hash (beberapa isian
  bernama), list (daftar berurutan), set (kumpulan tanpa kembar), sorted set
  (kumpulan tanpa kembar yang diurutkan menurut angka, disebut skor).
- **Contoh:** `rc INCR latihan:dilihat` dibaca: `rc` mengirim perintah ke
  Redis, `INCR` menambah satu, `latihan:dilihat` nama key. Keluaran: `1`.
  `SADD` menjawab banyaknya anggota yang benar-benar baru.
- **Salah kaprah:** "Redis hanya menyimpan teks." "Semua data cukup jadi satu
  teks panjang."
- **Rangkuman:** akses lewat key; satu perintah satu giliran; pilih bentuk dari
  pertanyaan yang ingin dijawab.
- **Pendalaman:** [B] Stream dan probabilistic data structures.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Himpunan mahasiswa ingin tahu siapa yang paling rajin hadir.
  Di tiap acara, satu orang hanya boleh dihitung sekali walaupun mengisi daftar
  hadir dua kali. Bentuk apa saja yang Anda pakai, dan bagaimana urutan
  kerjanya?
- **Pertanyaan varian:** Daftar "terakhir dilihat" memakai list. Seseorang
  membuka barang yang sama tiga kali. Apa isi daftarnya, dan bentuk apa yang
  menghindari pengulangan tetapi tetap tahu mana yang terbaru?
- **Kriteria tuntas:** Set per acara; bila `SADD` menjawab `1`, naikkan skor
  orang itu di sorted set dengan `ZINCRBY`. Varian: barang muncul tiga kali;
  sorted set dengan skor berupa waktu dibuka.
- **Jawaban keliru yang lazim:** "Pakai list untuk semuanya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Perhatikan tiga baris `ZINCRBY` di bawah.
  Siapa di peringkat pertama, dan berapa skornya? `REV` berarti dari skor
  terbesar.
- **Perintah:** (di `~/labs/track9/9-02`, `rc` sudah didefinisikan). Jalankan
  per kelompok: kosongkan, counter, hash, list, set, sorted set, pemeriksaan.
  `FLUSHDB` menghapus semua key di database Redis latihan.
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
  `7` lalu `8`, `SADD` `2`, peringkat `produk:7 11` lalu `produk:3 9`, `TYPE`
  `hash`, dan `GET` gagal dengan `WRONGTYPE` (perintah tidak cocok dengan bentuk
  isi). `--scan` menampilkan lima key; urutannya bisa berbeda.
- **Gerbang 2:** Bentuk data menentukan perintah yang sah. Biarkan Redis yang
  menghitung; jangan ambil, ubah, lalu simpan lagi di aplikasi.
