# K1. B-tree: apa yang disimpan, untuk apa, dan harganya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Index adalah struktur data terpisah dari tabel. Isinya nilai kolom
  yang kamu pilih, **terurut**, plus penunjuk ke lokasi barisnya di tabel
  (heap). Tipe bawaannya **B-tree**. Karena terurut, ia bisa mencari satu nilai
  atau satu rentang tanpa membaca seluruh tabel. Sebagai gantinya, kamu
  membayar ruang disk dan kerja ekstra di setiap penulisan.
- **Mekanisme:** B-tree adalah pohon seimbang: dari akar, beberapa lompatan
  sudah sampai ke daun yang berisi nilai terurut. Ia cocok untuk `=`, `<`, `>`,
  `BETWEEN`, dan `ORDER BY` (termasuk `ORDER BY ... LIMIT`, karena daun sudah
  terurut dan bisa dibaca dari ujung mana pun). Buat dengan `CREATE INDEX nama
  ON tabel (kolom)`, buang dengan `DROP INDEX nama`. Ukurannya kamu lihat dengan
  `pg_relation_size('nama')` atau `\di+`. Harga yang dibayar: (1) ruang, index di
  `created_at` kurang lebih seperempat ukuran tabel di lab ini; (2) tiap
  `INSERT`, `DELETE`, dan `UPDATE` pada kolom itu ikut mengubah index (K5 mengukurnya);
  (3) index tidak otomatis dipakai: planner menghitung biaya, lalu memilih.
  Index juga tidak mengubah hasil query, hanya cara PostgreSQL menemukannya.
- **Analogi:** Indeks di belakang buku: kata kunci terurut dan nomor halaman.
  Mencari satu istilah jadi cepat. Analogi ini berhenti di dua titik: indeks
  buku tidak berubah saat buku dicetak, sedangkan index database harus
  diperbarui tiap baris berubah. Dan kalau kamu butuh separuh isi buku, membuka
  indeks dulu malah lebih lambat daripada membaca dari halaman pertama (K2).
- **Contoh konkret:** `SELECT ... ORDER BY created_at DESC LIMIT 5` tanpa index
  membaca seluruh tabel lalu mengurutkan, kurang lebih puluhan milidetik. Dengan
  index di `created_at`, planner cukup membaca lima entri dari ujung index, di
  bawah satu milidetik.
- **Salah kaprah umum:** (1) "Index membuat query selalu lebih cepat." Tidak:
  planner bisa memilih tidak memakainya, dan di K2 kamu melihat kenapa. (2)
  "Index gratis kalau kolomnya jarang berubah." Tetap makan disk dan ikut
  dirawat saat `INSERT`. (3) "`PRIMARY KEY` dan `UNIQUE` tidak punya index."
  Keduanya otomatis membuat index B-tree.
- **Pendalaman:** [S] Index juga bisa dipakai untuk `LIKE 'abc%'` (dengan
  syarat collation), bukan untuk `LIKE '%abc'` (3-05). [B] Tipe index lain
  (Hash, GIN, BRIN) dan kapan dipakai.

## Fakta tambahan di halaman (hasil percobaan)
- Primary key tabel lab (2 juta baris) setinggi tiga tingkat (`bt_metap`, `level` 2).
- Studi kasus halaman: `WHERE trx_code = ...` tanpa index (`Parallel Seq Scan`) lawan
  `CREATE UNIQUE INDEX` (`Index Scan`, 4 blok, index kurang lebih 60 MB). Buang lagi index itu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel `anggota` punya `PRIMARY KEY (id)` dan `UNIQUE (email)`, belum pernah
  diberi `CREATE INDEX`. Rekan mau menambah index di `email` supaya login cepat,
  dan di `tanggal_lahir` supaya daftar "10 anggota tertua" cepat. Nilai tiap
  usulan, dan ceritakan apa yang terjadi di dalam database.
- **Pertanyaan varian:** Ada index di `skor`. `ORDER BY skor LIMIT 3` cepat, tetapi
  `ORDER BY skor % 10 LIMIT 3` tetap lambat. Kenapa?
- **Kriteria tuntas:** `email` sudah punya B-tree dari `UNIQUE`, jadi index kedua hanya
  menambah disk dan kerja tulis. Index `tanggal_lahir` berguna: daunnya terurut,
  cukup baca sepuluh entri dari ujung tanggal terkecil lalu ambil barisnya di
  heap, tanpa `Sort`; harganya disk dan tulis. Varian: index terurut menurut
  `skor` seperti tersimpan, bukan menurut hasil hitungan `skor % 10`, jadi semua
  baris tetap harus dihitung lalu diurutkan.
- **Jawaban keliru yang lazim:** "Login butuh index baru." "Index di `skor` mempercepat apa
  saja yang menyebut `skor`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Query "ringkasan 1 jam terakhir" (kurang
  dari 1.000 baris dari 2 juta) memakai node apa sekarang, dan node apa setelah
  index `created_at` dibuat? Seberapa besar index itu dibanding tabel?
- **Perintah:** (di `~/labs/db`, `pl` sudah didefinisikan)
  ```
  pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"
  pl <<'SQL'
  SELECT max(created_at) - interval '1 hour' AS batas FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT count(*), sum(amount) FROM transactions WHERE created_at >= :'batas';
  EXPLAIN (ANALYZE, BUFFERS) SELECT id, created_at FROM transactions ORDER BY created_at DESC LIMIT 5;
  SQL
  pl -c "CREATE INDEX idx_created ON transactions (created_at)" -c "ANALYZE transactions"
  pl -c '\di+ idx_created'
  pl -At -c "SELECT pg_size_pretty(pg_relation_size('idx_created')), pg_size_pretty(pg_relation_size('transactions'))"
  pl <<'SQL'
  SELECT max(created_at) - interval '1 hour' AS batas FROM transactions \gset
  EXPLAIN (ANALYZE, BUFFERS) SELECT count(*), sum(amount) FROM transactions WHERE created_at >= :'batas';
  EXPLAIN (ANALYZE, BUFFERS) SELECT id, created_at FROM transactions ORDER BY created_at DESC LIMIT 5;
  SQL
  ```
  Jangan hapus `idx_created`: K2 memakainya.
- **Hasil diharapkan:** Sebelum index: `pg_indexes` hanya `transactions_pkey`.
  Query pertama `Parallel Seq Scan` dengan `Rows Removed by Filter` ratusan
  ribu per worker, `Execution Time` kurang lebih 30 sampai 40 ms. Query kedua
  `Sort` dengan `top-N heapsort` di atas `Parallel Seq Scan`, kurang lebih 70
  sampai 80 ms. Setelah index: query pertama `Bitmap Heap Scan` dengan
  `Bitmap Index Scan on idx_created`, `rows=898`, kurang lebih 1 sampai 3 ms
  (turun kurang lebih satu orde). Query kedua `Index Scan Backward using
  idx_created`, tanpa `Sort`, di bawah 1 ms. `\di+` menunjukkan `btree` dan
  ukuran kurang lebih 43 MB. Tabel kurang lebih 199 MB, jadi index kurang lebih
  seperempat tabel. Hitungan `898` persis di seed contoh, milikmu bisa berbeda tipis.
- **Gerbang 2:** Kalau mentee menjawab bahwa query `count(*)` pertama
  "pasti pakai Index Only Scan": minta ia membaca plan dan menunjuk kolom yang
  dipakai query selain `created_at` (`amount`). Itu alasan ia perlu ke heap (K4).
