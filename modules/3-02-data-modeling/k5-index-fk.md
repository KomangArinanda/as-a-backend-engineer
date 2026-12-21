# K5. Index di sisi foreign key [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `PRIMARY KEY` dan `UNIQUE` otomatis membuat index. `FOREIGN KEY`
  **tidak**. Kolom `orders.customer_id` yang menunjuk ke `customers.id` tidak
  ter-index kecuali kamu membuatnya. Padahal ada dua pekerjaan yang butuh
  index itu: `JOIN` dan filter dari sisi anak ("semua order pelanggan 500"),
  dan pemeriksaan FK saat induk diubah atau dihapus (database harus
  mencari anak yang masih menunjuk).
- **Mekanisme:** Tanpa index, mencari baris anak berarti membaca seluruh
  tabel anak (sequential scan). Dengan `CREATE INDEX` di kolom FK, pencarian
  melompat langsung. Dua cara melihatnya: waktu query naik-turun, dan nama
  node di `EXPLAIN` berganti dari `Seq Scan` menjadi sesuatu yang menyebut
  nama index. Modul ini hanya memakai `EXPLAIN` sebagai penanda. Cara
  membacanya penuh ada di 3-03, dan pemilihan index (composite, urutan kolom,
  biaya tulis) di 3-04 dan 3-05. Satu detail: index composite
  `UNIQUE (order_id, product_id)` di `order_items` sudah melayani pencarian
  `order_id` (kolom paling kiri), jadi `order_id` tidak butuh index tambahan,
  tetapi `product_id` butuh.
- **Analogi:** Daftar isi buku. Tanpa daftar isi, mencari bab berarti
  membalik semua halaman. Analogi ini berhenti di satu titik: tiap index harus
  diperbarui saat tulis, jadi daftar isi untuk tiap kolom bukan gratis.
- **Salah kaprah umum:** (1) "FK membuat index otomatis, seperti PK."
  Tidak. (2) "Tabel kecil juga butuh." Pada seribu baris bedanya tidak
  terasa, itu sebabnya lupa sering baru ketahuan di produksi. (3)
  "Index di tiap kolom itu aman." Setiap index menambah biaya tulis dan
  ruang.
- **Pendalaman:** [S] Index parsial dan composite: 3-04, 3-05. [B] Mencari
  FK tanpa index lewat katalog (`pg_constraint` dan `pg_index`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Menghapus satu pelanggan tanpa order terasa lambat di tabel
  `orders` berukuran jutaan, padahal tidak ada order yang ikut terhapus.
  Kenapa, dan apa perbaikannya?
- **Pertanyaan varian:** `order_items` punya `UNIQUE (order_id, product_id)`.
  Apakah kamu perlu `CREATE INDEX ON order_items(order_id)`? Dan untuk
  `product_id`?
- **Kriteria tuntas:** Sebelum menghapus induk, database memeriksa apakah ada
  anak yang menunjuk. Tanpa index di kolom FK anak, pemeriksaan itu
  membaca seluruh tabel. Perbaikan: index di kolom FK anak. Varian: `order_id`
  tidak perlu karena ia kolom paling kiri index `UNIQUE`. `product_id`
  perlu, karena ia kolom kedua dan tidak melayani pencarian sendirian.
- **Jawaban keliru yang lazim:** "Database sudah punya index karena ada FK."
  "Tambahkan `ANALYZE`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Satu juta order untuk 2.000 pelanggan,
  tanpa index di `cust_id`. Berapa kali lebih cepat kamu harapkan setelah
  index? Apa yang terjadi pada `DELETE` pelanggan tanpa order?
- **Perintah:** (membangun tabel besar butuh beberapa detik)
  ```
  pm <<'SQL'
  CREATE TABLE lat_cust (id BIGSERIAL PRIMARY KEY, nama VARCHAR(64) NOT NULL);
  CREATE TABLE lat_ord (id BIGSERIAL PRIMARY KEY, cust_id BIGINT NOT NULL REFERENCES lat_cust(id), total NUMERIC(15,2) NOT NULL);
  INSERT INTO lat_cust(nama) SELECT 'Pelanggan ' || g FROM generate_series(1, 2000) g;
  INSERT INTO lat_ord(cust_id, total) SELECT g % 2000 + 1, g FROM generate_series(1, 1000000) g;
  INSERT INTO lat_cust(nama) VALUES ('Tanpa Order');
  ANALYZE lat_cust;
  ANALYZE lat_ord;
  SQL
  pm -c '\d lat_ord'
  pm <<'SQL'
  \timing on
  SELECT count(*) FROM lat_ord WHERE cust_id = 500;
  BEGIN; DELETE FROM lat_cust WHERE id = 2001; ROLLBACK;
  EXPLAIN SELECT count(*) FROM lat_ord WHERE cust_id = 500;
  SQL
  pm -c "CREATE INDEX idx_lat_ord_cust_id ON lat_ord(cust_id)" -c "ANALYZE lat_ord"
  pm <<'SQL'
  \timing on
  SELECT count(*) FROM lat_ord WHERE cust_id = 500;
  BEGIN; DELETE FROM lat_cust WHERE id = 2001; ROLLBACK;
  EXPLAIN SELECT count(*) FROM lat_ord WHERE cust_id = 500;
  SQL
  pm -c "DROP TABLE lat_ord, lat_cust"
  ```
- **Hasil diharapkan:** `\d lat_ord` hanya menampilkan `lat_ord_pkey`: tidak ada
  index di `cust_id`, walau FK-nya ada. Sebelum index: `count` `500`, query
  kurang lebih sepuluh milidetik, `DELETE` pelanggan tanpa order kurang lebih
  dua puluhan milidetik, dan `EXPLAIN` menyebut `Seq Scan on lat_ord` (bisa
  berawalan `Parallel`). Sesudah index: query kurang lebih satu sampai dua
  milidetik, `DELETE` di bawah satu milidetik, dan `EXPLAIN` menyebut
  `Index Cond: (cust_id = 500)` dan `idx_lat_ord_cust_id` (`Bitmap Index Scan`
  atau `Index Scan`). Angka milidetik di mesinmu bisa berbeda. Yang
  tetap: query lebih cepat beberapa kali, `DELETE` puluhan kali, dan nama
  index muncul di `EXPLAIN`.
- **Gerbang 2:** Kalau mentee tidak melihat perbedaan waktu: minta ia
  menjalankan query dua kali (cache hangat) dan membandingkan `EXPLAIN`
  sebelum dan sesudah, bukan hanya waktunya.
