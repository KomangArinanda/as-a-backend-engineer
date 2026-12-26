# K5. Statistik planner: ANALYZE, pg_stats, dan estimasi yang meleset [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Planner tidak melihat isi tabel saat menyusun plan. Ia membaca
  **statistik**: ringkasan yang dikumpulkan sebelumnya (berapa baris, nilai apa
  yang paling sering muncul, sebarannya). Dari situ ia menebak berapa baris yang
  lolos tiap kondisi (angka `rows=` di plan) dan memilih plan termurah. Kalau
  statistik basi, tebakannya salah, dan plan yang dipilih bisa buruk. Perintah
  `ANALYZE nama_tabel` mengambil sampel tabel dan memperbarui statistik itu.
  Ini **berbeda** dari `EXPLAIN ANALYZE` (K1): `ANALYZE` biasa tidak
  menampilkan plan dan tidak menjalankan query-mu.
- **Mekanisme:** Hasil `ANALYZE` disimpan di dua tempat. `pg_class.reltuples`
  (perkiraan jumlah baris) dan `relpages` (jumlah blok), serta `pg_stats`
  (per kolom: `n_distinct`, `most_common_vals` dan `most_common_freqs`,
  histogram). Autovacuum menjalankan `ANALYZE` otomatis kalau jumlah baris yang
  berubah melewati ambang: `autovacuum_analyze_threshold` ditambah
  `autovacuum_analyze_scale_factor` kali jumlah baris. Proses itu berjalan
  periodik (`autovacuum_naptime`), jadi ada **jendela waktu** di antara bulk
  load dan `ANALYZE` otomatis. Di jendela itu, statistik kolom masih milik data
  lama. Jumlah baris total masih cukup benar (planner menyesuaikannya dengan
  ukuran tabel sekarang). Yang meleset adalah **sebaran nilai**: nilai
  baru yang tidak ada di statistik dianggap hampir tidak ada. Perhatikan
  `rows=1` pada contoh lab, padahal sejuta baris sebenarnya lolos. Dampak ke
  plan: dengan `rows=1`, planner merasa aman memilih strategi untuk
  "sedikit baris", yang bisa fatal kalau kenyataannya sejuta (Break-it 2).
  `VACUUM` adalah pekerjaan lain (membersihkan baris mati dan peta visibilitas
  untuk `Index Only Scan`, K3). Autovacuum biasanya menjalankan keduanya.
- **Analogi:** Planner seperti manajer restoran yang merencanakan stok dari
  catatan penjualan bulan lalu. Kalau menu baru laris tapi catatan belum
  diperbarui, ia memesan terlalu sedikit dan dapur kewalahan. Analogi ini berhenti
  di satu titik: manajer tahu kapan ia terakhir memperbarui catatan, sedangkan
  planner tidak tahu data nyata sudah berubah sejauh apa, ia hanya percaya statistiknya.
- **Salah kaprah umum:** (1) "Query lambat tiba-tiba, pasti butuh index
  baru." Cek dulu estimasi vs kenyataan. Bisa saja statistik basi. (2)
  "Autovacuum selalu menjaga statistik tetap segar." Ada jeda, dan di tabel
  yang diubah massal sekaligus, jeda itu cukup untuk satu plan yang buruk. (3)
  "`ANALYZE` mengunci atau memperlambat database parah." Ia mengambil sampel,
  biasanya cepat, dan aman dijalankan.
- **Pendalaman:** [S] `default_statistics_target` dan statistik multi-kolom
  (`CREATE STATISTICS`). [B] Cara kerja sampel dan histogram.

## Fakta tambahan (dipakai halaman)
- Perkiraan untuk nilai yang umum kira-kira `reltuples` kali porsinya di
  `most_common_freqs`.
- Studi kasus halaman: dua kolom berkorelasi (kota, provinsi) ditebak 971, nyata
  10.000, walau `ANALYZE` baru; `CREATE STATISTICS ... (dependencies)` lalu
  `ANALYZE` menjadi 9983.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel 8 juta baris, `most_common_vals` `{A,B,C}` dengan porsi
  `{0.60,0.30,0.10}`. Berapa kira-kira `rows=` untuk `kolom = 'B'`? Lalu sebuah
  job menghapus semua baris `B`, dan belum ada `VACUUM` atau `ANALYZE`. Berapa
  estimasi dan kenyataan untuk `B` sekarang?
- **Pertanyaan varian:** Tabel 10 juta baris. Job hari ini mengubah 300.000
  baris. Ambang bawaan 50 + 0.1 x jumlah baris. Akankah autovacuum menjalankan
  `ANALYZE` karena job itu saja, dan apa yang kamu lakukan?
- **Kriteria tuntas:** 8.000.000 x 0,30 = 2,4 juta. Sesudah dihapus, estimasi
  tetap sekitar 2,4 juta (statistik lama, ukuran berkas belum berubah), nyata 0.
  Varian: tidak, ambangnya sekitar 1.000.050. Jalankan `ANALYZE` di akhir job
  (atau turunkan `autovacuum_analyze_scale_factor` untuk tabel itu).
- **Jawaban keliru yang lazim:** "Estimasi langsung jadi 0." "Autovacuum pasti
  langsung menganalisis sesudah job besar."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tabel salinan 2 juta baris, sudah
  di-`ANALYZE`. Kamu menambah satu juta baris berstatus `ARCHIVED`. Sebelum
  `ANALYZE` lagi: berapa estimasi `rows=` untuk `status = 'ARCHIVED'`, dan
  berapa yang nyata? Berapa estimasinya sesudah `ANALYZE`? Apakah `reltuples`
  ikut berubah?
- **Perintah:** (di `~/labs/db`; salinan `trx_copy` memutus `autovacuum` supaya
  hasilnya tidak berebut dengan autovacuum, dan `transactions` tidak disentuh)
  ```
  pl -At -c "SHOW autovacuum_analyze_threshold" -c "SHOW autovacuum_analyze_scale_factor" -c "SHOW autovacuum_naptime"
  pl <<'SQL'
  DROP TABLE IF EXISTS trx_copy;
  CREATE TABLE trx_copy AS SELECT * FROM transactions;
  ALTER TABLE trx_copy SET (autovacuum_enabled = false);
  ANALYZE trx_copy;
  SELECT reltuples::bigint AS reltuples, relpages FROM pg_class WHERE relname = 'trx_copy';
  SELECT most_common_vals, most_common_freqs FROM pg_stats WHERE tablename = 'trx_copy' AND attname = 'status';
  EXPLAIN SELECT * FROM trx_copy WHERE status = 'COMPLETED';
  INSERT INTO trx_copy (id, trx_code, user_id, merchant_id, payment_method, amount, status, created_at)
  SELECT id + 2000000, trx_code, user_id, merchant_id, payment_method, amount, 'ARCHIVED', created_at
  FROM transactions WHERE id <= 1000000;
  SELECT reltuples::bigint AS reltuples, relpages, pg_relation_size('trx_copy') / 8192 AS blok_sekarang FROM pg_class WHERE relname = 'trx_copy';
  EXPLAIN (ANALYZE) SELECT * FROM trx_copy WHERE status = 'ARCHIVED';
  ANALYZE trx_copy;
  SELECT reltuples::bigint AS reltuples, relpages FROM pg_class WHERE relname = 'trx_copy';
  SELECT most_common_vals, most_common_freqs FROM pg_stats WHERE tablename = 'trx_copy' AND attname = 'status';
  EXPLAIN (ANALYZE) SELECT * FROM trx_copy WHERE status = 'ARCHIVED';
  DROP TABLE trx_copy;
  SQL
  ```
- **Hasil diharapkan:** Tiga `SHOW` (bawaan, bisa berbeda): `50`, `0.1`, `1min`.
  Setelah `ANALYZE` pertama: `reltuples` `2000000`, `relpages` kurang lebih 25 ribu,
  `most_common_vals` empat status dengan `COMPLETED` kurang lebih 0,85. `EXPLAIN` pertama:
  `rows=` kurang lebih 1,7 juta. Setelah `INSERT`: `reltuples` **masih**
  `2000000`, tetapi `blok_sekarang` kurang lebih 38 ribu (naik). Plan `ARCHIVED`
  sebelum `ANALYZE`: `rows=1` di estimasi, tetapi `actual ... rows=1000000`.
  Bisa berupa `Gather` di atas `Parallel Seq Scan` (kenyataan per worker kurang
  lebih sepertiga). Setelah `ANALYZE`: `reltuples` kurang lebih 3 juta (perkiraan,
  bukan persis), `most_common_vals` memuat `ARCHIVED` dengan frekuensi kurang
  lebih 0,33, dan estimasi mendekati satu juta (kurang lebih satu juta, angkanya bergeser tipis tiap `ANALYZE`), `Seq Scan` biasa.
- **Gerbang 2:** Kalau mentee mengatakan estimasi `rows=1` "ketemu karena
  tabelnya sedikit": minta ia menunjuk `reltuples` dan `blok_sekarang` lalu
  menjelaskan bagian mana yang benar dan bagian mana yang basi.
