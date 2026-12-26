# K5. Biaya index pada tulis: INSERT, UPDATE, dan memutuskan index yang dipertahankan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di 3-04 kamu sudah melihat bahwa index punya harga. Di sini kamu
  **mengukurnya** dan belajar memutuskan. Tiap `INSERT` menulis satu entri ke
  **setiap** index tabel. Tiap `UPDATE` bisa menulis ke setiap index juga,
  kecuali kondisi khusus (HOT, di bawah). Jadi biaya tulis naik kurang lebih
  sebanding jumlah index, sedangkan manfaatnya hanya dirasakan query yang
  memakainya. Keputusan sehat selalu berbentuk bukti: index ini dipakai query
  apa, dan dibayar dengan apa.
- **Mekanisme:** **INSERT**: 300.000 baris ke tabel yang sama makin lambat tiap
  index bertambah (di lab: kurang lebih 0,1 sampai 0,2 detik tanpa index, 0,4 dengan satu,
  1,3 sampai 1,5 dengan tiga, 1,9 sampai 2 detik dengan lima). Waktu naik karena tiap baris
  harus masuk ke posisi terurut di setiap B-tree, dan ukuran total index
  cepat menyaingi tabel (kurang lebih 46 MB index untuk 43 MB tabel di lab).
  **UPDATE** punya dua jalur. Kalau tidak ada kolom terindeks yang **nilainya
  berubah** dan masih ada ruang di blok yang sama, PostgreSQL memakai **HOT
  update** (heap-only tuple): versi baru ada di blok yang sama dan **tidak
  menyentuh index sama sekali**. Kalau kolom terindeks berubah (termasuk
  kolom di `INCLUDE`), versi baru butuh entri baru di **setiap** index. Syarat
  ruang itu penting: tabel yang blok-nya penuh tidak bisa HOT walau kolomnya
  aman. Parameter `fillfactor` (misalnya 70) menyisakan ruang di tiap blok untuk
  itu. Di lab, `UPDATE` 100.000 baris pada tabel dengan lima index: mengubah
  `trx_code` (tanpa index) kurang lebih 0,7 sampai 0,9 detik dengan sekitar 43
  ribu update HOT, mengubah `status` (terindeks) kurang lebih 1,2 detik dengan
  nol HOT, dan tanpa index sama sekali kurang lebih 0,1 detik.
  **Memutuskan:** `pg_stat_user_indexes` mencatat `idx_scan` (berapa kali
  index dipakai sejak statistik direset) dan ukuran lewat
  `pg_relation_size(indexrelid)`. Index dengan `idx_scan = 0` setelah periode
  beban yang mewakili (termasuk laporan bulanan dan jam puncak) adalah kandidat
  dibuang. Sebelum membuang: (1) bukan `PRIMARY KEY`, `UNIQUE`, atau penjaga
  FK (K4), (2) simpan definisinya (`pg_get_indexdef`) supaya bisa dibuat
  ulang, (3) statistik dibaca di semua replika yang melayani query, karena
  `idx_scan` dihitung per server. Index yang dipakai tetapi **hampir selalu bisa
  digantikan** index lain (misalnya `(created_at)` dan `(status, created_at)`
  untuk query yang sama) juga kandidat digabung.
  Dua catatan lagi. `fillfactor` mengatur seberapa penuh sebuah blok diisi saat
  baris ditulis ke dalamnya. `CREATE INDEX` membangun index dengan membaca
  tabel lalu mengurutkan, sedangkan `INSERT` ke tabel yang sudah berindex
  menyisipkan entri satu per satu ke posisinya.
- **Analogi:** Gudang dengan lima rak katalog. Tiap barang masuk harus dicatat
  di kelima rak. Barang yang hanya berubah warna label tidak perlu mengubah rak
  (HOT), kecuali warna itu dipakai sebagai kunci rak. Analogi berhenti di
  sini: kamu tidak bisa memberi tahu rak mana yang jarang dibuka tanpa mencatat
  pemakaian, dan catatan itu bisa hilang kalau statistik direset.
- **Salah kaprah umum:** (1) "Indexnya kecil, jadi murah." Cek ukuran dan
  jumlah: lima index kecil tetap lima kali tulis. (2) "`UPDATE` kolom yang tidak
  terindeks tidak pernah menyentuh index." Hanya kalau ruang blok cukup (HOT).
  (3) "`idx_scan` nol, hapus saja." Cek jenis index, periode, dan replika.
- **Pendalaman:** [S] `pg_stat_reset()` dan periode pengamatan.
  [B] `n_tup_hot_upd` dan `fillfactor` untuk tabel yang banyak di-update.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Impor awal memuat 5 juta baris ke tabel **baru** yang butuh tiga
  index. Rekan membuat ketiga index dulu, lalu memuat data. Apa usulmu, kenapa,
  dan kenapa cara itu tidak otomatis cocok untuk tabel yang sudah dipakai
  aplikasi?
- **Pertanyaan varian:** Tim menjalankan `ALTER TABLE produk SET (fillfactor = 70)`
  lalu langsung `UPDATE` 30 ribu baris pada kolom tanpa index. Dari 30.000
  update hanya puluhan yang HOT. Kenapa?
- **Kriteria tuntas:** Muat dulu, lalu `CREATE INDEX`: tiap index dibangun sekali
  dari data yang diurutkan, bukan jutaan penyisipan satu per satu, dan hasilnya
  biasanya lebih padat. Di tabel hidup, membuang index membuat query lambat,
  `UNIQUE` berhenti menjaga, dan membangun ulang punya urusan lock (K6). Varian:
  `fillfactor` berlaku saat blok diisi sesudahnya. Blok lama masih penuh. Ruang
  baru muncul kalau tabel ditulis ulang (`VACUUM FULL`, yang mengunci tabel)
  atau pelan-pelan seiring versi lama dibersihkan.
- **Jawaban keliru yang lazim:** "Urutan tidak berpengaruh, hasil akhirnya
  sama." "`fillfactor` langsung merapikan semua blok."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa kali lebih lambat `INSERT` 300.000
  baris dengan lima index dibanding tanpa index (2x, 10x, 20x)? Mana yang lebih
  cepat untuk 100.000 `UPDATE`: mengubah `trx_code` atau `status` (dengan lima
  index)? Dari lima index, mana yang `idx_scan`-nya 0 setelah beberapa query?
- **Perintah:** (di `~/labs/db`; `pl` dari `index.md`. Tabel uji `trx_w` dibuang di
  akhir. Jalankan tiap pengukuran dua kali, angka pertama bisa lebih lambat)
  ```
  pl -c "CREATE TABLE trx_w (LIKE transactions INCLUDING DEFAULTS) WITH (fillfactor = 70)"
  cat > sql/w.sql <<'SQL'
  \timing on
  TRUNCATE trx_w;
  INSERT INTO trx_w SELECT * FROM transactions WHERE id <= 300000;
  SQL
  ins() { pl -f /sql/w.sql | grep "^Time" | tail -1; }
  echo "-- 0 index"; ins; ins
  pl -c "CREATE INDEX w1 ON trx_w (created_at)"
  echo "-- 1 index"; ins; ins
  pl -c "CREATE INDEX w2 ON trx_w (user_id, created_at)" -c "CREATE INDEX w3 ON trx_w (status, created_at) INCLUDE (amount)"
  echo "-- 3 index"; ins; ins
  pl -c "CREATE INDEX w4 ON trx_w (merchant_id)" -c "CREATE INDEX w5 ON trx_w (payment_method)"
  echo "-- 5 index"; ins; ins
  pl -At -c "SELECT pg_size_pretty(pg_relation_size('trx_w')) AS tabel, pg_size_pretty(pg_indexes_size('trx_w')) AS semua_index"
  ```
  Lalu `UPDATE`. `n_tup_hot_upd` menghitung update HOT. Statistik butuh sekitar
  satu detik untuk muncul:
  ```
  cat > sql/u1.sql <<'SQL'
  \timing on
  UPDATE trx_w SET trx_code = trx_code || 'x' WHERE id <= 100000;
  SQL
  cat > sql/u2.sql <<'SQL'
  \timing on
  UPDATE trx_w SET status = CASE WHEN status = 'COMPLETED' THEN 'PENDING' ELSE 'COMPLETED' END WHERE id <= 100000;
  SQL
  upd() {
    pl -c "TRUNCATE trx_w" -c "INSERT INTO trx_w SELECT * FROM transactions WHERE id <= 300000" -c "VACUUM trx_w" -c "SELECT pg_stat_reset_single_table_counters('trx_w'::regclass)" > /dev/null
    pl -f /sql/$1 | grep "^Time"; sleep 2
    pl -At -c "SELECT n_tup_upd, n_tup_hot_upd FROM pg_stat_user_tables WHERE relname = 'trx_w'"
  }
  echo "-- 5 index, trx_code (tanpa index)"; upd u1.sql
  echo "-- 5 index, status (terindeks)"; upd u2.sql
  ```
  Terakhir, memutuskan dengan bukti. Jalankan beberapa query "nyata", lihat
  siapa yang dipakai:
  ```
  pl -c "TRUNCATE trx_w" -c "INSERT INTO trx_w SELECT * FROM transactions WHERE id <= 300000" -c "VACUUM (ANALYZE) trx_w" -c "SELECT pg_stat_reset_single_table_counters('trx_w'::regclass)" > /dev/null
  pl <<'SQL' > /dev/null
  SELECT max(created_at) - interval '7 days' AS batas FROM trx_w \gset
  SELECT id FROM trx_w WHERE user_id = 12345 ORDER BY created_at DESC LIMIT 20;
  SELECT id FROM trx_w WHERE user_id = 100 ORDER BY created_at DESC LIMIT 20;
  SELECT count(*), sum(amount) FROM trx_w WHERE status = 'PENDING' AND created_at >= :'batas';
  SELECT count(*) FROM trx_w WHERE created_at >= :'batas';
  SELECT count(*) FROM trx_w WHERE merchant_id = 77;
  SQL
  sleep 2
  pl -c "SELECT indexrelname, idx_scan, pg_size_pretty(pg_relation_size(indexrelid)) AS ukuran FROM pg_stat_user_indexes WHERE relname = 'trx_w' ORDER BY indexrelname"
  pl -At -c "SELECT pg_get_indexdef('w5'::regclass)"
  pl -c "DROP INDEX w5"
  pl -c "DROP TABLE trx_w"
  ```
- **Hasil diharapkan:** `INSERT` (kurang lebih, mesinmu berbeda): 0 index
  100 sampai 400 ms (jalan pertama bisa lebih lambat), 1 index 350 sampai 450
  ms, 3 index kurang lebih 1,1 sampai 1,5 detik, 5 index 1,4 sampai 2,3 detik.
  Tabel kurang lebih 43 MB (`fillfactor` 70) dan semua index kurang lebih 46 MB. `UPDATE` 100.000 baris, lima index:
  `trx_code` kurang lebih 0,7 sampai 0,9 detik dan `n_tup_hot_upd` kurang lebih
  43.000 dari `n_tup_upd` 100.000. `status`: kurang lebih 1,2 detik dan `n_tup_hot_upd`
  `0`. Tabel `pg_stat_user_indexes`: `w5` punya `idx_scan` `0` dan ukuran
  kurang lebih 1,9 MB, `w1` sampai `w4` masing-masing 1 atau lebih (jumlah
  persis bisa berbeda: planner boleh memilih index mana pun yang cocok).
  `pg_get_indexdef` mencetak `CREATE INDEX w5 ON public.trx_w USING btree
  (payment_method)`.
- **Gerbang 2:** Kalau mentee memutuskan membuang `w1` karena "mirip `w3`":
  minta ia menunjuk query yang butuh `w1` dan membuktikannya dengan
  `EXPLAIN` setelah index itu dibuang di tabel uji.
