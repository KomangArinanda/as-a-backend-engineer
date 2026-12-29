# K6. GROUP BY [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `GROUP BY` mengelompokkan baris yang nilainya sama, lalu fungsi agregat (`count`, `sum`, `avg`, `min`, `max`) menghasilkan satu angka untuk tiap kelompok.
- **Mekanisme:** Urutannya: `FROM`/`JOIN`, `WHERE`, `GROUP BY`, agregat, `HAVING`, `ORDER BY`. Kolom di `SELECT` harus ada di `GROUP BY` atau berada di dalam agregat. `count(*)` menghitung baris, `count(kolom)` hanya yang kolomnya tidak kosong. `WHERE` menyaring baris, `HAVING` menyaring kelompok.
- **Analogi:** Memilah koin menurut nilai, lalu menghitung tiap tumpukan. Analogi berhenti di sini: sesudah dipilah, koin satu per satu tidak tampil lagi.
- **Contoh konkret:** `SELECT kategori, count(*), sum(stok) FROM produk GROUP BY kategori;`
- **Salah kaprah umum:** (1) "`count(*)` sesudah `LEFT JOIN` memberi 0 untuk yang tidak punya pasangan." Ia memberi 1. (2) "Kelompokkan menurut nama saja." Nama bisa sama; sertakan `id`.
- **Pendalaman:** [B] `avg` menghasilkan bilangan berkoma; `round` membulatkannya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda ingin satu baris per kategori berisi total stok, tetapi menulis `GROUP BY kategori, stok`. Seperti apa hasilnya dan mengapa?
- **Pertanyaan varian:** Total pesanan per tanggal ditulis dengan `GROUP BY tanggal, id` pada tabel `pesanan`. Mengapa setiap angka menjadi 1?
- **Kriteria tuntas:** Kelompok dibentuk dari gabungan semua kolom di `GROUP BY`, sehingga menjadi terlalu kecil; cukup kelompokkan menurut satuan yang ditanyakan.
- **Jawaban keliru yang lazim:** "Kolom tambahan di `GROUP BY` hanya menambah kolom tampilan."

## Hands-on
Di dalam `psql` (lihat Persiapan di `index.md`).
- **Prediksi (pertanyaan ke mentee):** Bila `pesanan` dikelompokkan menurut `status`, berapa kelompok yang muncul dan berapa isinya?
- **Perintah:**
  ```sql
  SELECT count(*), sum(stok), min(harga), max(harga) FROM produk;
  SELECT kategori, count(*) AS jumlah_produk, sum(stok) AS total_stok
  FROM produk GROUP BY kategori ORDER BY kategori;
  SELECT kategori, nama, count(*) FROM produk GROUP BY kategori;
  SELECT kategori, count(*) FROM produk GROUP BY kategori HAVING count(*) > 1;
  SELECT status, count(*) FROM pesanan GROUP BY status;
  ```
- **Hasil diharapkan:** `8 | 493 | 3000 | 210000`; 4 kategori (stok Aksesori 0, Alat Tulis 205, Minuman 248, Pakaian 40); perintah ketiga galat `must appear in the GROUP BY clause`; lalu 3 kategori; terakhir lunas 5, menunggu 1, batal 1 (urutan tanpa `ORDER BY` bisa berbeda).
- **Gerbang 2:** Mentee menjelaskan arti satu baris hasil.
