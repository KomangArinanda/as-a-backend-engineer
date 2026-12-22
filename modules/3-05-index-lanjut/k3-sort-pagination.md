# K3. Index untuk sorting dan pagination: composite, OFFSET, dan keyset [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Halaman "20 transaksi terbaru milik X" adalah pola paling umum di
  backend: **filter + urutkan + batasi** (`WHERE ... ORDER BY ... LIMIT 20`).
  Index B-tree sudah terurut, jadi index yang tepat membuat database **tidak
  perlu mengurutkan sama sekali**: ia membaca 20 entri pertama (atau terakhir)
  dan berhenti. Tanpa itu, ia mengambil semua baris yang cocok, mengurutkan,
  lalu membuang hampir semuanya. Untuk halaman dalam, ada masalah kedua:
  `OFFSET` besar. Solusinya **keyset pagination**.
- **Mekanisme:** Aturan composite: kolom **equality** dulu, lalu kolom
  **urutan** (K3 di 3-04). `WHERE merchant_id = 77 ORDER BY created_at DESC,
  id DESC LIMIT 20` dilayani `(merchant_id, created_at DESC, id DESC)`: index
  melompat ke `merchant_id = 77`, lalu membaca urutan yang sudah benar. Plan
  tidak punya node `Sort`, dan `LIMIT` menghentikan scan setelah 20 baris.
  Index satu kolom `(merchant_id)` tetap membaca semua 4.000 baris merchant itu
  lalu mengurutkannya (`Sort` top-N). Arah urutan perlu cocok: index `(a
  DESC, b DESC)` melayani `ORDER BY a DESC, b DESC` dan kebalikannya persis
  (`a ASC, b ASC`) lewat scan mundur, bukan campuran arah. **Tie-breaker**:
  `created_at` bisa kembar, jadi tambahkan `id` agar urutan total dan stabil.
  Tanpa itu, dua halaman bisa menampilkan baris yang sama atau melewatkan satu.
  **OFFSET lambat di halaman dalam**: `OFFSET 99980 LIMIT 20` tetap membaca
  dan membuang 99.980 baris dulu. Biayanya naik **linear** dengan nomor
  halaman, di halaman pertama murah. Plan menunjukkan `Index Scan` dengan
  `rows=100000` untuk 20 baris yang dikembalikan. **Keyset** (juga
  disebut seek): klien mengirim kunci baris terakhir halaman sebelumnya,
  query memakai `WHERE (created_at, id) < (:ts, :id) ORDER BY created_at DESC,
  id DESC LIMIT 20`. Index melompat langsung ke posisi itu: biayanya tetap, di
  halaman berapa pun. Harganya: tidak bisa lompat ke "halaman 5000" langsung
  (hanya berikutnya atau sebelumnya), dan kunci harus unik dan terurut.
  Perbandingan baris `(a, b) < (x, y)` memakai satu index dengan arah sama untuk
  kedua kolom. Bonus: keyset stabil saat ada baris baru, karena posisinya
  ditandai oleh kunci, bukan oleh hitungan baris.
- **Analogi:** Mencari halaman di buku tebal. OFFSET: kamu menghitung dari
  halaman satu sampai 5000 setiap kali kamu membuka buku. Keyset: kamu
  menyelipkan pembatas di tempat terakhir kamu berhenti dan membuka langsung
  di sana. Analogi berhenti di sini: dengan pembatas kamu tidak bisa
  meloncat ke halaman 3000 tanpa pembatas yang cocok.
- **Salah kaprah umum:** (1) "Ada index `created_at`, jadi sort pasti dibantu."
  Kalau ada `WHERE` pada kolom lain, index `created_at` saja tidak menolong:
  ia harus menyaring di heap. Equality dulu. (2) "OFFSET tidak masalah, kan
  ada `LIMIT`." `LIMIT` hanya membatasi yang dikirim, `OFFSET` tetap dikerjakan.
  (3) "Keyset cukup dengan `WHERE created_at < :ts`." Baris kembar waktu hilang
  di batas halaman. Pakai pasangan `(created_at, id)`.
- **Pendalaman:** [S] Halaman terakhir dan "sebelumnya" pada keyset (balik
  urutan, lalu balik hasil). [B] Menghitung total halaman (`count(*)`) itu
  sendiri mahal di tabel besar: pertimbangkan perkiraan atau tanpa total.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Halaman riwayat transaksi memakai `ORDER BY created_at DESC
  LIMIT 20 OFFSET :n` dan terasa lambat di halaman 5000 walau index
  `(created_at)` ada. Kenapa, bagaimana kamu membuktikannya di plan, dan apa
  perbaikannya (termasuk satu hal yang tidak lagi bisa dilakukan pengguna)?
- **Pertanyaan varian:** Pagination keyset memakai `WHERE created_at < :ts`
  saja. Kapan itu menghasilkan data hilang, dan apa yang ditambahkan?
- **Kriteria tuntas:** OFFSET membaca dan membuang `n` baris tiap permintaan, jadi
  waktu naik sebanding nomor halaman. Bukti: `Index Scan` dengan `rows=` kurang
  lebih sama dengan `OFFSET + 20` dan waktu naik di halaman dalam. Perbaikan:
  keyset `WHERE (created_at, id) < (:ts, :id) ORDER BY created_at DESC, id
  DESC LIMIT 20` dengan index `(created_at DESC, id DESC)`. Konsekuensi:
  tidak ada lompat ke halaman tertentu. Varian: kalau banyak baris punya
  `created_at` yang sama persis, baris yang berbagi nilai di batas halaman bisa
  terlewat. Tambahkan `id` sebagai tie-breaker di `ORDER BY` dan di kondisi.
- **Jawaban keliru yang lazim:** "Naikkan `work_mem`." "Tambah index di
  `id`." "Cache halaman 5000."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk merchant 77 (4.027 baris), apakah
  `(merchant_id)` cukup? Node apa yang tersisa, dan hilang dengan index
  composite mana? Untuk halaman 5000 dengan `OFFSET`, berapa baris yang dibaca
  index, dan berapa dengan keyset?
- **Perintah:** (di `~/labs/db`; `pl` dan `ex` dari `index.md`)
  ```
  M="SELECT id, trx_code, amount, status, created_at FROM transactions WHERE merchant_id = 77 ORDER BY created_at DESC, id DESC LIMIT 20"
  pl -At -c "SELECT count(*) FROM transactions WHERE merchant_id = 77"
  echo "== tanpa index"; ex "$M" > /dev/null; ex "$M"
  pl -c "CREATE INDEX idx_m ON transactions (merchant_id)" -c "ANALYZE transactions"
  echo "== satu kolom"; ex "$M" > /dev/null; ex "$M"
  pl -c "DROP INDEX idx_m" -c "CREATE INDEX idx_mc ON transactions (merchant_id, created_at DESC, id DESC)" -c "ANALYZE transactions"
  echo "== composite filter + sort"; ex "$M" > /dev/null; ex "$M"
  pl -c "DROP INDEX idx_mc"
  ```
  Sekarang feed global dan halaman dalam:
  ```
  C="id, trx_code, amount, status, created_at"
  pl -At -c "SELECT ceil(count(*) / 20.0)::int AS jumlah_halaman FROM transactions"
  pl -c "CREATE INDEX idx_feed ON transactions (created_at DESC, id DESC)" -c "VACUUM (ANALYZE) transactions"
  for off in 0 1980 99980 999980; do
    echo "== OFFSET $off"; ex "SELECT $C FROM transactions ORDER BY created_at DESC, id DESC LIMIT 20 OFFSET $off"
  done
  pl <<'SQL'
  SELECT created_at AS k_ts, id AS k_id FROM transactions ORDER BY created_at DESC, id DESC LIMIT 1 OFFSET 99979 \gset
  \echo == keyset setelah baris ke-99980
  EXPLAIN (ANALYZE, COSTS OFF) SELECT id, trx_code, amount, status, created_at FROM transactions WHERE (created_at, id) < (:'k_ts', :k_id) ORDER BY created_at DESC, id DESC LIMIT 20;
  SELECT (SELECT array_agg(id) FROM (SELECT id FROM transactions ORDER BY created_at DESC, id DESC LIMIT 20 OFFSET 99980) a)
       = (SELECT array_agg(id) FROM (SELECT id FROM transactions WHERE (created_at, id) < (:'k_ts', :k_id) ORDER BY created_at DESC, id DESC LIMIT 20) b) AS halaman_sama;
  SQL
  pl -c "DROP INDEX idx_feed"
  ```
- **Hasil diharapkan:** Merchant 77 punya `4027` baris (seed 3-01). Tanpa index:
  `Parallel Seq Scan` dengan `Sort`, kurang lebih 20 sampai 100 ms. Index
  `(merchant_id)`: `Bitmap Heap Scan` membaca `rows=4027` lalu `Sort` top-N,
  kurang lebih 4 sampai 13 ms. Index composite: `Index Scan using idx_mc`,
  `rows=20`, tanpa `Sort`, kurang dari 1 ms. `jumlah_halaman` tepat `100000`.
  `OFFSET 0`: `Index Scan` `rows=20`, kurang lebih 0,2 ms. `OFFSET 1980`: `rows=2000`,
  kurang lebih 9 ms. `OFFSET 99980`: `rows=100000`, kurang lebih 100 sampai 300
  ms. `OFFSET 999980`: `rows=1000000`, kurang lebih satu detik. Keyset:
  `Index Scan` dengan `Index Cond: (ROW(created_at, id) < ROW(...))`, `rows=20`,
  kurang lebih 0,1 ms, dan `halaman_sama` bernilai `t`. Waktu OFFSET
  naik hampir linear. Waktu keyset tetap.
- **Gerbang 2:** Kalau mentee menyimpulkan "keyset lebih cepat karena
  ada index": minta ia menjalankan `OFFSET` dengan index yang sama dan menunjuk
  angka `rows=` yang berbeda.
