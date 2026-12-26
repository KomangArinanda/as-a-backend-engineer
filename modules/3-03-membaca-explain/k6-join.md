# K6. Membaca join: Hash, Merge, dan Nested Loop [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saat dua tabel digabung, planner memilih salah satu dari tiga
  strategi. **Hash Join** membangun tabel hash dari satu sisi (biasanya yang
  lebih kecil), lalu mencocokkan sisi lain. **Merge Join** mengurutkan kedua sisi
  lalu menggabungkannya seperti menyatukan dua daftar berurutan. **Nested
  Loop** mengambil satu baris dari sisi luar, lalu mencari pasangannya di sisi
  dalam, berulang untuk tiap baris luar. Modul ini hanya mengajarkan cara
  mengenali dan membacanya, bukan memilih. Pemilihan strategi bergantung pada
  estimasi baris (K5).
- **Mekanisme:** Di plan, node join punya dua anak. Anak pertama (atas)
  adalah sisi luar, anak kedua (bawah) sisi dalam. Pada `Nested Loop`, lihat
  `loops` di sisi dalam: itu berapa kali ia dijalankan, dan itulah
  biaya sebenarnya (`Rows Removed by Join Filter` yang besar tanda kerja
  sia-sia). Pada `Hash Join`, anak kedua adalah node `Hash` (sisi yang dihash),
  dan `Hash Cond` menunjukkan kondisi pencocokan. Pada `Merge Join`, kedua anak
  biasanya `Sort` (kecuali sudah berurutan karena index). Nested Loop
  murah kalau sisi luar sedikit baris. Hash Join umumnya baik untuk
  gabungan besar tanpa urutan. Untuk percobaan, kita memaksa planner dengan
  `SET LOCAL enable_hashjoin = off` di dalam transaksi. Pengaturan `enable_*`
  hanya untuk **belajar**: jangan dipakai sebagai perbaikan permanen di
  produksi, karena menyembunyikan penyebab (biasanya statistik, K5).
- **Analogi:** Mencocokkan daftar tamu dengan daftar meja. Nested Loop:
  untuk tiap tamu, cari mejanya satu per satu. Hash Join: catat dulu semua meja di
  papan tulis, lalu tiap tamu langsung melihat papan. Merge Join: urutkan kedua
  daftar lalu jalan bersama. Analogi ini berhenti di satu titik: papan
  tulis ada batas ukurannya (`work_mem`), dan kalau tidak muat, hash tumpah ke
  disk.
- **Salah kaprah umum:** (1) "`Nested Loop` itu lambat." Ia terbaik kalau
  sisi luar sedikit baris. Ia lambat kalau planner **mengira** sedikit, padahal
  banyak (Break-it 2). (2) "Urutan tabel di `FROM` menentukan sisi luar."
  Planner yang memutuskan. (3) "`Hash Join` selalu menang."
- **Pendalaman:** [S] Join yang memanfaatkan index di sisi dalam (3-05).
  [B] `Batches` pada Hash di plan.

## Fakta tambahan (dipakai halaman)
- Jatah memori hash: `work_mem` kali `hash_mem_multiplier`. Berlaku per operasi,
  per proses, per koneksi.
- Studi kasus halaman: `Hash Join` 600.000 baris dengan `work_mem` 4MB memberi
  `Batches: 8` dan `temp read/written`; `SET LOCAL work_mem = '64MB'` memberi
  `Batches: 1` tanpa `temp`. Waktu di mesin uji tidak berbeda nyata.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `Nested Loop` dengan sisi luar `actual rows=300 loops=1` dan
  sisi dalam `Index Scan (actual time=0.004..0.005 rows=1.00 loops=300)`. Rekan
  bilang "`loops=300`, ganti jadi Hash Join". Setuju? Hitung dulu.
- **Pertanyaan varian:** Laporan memakai `SELECT t.id, s.*` pada sebuah `Hash
  Join`, tabel `s` yang dicatat punya kolom teks panjang, dan plan menunjukkan
  `Batches: 16`. Laporan hanya menampilkan satu kolom angka dari `s`, dan
  konfigurasi tidak boleh diubah. Apa yang kamu coba, kenapa masuk akal, dan
  bagaimana membuktikannya?
- **Kriteria tuntas:** Sisi dalam total sekitar 0,005 x 300 = 1,5 ms, murah. Tidak
  ada alasan mengganti; lihat waktu total dan tebakan baris dulu. Varian: minta
  kolom yang dipakai saja, bukan `s.*`. Baris yang dicatat jadi lebih sempit,
  tabel hash lebih kecil. Buktikan dengan `EXPLAIN (ANALYZE, BUFFERS)` sebelum
  dan sesudah: `width`, `Batches`, dan `temp` turun. Di uji dengan 600.000
  baris, `Batches` 16 menjadi 8 dan `temp read` 15.862 menjadi 8.657 blok.
- **Jawaban keliru yang lazim:** "Nested Loop selalu lambat." "Tambah index
  supaya hash-nya hilang."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Join 3 baris `transactions` dengan 500
  baris `merchants`: strategi apa yang dipilih planner? Kalau
  `enable_hashjoin` dimatikan, strategi apa menggantikannya? Dan untuk 100 ribu baris?
- **Perintah:** (di `~/labs/db`; `merchants` adalah tabel kecil buatan, tanpa index)
  ```
  pl <<'SQL'
  CREATE TABLE merchants AS SELECT g AS id, 'Merchant ' || g AS nama, g % 5 AS wilayah FROM generate_series(1, 500) g;
  ANALYZE merchants;
  EXPLAIN (ANALYZE, BUFFERS OFF, COSTS OFF, TIMING OFF, SUMMARY OFF) SELECT t.id, m.nama FROM transactions t JOIN merchants m ON m.id = t.merchant_id WHERE t.id BETWEEN 1 AND 3;
  BEGIN;
  SET LOCAL enable_hashjoin = off;
  EXPLAIN (ANALYZE, BUFFERS OFF, COSTS OFF, TIMING OFF, SUMMARY OFF) SELECT t.id, m.nama FROM transactions t JOIN merchants m ON m.id = t.merchant_id WHERE t.id BETWEEN 1 AND 3;
  EXPLAIN (ANALYZE, BUFFERS OFF, COSTS OFF, TIMING OFF, SUMMARY OFF) SELECT count(*) FROM transactions t JOIN merchants m ON m.id = t.merchant_id WHERE t.id <= 100000;
  ROLLBACK;
  DROP TABLE merchants;
  SQL
  ```
  `SET LOCAL` hanya berlaku sampai `ROLLBACK`, jadi pengaturan planner kembali normal.
- **Hasil diharapkan:** Plan pertama: `Hash Join` dengan `Hash Cond:
  (m.id = t.merchant_id)`, `Seq Scan on merchants` dan, di bawah node `Hash`,
  `Index Scan using transactions_pkey`. Plan kedua: `Nested Loop` dengan
  `Join Filter`, `Seq Scan on merchants` sebagai sisi luar dan `Materialize`
  (`loops=500`) di atas `Index Scan` sebagai sisi dalam, serta `Rows Removed by
  Join Filter: 1497`. Plan ketiga: `Merge Join` dengan dua `Sort`
  (`Sort Key: t.merchant_id` dan `Sort Key: m.id`), kemungkinan di bawah
  `Gather` (bentuk persisnya bergantung pada jumlah worker). Tanpa
  `enable_hashjoin = off`, query ketiga memakai `Hash Join`.
- **Gerbang 2:** Kalau mentee menyimpulkan bahwa `Nested Loop` lebih lambat
  karena `Rows Removed by Join Filter` besar: minta ia menghitung
  baris sisi luar kali `loops` sisi dalam untuk query kecil itu, dan menilai
  apakah 1497 baris itu mahal.
