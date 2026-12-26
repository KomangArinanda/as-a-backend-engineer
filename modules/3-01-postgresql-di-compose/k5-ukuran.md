# K5. Mengukur ukuran dan kondisi data [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Sebelum mengoptimalkan, kamu perlu tahu seberapa besar datanya dan
  apa yang PostgreSQL "percaya" tentang tabel itu. Dua hal berbeda: ukuran
  di disk, dan **statistik** yang dipakai perencana query.
- **Mekanisme:** `\dt+` menampilkan ukuran tiap tabel. `pg_size_pretty(...)`
  mengubah angka byte menjadi "MB" yang terbaca. `pg_relation_size` hanya
  tabelnya (heap), `pg_indexes_size` hanya index, `pg_total_relation_size`
  tabel plus index plus data besar yang dipisah (TOAST). Sekarang tabel kita
  hanya punya index primary key, jadi index kecil. Modul index nanti
  menambahnya, dan kamu bisa melihat harganya di disk. Jumlah baris punya dua
  versi. `count(*)` menghitung sungguhan, jadi akurat tetapi membaca tabel.
  `reltuples` di `pg_class` adalah **perkiraan** yang diisi `ANALYZE` (atau
  autovacuum). Pada tabel yang belum pernah dianalisis, nilainya `-1`. Statistik
  per kolom ada di `pg_stats` (nilai tersering dan frekuensinya). Dari situ
  perencana tahu bahwa COMPLETED sekitar 85%.
  `ANALYZE` membaca sampel pada tabel besar, jadi `most_common_freqs` hanya
  mendekati hitungan sebenarnya.
  Ukuran disimpan per page (bawaan 8 kB); `pg_size_pretty` memakai 1024.
  `pg_stat_user_tables.last_analyze`/`last_autoanalyze` menunjukkan umur
  statistik.
- **Analogi:** `count(*)` seperti menghitung semua kursi di stadion satu per
  satu. `reltuples` seperti angka kapasitas yang tertulis di tiket: cepat,
  hampir selalu mendekati, tetapi bisa ketinggalan kalau stadion baru direnovasi.
  Analogi ini berhenti di satu titik: `reltuples` diperbarui oleh proses
  terpisah, jadi umurnya bergantung kapan terakhir ia dijalankan.
- **Salah kaprah umum:** (1) "`\dt+` menampilkan ukuran total termasuk index."
  Tidak: kolom `Size` memakai `pg_table_size` (heap, TOAST, dan berkas
  pembantu), tanpa index. Gunakan `pg_total_relation_size` untuk total. (2) "`reltuples`
  selalu sama dengan `count(*)`." Hanya setelah `ANALYZE`, dan tetap perkiraan.
  (3) "Database 250 MB itu kecil, tidak perlu index." Ukuran saja tidak
  menentukan, pola aksesnya yang menentukan. Modul EXPLAIN membahasnya.
- **Pendalaman:** [S] `pg_stat_user_tables` (n_live_tup, last_autoanalyze).
  [B] Bloat dan `VACUUM`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Untuk tabel `log`, `pg_relation_size` 80 MB,
  `pg_indexes_size` 300 MB, dan `pg_total_relation_size` 520 MB. Rekan berkata:
  "buang semua index, tabel ini tinggal 80 MB". Berapa sisa yang lebih masuk
  akal, dan apa yang kamu periksa sebelum membuang index mana pun?
- **Pertanyaan varian:** Sesudah `ANALYZE`, status `DISPUTED` yang hanya 3
  baris dari 2 juta tidak muncul di `most_common_vals`. Rekan menyimpulkan
  status itu tidak ada di tabel. Benarkah, dan bagaimana memastikannya?
- **Kriteria tuntas:** Kira-kira 220 MB (520 dikurangi 300): 140 MB di luar
  heap dan index adalah TOAST (nilai besar yang disimpan terpisah) dan berkas
  pembantu, yang tidak ikut hilang. Periksa index mana yang besar (`\di+`),
  apakah dipakai query atau menjaga aturan (primary key, unik), serta kolom
  berisi nilai besar.
  Varian: tidak. `pg_stats` diringkas dari sampel, jadi nilai langka bisa
  terlewat. Pastikan dengan query langsung: `SELECT count(*) ... WHERE status =
  'DISPUTED'`.
- **Jawaban keliru yang lazim:** "Selisihnya pasti bug." "Tidak ada di
  `pg_stats` berarti tidak ada di tabel."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Seberapa besar tabel `transactions`:
  puluhan, ratusan, atau ribuan MB? Index lebih besar atau lebih kecil dari
  tabel? Apa `reltuples` untuk tabel baru berisi 100.000 baris sebelum
  `ANALYZE`?
- **Perintah:** (di `~/labs/db-latihan`, data dari K4)
  ```
  cd ~/labs/db-latihan
  docker compose exec db psql -U idp -d idplab -c '\dt+'
  docker compose exec db psql -U idp -d idplab -c "SELECT pg_size_pretty(pg_total_relation_size('transactions')) AS total, pg_size_pretty(pg_relation_size('transactions')) AS tabel, pg_size_pretty(pg_indexes_size('transactions')) AS indeks"
  docker compose exec db psql -U idp -d idplab -c "SELECT reltuples::bigint AS perkiraan FROM pg_class WHERE relname = 'transactions'" -c '\timing on' -c "SELECT count(*) FROM transactions"
  docker compose exec db psql -U idp -d idplab -c "CREATE TABLE demo AS SELECT n FROM generate_series(1, 100000) AS n" -c "SELECT reltuples::bigint FROM pg_class WHERE relname = 'demo'" -c "ANALYZE demo" -c "SELECT reltuples::bigint FROM pg_class WHERE relname = 'demo'" -c "DROP TABLE demo"
  docker compose exec db psql -U idp -d idplab -c "SELECT attname, n_distinct, most_common_vals FROM pg_stats WHERE tablename = 'transactions' AND attname IN ('status', 'payment_method')"
  ```
- **Hasil diharapkan:** `\dt+` menunjukkan `transactions` kurang lebih 200 MB.
  Total kurang lebih 240 MB, tabel kurang lebih 200 MB, indeks kurang lebih 43 MB
  (angka mesin lain bisa sedikit berbeda). `perkiraan` 2000000, dan `count(*)`
  juga 2000000 dalam kurang lebih puluhan sampai ratusan milidetik. Untuk
  `demo`: `-1` sebelum `ANALYZE`, `100000` sesudahnya. `pg_stats` menunjukkan
  `status` dengan `n_distinct 4` dan `payment_method` dengan `n_distinct 5`;
  nilai tersering `{COMPLETED,PENDING,FAILED,REFUNDED}` dan
  `{QRIS,VA_BCA,EWALLET,CARD,VA_MANDIRI}`.
- **Gerbang 2:** Kalau mentee menjawab bahwa `-1` berarti tabel kosong: minta
  ia menjalankan `count(*)` pada `demo` sebelum `ANALYZE` dan membandingkannya.
