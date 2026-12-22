# K1. Dari gejala ke alat: peta keputusan satu halaman [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di insiden nyata kamu tidak diberi tahu masalahnya. Kamu diberi gejala.
  Keterampilan yang diuji bukan menghafal alat, melainkan memetakan gejala ke
  hipotesis, mengukur untuk membuktikannya, baru memilih alat. Satu gejala
  ("lambat") bisa punya empat penyebab berbeda, dan tiap penyebab punya alat yang
  salah bila dipakai untuk penyebab lain. Peta ini mengikat tiap gejala ke modul
  dan bukti yang membedakannya.
- **Mekanisme:** Pakai enam langkah, selalu berurutan. (1) **Klasifikasi:** apakah
  gejala merusak data (angka salah, dobel, negatif, melebihi stok) atau hanya
  lambat? Yang merusak data dikerjakan lebih dulu. (2) **Ukur:** `EXPLAIN (ANALYZE,
  BUFFERS)`, query pembanding, `pg_stat_*`, dua sesi, sebelum mengubah apa pun.
  (3) **Hipotesis:** satu kalimat yang bisa salah. (4) **Bukti:** satu perintah
  yang membedakan hipotesis ini dari tetangganya. (5) **Ubah satu hal.** (6)
  **Ukur lagi** dan bandingkan dengan langkah 2. Satu penyebab bisa menimbulkan
  banyak gejala, dan satu gejala bisa punya banyak penyebab, jadi jangan berhenti
  di perbaikan pertama yang membuat angka membaik.
- **Analogi:** Dokter di UGD. Ia tidak memberi obat sebelum mengukur tekanan darah
  dan suhu, dan ia mengurus yang mengancam nyawa lebih dulu daripada yang hanya
  mengganggu. Analogi ini berhenti di satu titik: pasien tidak bisa dibuat ulang
  dari nol, sedangkan database lab bisa. Kamu boleh membangun ulang lab untuk
  membuktikan perbaikanmu bisa diulang.
- **Salah kaprah umum:** (1) "Lambat berarti tambah index." Index hanya membantu
  bila predikatnya bisa memakainya, statistiknya benar, dan harga tulisnya layak.
  (2) "Perbaikan pertama yang membuat gejala hilang adalah akar masalahnya."
  Bisa saja gejala sembuh karena cache hangat. (3) "Satu insiden, satu penyebab."
  Insiden besar hampir selalu gabungan beberapa masalah kecil.
- **Pendalaman:** [S] Peta ini sengaja tidak lengkap. Tambahkan baris sendiri tiap
  kali menemukan gejala baru. [B] Memasang pemeriksaan otomatis (tes plan, tes
  konkurensi, tes constraint) agar gejala yang sama tertangkap sebelum produksi.

### Peta gejala ke alat

| Gejala | Hipotesis pertama | Bukti yang membedakan | Alat dan modul |
|---|---|---|---|
| Query lambat, `Seq Scan`, `Rows Removed by Filter` besar | Predikat tidak bisa memakai index | Kondisi muncul sebagai `Filter:`, bukan `Index Cond:` | Predikat sargable, composite (equality, lalu range atau sort), partial. 3-03, 3-04, 3-05 |
| `rows=` jauh dari `actual rows`, plan berubah setelah bulk load | Statistik basi | Bandingkan `rows`, `reltuples`, `last_analyze`, `reloptions` | `ANALYZE`, autovacuum. 3-03 K5 |
| Tulis melambat, index lebih besar dari tabel | Index berlebih, kembar, atau INVALID | `pg_stat_user_indexes`, `indisvalid`, `pg_indexes_size` | `DROP INDEX` terukur. 3-05 K5 dan K6 |
| Laporan tidak cocok, selisih sen, filter kehilangan baris | Tipe atau ejaan data | `\d`, `information_schema`, `GROUP BY` nilai | `NUMERIC`, `CHECK`, tipe waktu. 3-02 |
| Baris kembar | Tidak ada `UNIQUE` | `GROUP BY ... HAVING count(*) > 1` | `UNIQUE`, `ON CONFLICT`. 3-02, 3-07 K6 |
| Stok negatif, terjual lebih dari stok, tanpa error | Baca-hitung-tulis bersamaan | Banyak klien lalu cek invarian | Atomic `UPDATE`, `FOR UPDATE`, `version`, `CHECK`. 3-07 |
| Peringkat tidak sesuai saat nilai sama | Fungsi ranking | Bandingkan `ROW_NUMBER`, `RANK`, `DENSE_RANK` | Window. 3-06 K2 |
| Query rekursif tak selesai | Siklus di data | `statement_timeout` pendek, cari simpul jadi turunan dirinya | `CYCLE`, perbaiki data. 3-06 K4 |
| Sesi menggantung, lock timeout, deadlock | Sesi `idle in transaction` atau urutan lock | `pg_stat_activity`, `pg_locks` | Akhiri sesi setelah diperiksa, urutan lock. 3-07 K5 |

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tiga laporan masuk bersamaan: satu query lambat 300 ms padahal
  target 20 ms, satu stok yang negatif, dan satu total pencairan yang dobel.
  Urutan mana yang kamu kerjakan, dan apa bukti pertama yang kamu kumpulkan untuk
  masing-masing sebelum mengubah apa pun?
- **Pertanyaan varian:** Kamu menambah index dan query-nya tetap lambat. Sebutkan
  tiga hipotesis berbeda dan satu perintah yang membedakan tiap hipotesis.
- **Kriteria tuntas:** Yang merusak data (stok negatif, dobel) lebih dulu karena
  kerugiannya bertambah tiap menit, lambat belakangan. Bukti pertama: stok dengan
  query invarian dan dua sesi atau banyak klien; dobel dengan `GROUP BY ... HAVING
  count(*) > 1` dan `\d`; lambat dengan `EXPLAIN (ANALYZE, BUFFERS)`. Varian:
  predikat tidak sargable (`Filter:` bukan `Index Cond:`), statistik basi
  (`rows` jauh dari `actual rows`), index salah urutan atau tidak dipilih
  (planner memilih scan lain), atau query benar tapi datanya memang besar. Mengubah satu
  hal dan mengukur ulang.
- **Jawaban keliru yang lazim:** "Tambah index di semua kolom `WHERE`." Atau
  memperbaiki lalu langsung menyatakan selesai tanpa mengukur ulang.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Query "20 transaksi PENDING terbaru merchant 77"
  ditulis dengan `lower(status) = 'pending'` dan `ORDER BY created_at DESC LIMIT 20`.
  Tiga kemungkinan perbaikan: (a) hanya index `(merchant_id, created_at DESC)`,
  (b) hanya menulis `status = 'PENDING'`, (c) keduanya. Mana yang menolong, dan
  perkirakan node scan serta kira-kira berapa kali lebih cepat?
- **Perintah:** (di `~/labs/db`, database `idplab`, `transactions` hanya punya primary key)
  ```
  cd ~/labs/db
  pl() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
  pl -At -c "SELECT count(*) FROM transactions" -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"
  cat > sql/k1_lama.sql <<'EOF'
  EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
  SELECT id, amount FROM transactions
  WHERE merchant_id = 77 AND lower(status) = 'pending'
  ORDER BY created_at DESC LIMIT 20;
  EOF
  sed "s/lower(status) = 'pending'/status = 'PENDING'/" sql/k1_lama.sql > sql/k1_baru.sql
  echo "== 0 awal"; pl -f /sql/k1_lama.sql | grep -E "Scan|Sort Method|Filter|Rows Removed|Execution"
  echo "== 1 hanya tulis ulang"; pl -f /sql/k1_baru.sql | grep -E "Scan|Sort Method|Filter|Rows Removed|Execution"
  pl -c "CREATE INDEX idx_k1 ON transactions (merchant_id, created_at DESC)"
  echo "== 2 hanya index"; pl -f /sql/k1_lama.sql | grep -E "Scan|Sort Method|Filter|Rows Removed|Execution"
  echo "== 3 keduanya"; pl -f /sql/k1_baru.sql | grep -E "Scan|Sort Method|Filter|Rows Removed|Execution"
  pl -c "DROP INDEX idx_k1"
  pl -At -c "SELECT indexname FROM pg_indexes WHERE tablename = 'transactions'"
  ```
- **Hasil diharapkan:** Awal: `2000000`, lalu `transactions_pkey`. Langkah 0 dan 1:
  `Parallel Seq Scan on transactions`, `Rows Removed by Filter` kurang lebih 666 ribu
  per worker, `top-N heapsort`, kurang lebih 30 sampai 70 ms. Menulis ulang saja tidak
  mengubah node (tetap `Seq Scan`): tidak ada index untuk dipakai. Langkah 2 (hanya
  index): `Bitmap Heap Scan` dengan `Filter: (lower(...) = 'pending')`, `Rows
  Removed by Filter: 3702`, tetap ada `Sort`, kurang lebih 5 ms. Langkah 3 (keduanya):
  `Index Scan using idx_k1` **tanpa `Sort`**, `Rows Removed by Filter: 309`, kurang
  lebih 1 ms. `DROP INDEX` lalu hanya `transactions_pkey` tersisa. Angka ms mentee berbeda.
- **Gerbang 2:** Kenapa index saja belum cukup di langkah 2? Karena `lower(status)`
  menghalangi planner mengandalkan urutan index dan berhenti setelah 20 baris:
  ia tetap mengambil semua baris merchant 77 lalu mengurutkan. Mentee yang menjawab
  "indexnya salah" belum membaca plan. Dua masalah, dua perbaikan, dan hanya
  gabungannya yang menghilangkan `Sort`. Itu sebabnya satu perbaikan tidak berarti selesai.
