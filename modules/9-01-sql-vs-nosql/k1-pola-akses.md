# K1. Pola akses menentukan pilihan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a, ikuti urutannya)
- **Masalahnya:** Di perpustakaan kampus, buku disusun menurut subjek. Mencari
  buku biologi cepat. Mencari "semua buku yang harus kembali hari ini" berarti
  membuka catatan satu per satu. Susunan yang memudahkan satu pertanyaan bisa
  menyulitkan pertanyaan lain.
- **Inti:** Sebelum memilih tempat menyimpan data, tulis dulu cara data itu
  akan dicari dan diubah. Daftar itu bernama **pola akses** (access pattern).
- **Istilah dasar (jelaskan sebelum dipakai):** **database**: program yang
  menyimpan data dan menjawab pertanyaan tentangnya. **Tabel**: data berbentuk
  baris dan kolom. **Query**: pertanyaan kepada database, ditulis dalam bahasa
  **SQL**. **Index**: daftar tambahan yang sudah terurut, seperti indeks di
  belakang buku, agar baris cepat ditemukan.
- **Analogi:** Indeks buku pelajaran. Analogi berhenti di sini: database boleh
  punya banyak index, tetapi tiap index harus ikut diperbarui saat data berubah.
- **Mekanisme:** (1) Tulis satu kalimat pengguna, misalnya "mahasiswa melihat
  nilainya". (2) Catat apa yang diketahui saat mencari (kunci) dan apa yang
  dikembalikan. (3) Catat seberapa sering dan seberapa cepat harus selesai.
  (4) Catat apa yang tidak boleh salah atau berbeda (konsistensi). (5) Catat
  pertumbuhan data dan pertanyaan yang belum diketahui. (6) Baru pilih.
- **Contoh nyata:** "10 pesanan terakhir pelanggan 430": kuncinya pelanggan,
  sering dipakai. "Pesanan yang totalnya 106000": jarang dipakai.
- **Salah kaprah:** "NoSQL (database yang tidak memakai model tabel relasional)
  selalu lebih cepat." Kecepatan bergantung pada cocok tidaknya susunan data
  dengan pertanyaannya. "Aplikasi mengirim JSON (teks berisi pasangan nama dan
  nilai), jadi butuh database dokumen." Bentuk kiriman bukan cara mencari.
- **Pendalaman:** [S] Ukur pola akses dari catatan query aplikasi. [B] Rasio
  baca dan tulis memengaruhi struktur penyimpanan (B-tree vs LSM-tree).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah apotek menyimpan data per resep. Kebutuhannya: kasir
  mencatat penjualan, apoteker membuka resep pasien, pemilik meminta daftar obat
  yang kedaluwarsa bulan depan. Untuk tiap kebutuhan, apa yang diketahui saat
  mencari, dan kebutuhan mana yang tidak terbantu susunan per resep?
- **Pertanyaan varian:** Tempat parkir menyimpan satu catatan per kendaraan
  berisi seluruh riwayat keluar masuk. Petugas ingin tahu kendaraan mana yang
  sedang ada di dalam. Apa yang harus dilakukan database untuk menjawabnya?
- **Kriteria tuntas:** Menyebut kunci tiap kebutuhan. Daftar kedaluwarsa dicari
  menurut tanggal obat, bukan resep, sehingga semua catatan harus dibuka. Varian:
  semua catatan kendaraan dibuka, kecuali ada index atau daftar khusus untuk
  status "sedang parkir".
- **Jawaban keliru yang lazim:** "Datanya tersimpan, jadi pasti bisa dicari cepat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Ada index `(pelanggan_id, dibuat_pada)`.
  Rencana query apa yang dipilih untuk "10 pesanan terakhir pelanggan 430", dan
  untuk "pesanan dengan total 106000"?
- **Sebelum menjalankan, jelaskan:** `pm -c "..."` mengirim satu query ke
  database. `EXPLAIN` meminta database menceritakan rencananya tanpa menjalankan
  query. `Seq Scan` berarti membaca semua baris; `Index Scan` berarti memakai
  index. `count(*)` menghitung baris.
- **Perintah:** (di `~/labs/track9/9-01`, `pm` sudah didefinisikan)
  ```
  pm -c "EXPLAIN (COSTS OFF) SELECT kode, total FROM pesanan WHERE pelanggan_id = 430 ORDER BY dibuat_pada DESC LIMIT 10"
  pm -c "EXPLAIN (COSTS OFF) SELECT kode FROM pesanan WHERE total = 106000"
  pm -c "SELECT count(*) FROM pesanan WHERE pelanggan_id = 430"
  pm -c "SELECT count(*) FROM pesanan WHERE total = 106000"
  ```
- **Hasil diharapkan:** Query pertama memakai `pesanan_pelanggan_waktu`
  (`Bitmap Index Scan`, lalu `Sort`). Query kedua `Seq Scan on pesanan`.
  Jumlahnya `10` dan `33`. Bentuk rencana bisa sedikit berbeda di mesin Anda,
  yang tetap: hanya query pertama yang terbantu index.
- **Gerbang 2:** Index dibuat untuk pola akses tertentu. Query kedua memeriksa
  20.000 baris untuk menemukan 33. Itu wajar bila jarang dijalankan.
