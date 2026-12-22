# K4. Index untuk join: sisi mana yang butuh index [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Join mencocokkan baris dua tabel lewat satu kolom. Pertanyaan
  yang benar bukan "kolom join perlu index?" tetapi **"sisi mana yang dicari
  berulang kali, dan berapa kali?"**. Kalau sisi luar sedikit baris (satu
  merchant) dan sisi dalam besar (jutaan transaksi), index di kolom
  join sisi dalam (`transactions.merchant_id`) mengubah join dari membaca seluruh
  tabel menjadi beberapa lompatan. Kalau kedua sisi dibaca hampir seluruhnya,
  index tidak membantu, dan **Hash Join** sudah pilihan terbaik.
- **Mekanisme:** Strategi join sudah kamu kenal (K6 di 3-03). Di sini pertanyaannya
  index mana yang membuat **Nested Loop** murah. Nested Loop mengambil tiap
  baris luar lalu mencari pasangannya di sisi dalam: murah kalau pencarian itu
  **index lookup**, mahal kalau `Seq Scan` berulang. Di lab, `merchants` punya
  500 baris aktif (ditambah satu merchant ke-501 tanpa transaksi untuk uji FK)
  dan `transactions` 2 juta. (1) Laporan "transaksi merchant X dengan
  namanya": filter ada di `merchants` (satu baris), jadi sisi dalam
  `transactions` dicari lewat `merchant_id`. Tanpa index di `merchant_id`:
  `Hash Join` dengan `Seq Scan` seluruh `transactions` (kurang lebih 60 sampai
  130 ms). Dengan index: `Nested Loop` dengan `Bitmap Index Scan` (kurang lebih
  5 ms). (2) Laporan "total per wilayah" membaca **semua** transaksi: `Hash Join`
  dengan `Seq Scan`, index `merchant_id` tidak dipakai, tidak berubah. Index
  yang tidak dipakai tetap menagih tulis (K5). (3) "Transaksi user X dengan nama
  merchant": index yang menolong adalah di **filter** (`user_id`), bukan di
  kolom join. Tabel kecil (500 baris) di-hash atau dicari lewat primary key,
  murah. (4) **Foreign key (FK)**: PostgreSQL membuat index otomatis di sisi yang
  **direferensikan** (primary key `merchants.id`), **tidak** di sisi anak
  (`transactions.merchant_id`). Padahal tiap `DELETE` atau perubahan kunci di
  `merchants` memeriksa apakah ada anak, dan pemeriksaan itu mencari
  `transactions` lewat `merchant_id`. Tanpa index, pemeriksaan satu baris
  `merchants` membaca seluruh `transactions` (kurang lebih 70 sampai 90 ms di lab, ratusan
  kali lipat dibanding dengan index).
- **Analogi:** Dua daftar: daftar toko (500) dan buku besar transaksi (2 juta).
  "Transaksi toko Maju Jaya" lebih cepat kalau buku besar punya indeks per toko di
  bagian belakang. "Total per wilayah" malah lebih cepat dibaca satu kali dari
  awal. Analogi berhenti di sini: database memilih sendiri berdasarkan estimasi,
  bukan berdasarkan kamu punya indeks atau tidak.
- **Salah kaprah umum:** (1) "Setiap kolom FK harus diberi index." Tergantung
  pola query dan apakah baris induk pernah dihapus atau berubah. Ukur.
  (2) "Index di tabel kecil (500 baris) mempercepat join." Primary key sudah
  cukup, tabel itu muat di memori. (3) "`Hash Join` itu tanda masalah." Untuk
  gabungan besar tanpa filter selektif, itu pilihan terbaik.
- **Pendalaman:** [S] `Memoize` di bawah `Nested Loop` meng-cache hasil
  pencarian sisi dalam. [B] Join tiga tabel atau lebih dan urutan join.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua laporan memakai `JOIN merchants ON merchants.id =
  transactions.merchant_id`. Laporan A: transaksi satu merchant. Laporan B: total
  per wilayah semua merchant. Index `(merchant_id)` ditambahkan. Mana yang
  menjadi cepat, mana yang tidak berubah, dan apa buktinya di plan?
- **Pertanyaan varian:** Tim ingin menghapus merchant yang sudah tidak aktif
  (tanpa transaksi) dan `DELETE`-nya memakan puluhan milidetik per baris, padahal
  baris itu tidak punya anak. Apa penyebabnya?
- **Kriteria tuntas:** A menjadi cepat: filter selektif di sisi `merchants`
  membuat planner memakai `Nested Loop` dan `Bitmap Index Scan on idx_m`
  di `transactions`. B tidak berubah: membaca semua baris tetap `Hash Join` dengan
  `Seq Scan`, dan index tidak muncul di plan. Varian: foreign key tanpa
  index di kolom anak. Tiap `DELETE` induk memeriksa anak lewat `Seq Scan` di
  tabel besar. Bukti: baris `Trigger for constraint ...: time=...` di
  `EXPLAIN (ANALYZE)` pada `DELETE`. Perbaikan: index di kolom FK anak.
- **Jawaban keliru yang lazim:** "Index di tabel merchants." "Matikan
  `enable_hashjoin`." "Foreign key membuat index otomatis di dua sisi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan index `merchant_id`, laporan mana
  yang berubah plan-nya? Untuk laporan "transaksi user 12345 dengan nama
  merchant", apakah index `merchant_id` atau `user_id` yang menolong? Berapa
  lama pemeriksaan FK saat `DELETE` satu merchant tanpa anak, tanpa dan dengan
  index?
- **Perintah:** (di `~/labs/db`; `pl` dan `ex` dari `index.md`. `merchants` buatan
  kita, dibuang di akhir)
  ```
  pl -c "CREATE TABLE merchants (id BIGINT PRIMARY KEY, nama VARCHAR(50) NOT NULL, wilayah INT NOT NULL)" -c "INSERT INTO merchants SELECT g, 'Merchant ' || g, g % 5 FROM generate_series(1, 501) g" -c "ANALYZE merchants"
  A="SELECT t.id, t.amount, t.created_at FROM merchants m JOIN transactions t ON t.merchant_id = m.id WHERE m.nama = 'Merchant 77'"
  B="SELECT m.wilayah, count(*), sum(t.amount) FROM transactions t JOIN merchants m ON m.id = t.merchant_id GROUP BY m.wilayah"
  C="SELECT t.id, t.amount, m.nama FROM transactions t JOIN merchants m ON m.id = t.merchant_id WHERE t.user_id = 12345"
  for q in "$A" "$B" "$C"; do echo "== tanpa index"; ex "$q" > /dev/null; ex "$q"; done
  pl -c "CREATE INDEX idx_m ON transactions (merchant_id)" -c "ANALYZE transactions"
  for q in "$A" "$B"; do echo "== idx_m"; ex "$q" > /dev/null; ex "$q"; done
  pl -c "CREATE INDEX idx_u ON transactions (user_id)" -c "ANALYZE transactions"
  echo "== C dengan idx_u"; ex "$C" > /dev/null; ex "$C"
  pl -c "DROP INDEX idx_m, idx_u"
  ```
  Lalu pemeriksaan foreign key. `ROLLBACK` menjaga `merchants` tetap utuh:
  ```
  pl -c "ALTER TABLE transactions ADD CONSTRAINT fk_merchant FOREIGN KEY (merchant_id) REFERENCES merchants (id)"
  fk() { pl <<'SQL' | grep -E "Trigger|Execution Time"
  BEGIN;
  EXPLAIN (ANALYZE, COSTS OFF) DELETE FROM merchants WHERE id = 501;
  ROLLBACK;
  SQL
  }
  echo "== DELETE tanpa index di anak"; fk; fk
  pl -c "CREATE INDEX idx_m ON transactions (merchant_id)"
  echo "== DELETE dengan idx_m"; fk; fk
  pl -c "DROP INDEX idx_m" -c "ALTER TABLE transactions DROP CONSTRAINT fk_merchant" -c "DROP TABLE merchants"
  ```
- **Hasil diharapkan:** A tanpa index: `Hash Join`, `Hash Cond: (t.merchant_id = m.id)`,
  `Parallel Seq Scan on transactions`, kurang lebih 60 sampai 130 ms. B: `Hash
  Join` dengan dua `Seq Scan`, kurang lebih 170 sampai 250 ms. C tanpa
  `idx_u`: `Nested Loop` dengan `Parallel Seq Scan` pada `user_id` (kurang lebih
  45 ms), `Memoize` dan `Index Scan using merchants_pkey` di sisi dalam. Dengan
  `idx_m`: A menjadi `Nested Loop` dengan `Bitmap Index Scan on idx_m` dan
  `rows=4027`, kurang lebih 5 ms. B tetap `Hash Join` dengan `Seq Scan`,
  waktu hampir sama. C dengan `idx_u`: `Hash Join` dengan `Bitmap Index Scan
  on idx_u`, `rows=49`, kurang dari 1 ms (`merchants` tetap `Seq Scan`, 501
  baris, tidak perlu index tambahan). FK: baris `Trigger for constraint
  fk_merchant: time=` kurang lebih 70 sampai 90 ms tanpa index dan kurang dari 1 ms
  dengan `idx_m`.
- **Gerbang 2:** Kalau mentee menyimpulkan "index join selalu membantu": minta ia
  menunjuk di plan B apakah `idx_m` muncul, dan menjelaskan kenapa membaca
  seluruh tabel satu kali lebih murah daripada 2 juta lompatan.
