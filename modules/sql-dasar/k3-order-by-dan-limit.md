# K3. ORDER BY dan LIMIT [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `ORDER BY` mengurutkan baris hasil, dan `LIMIT` membatasi jumlahnya. Tanpa `ORDER BY`, urutan tidak dijamin.
- **Mekanisme:** `ASC` (bawaan) berarti kecil ke besar, `DESC` sebaliknya. Kolom kedua pada `ORDER BY` memutuskan urutan bila kolom pertama bernilai sama. `LIMIT` memotong sesudah diurutkan.
- **Analogi:** Mengurutkan kertas ujian menurut nilai, lalu mengambil tiga teratas. Tanpa diurutkan, tiga lembar teratas hanyalah yang kebetulan di atas. Analogi berhenti di sini: tumpukan database dapat bergeser setelah data diubah.
- **Contoh konkret:** `SELECT nama, harga FROM produk ORDER BY harga, nama LIMIT 3;`
- **Salah kaprah umum:** (1) "`LIMIT 3` memberi tiga yang terbaik." Hanya bila diurutkan. (2) "Urutan sekarang akan tetap begitu."
- **Pendalaman:** [B] `OFFSET` melewati sejumlah baris, dipakai untuk halaman berikutnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Halaman "stok terbanyak" menjalankan `SELECT nama, stok FROM produk ORDER BY stok LIMIT 3;`. Apa yang sebenarnya muncul?
- **Pertanyaan varian:** Untuk menampilkan tiga pesanan paling lama, seseorang menulis `ORDER BY tanggal DESC LIMIT 3`. Apa yang muncul?
- **Kriteria tuntas:** Urutan bawaan naik, jadi yang muncul stok paling sedikit; perlu `DESC`. Varian: `DESC` memberi yang terbaru; untuk yang terlama pakai `ASC`.
- **Jawaban keliru yang lazim:** "`LIMIT` otomatis mengambil yang terbesar."

## Hands-on
Di dalam `psql` (lihat Persiapan di `index.md`).
- **Prediksi (pertanyaan ke mentee):** Dengan `ORDER BY kategori, harga DESC`, produk apa yang berada di baris pertama?
- **Perintah:**
  ```sql
  SELECT nama, harga FROM produk LIMIT 3;
  BEGIN;
  UPDATE produk SET stok = stok - 1 WHERE id = 1;
  SELECT nama, harga FROM produk LIMIT 3;
  ROLLBACK;
  SELECT nama, harga FROM produk ORDER BY harga, nama LIMIT 3;
  SELECT kategori, nama, harga FROM produk ORDER BY kategori, harga DESC;
  ```
- **Hasil diharapkan:** Mula-mula Pulpen, Buku Catatan, Buku Gambar; sesudah `UPDATE`, kurang lebih Buku Catatan, Buku Gambar, Kaos Kampus; lalu Stiker Kampus, Air Mineral, Pulpen; pada perintah terakhir baris pertama Stiker Kampus (Aksesori). `BEGIN` dan `ROLLBACK` dijelaskan di K4: di sini keduanya membatalkan perubahan.
- **Gerbang 2:** Mentee menyatakan urutan hanya dijamin oleh `ORDER BY`.
