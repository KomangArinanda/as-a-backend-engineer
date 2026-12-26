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

## Contoh di halaman (domain lain, bukan soal checkpoint)
Halaman `pages/k1-peta-keputusan.html` sengaja tidak memuat peta di atas, karena
peta itu memberi arah diagnosis tiket. Jangan tampilkan peta selama tugas mandiri.
- Seminar: `hadir / total * 100` dengan bilangan bulat memberi 0 untuk 3 dari 4,
  tetapi benar untuk 0 dari 4 dan 4 dari 4. `100 * hadir / total` memberi 75.
- Klinik: `id NOT IN (SELECT pasien_id ...)` menjadi kosong begitu ada satu
  `pasien_id` yang `NULL`. `NOT EXISTS` tetap memberi pasien yang belum konfirmasi.
- TODO(verify): tampilan halaman di lebar 375px, mode terang dan gelap, kuis,
  diagram per langkah, dan Pip (belum dibuka di browser).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi parkir punya dua masalah data. Impor kemarin salah
  mengisi 500 baris tarif, dan impornya sudah berhenti. Selain itu, sampai
  sekarang tiap beberapa menit muncul satu tiket keluar dengan jam yang salah.
  Mana yang kamu tangani dulu, dan apa yang ingin kamu ketahui sebelum memutuskan?
- **Pertanyaan varian:** Aplikasi perpustakaan salah menghitung denda selama
  seminggu. Rumusnya sudah kamu perbaiki dan hasilnya sudah kamu uji di beberapa
  keadaan. Apa yang belum beres?
- **Kriteria tuntas:** Pertanyaan pertama: keduanya merusak data, jadi "data dulu"
  saja belum cukup. Menimbang apakah kerusakan masih bertambah (tahan sumbernya
  dulu) dan apakah data yang salah sudah atau akan segera dipakai (misal tagihan),
  lalu menyebut apa yang dicek untuk tahu. Urutan mana pun boleh bila alasannya
  dari dua hal itu. Varian: akibat yang sudah terlanjur terjadi. Mencari denda
  mana yang salah dan siapa yang sudah membayar atau menerima tagihan, mengoreksi
  dengan jejak (bukan menimpa diam-diam), memberi tahu pihak terdampak, lalu
  memeriksa hasil koreksinya.
- **Jawaban keliru yang lazim:** "Yang barisnya paling banyak dulu." Atau "Kodenya
  sudah benar, jadi selesai."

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
