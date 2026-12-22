# Break-it

Hanya di lab (`~/labs/db`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil. Fungsi `pc` dan
`flash` (lab langkah 2), skrip `sql/fs_*.pgb` (lab langkah 6), dan `sql/transfer_lama.sql`
serta `sql/transfer.sql` (K5) harus ada. Jangan beri tahu mentee isi sabotase sebelum
dia mencoba mendiagnosis. Kedua skenario hanya menyentuh database `idpconc`.

## Skenario 1: Terjual 2.000 dari 500, tidak pernah terjadi di staging
- **Prasyarat:** tugas mandiri lolos review hasil, database `healthy`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  pc -f /sql/konkuren.sql
  echo "== staging: satu pengguna"
  docker compose exec -T db pgbench -U idp -d idpconc -n -c 1 -t 600 -f /sql/fs_salah.pgb | grep "actually"
  pc -At -c "SELECT 'kuota=' || available_quota FROM event_ticket_tiers WHERE id = 2" -c "SELECT 'terjual=' || coalesce(sum(qty), 0) FROM ticket_orders WHERE tier_id = 2"
  pc -f /sql/konkuren.sql
  echo "== produksi: 50 pembeli bersamaan"
  docker compose exec -T db pgbench -U idp -d idpconc -n -c 50 -j 4 -t 40 -f /sql/fs_salah.pgb | grep "actually"
  pc -At -c "SELECT 'kuota=' || available_quota FROM event_ticket_tiers WHERE id = 2" -c "SELECT 'terjual=' || coalesce(sum(qty), 0) FROM ticket_orders WHERE tier_id = 2"
  ```
  Beri tahu mentee: "Endpoint pembelian kami kadang menjual lebih dari stok. Di
  staging tes jual-habis selalu hijau. Di produksi, flash sale 500 tiket dilaporkan
  terjual jauh lebih banyak, tanpa satu pun error di log. Cari penyebabnya dan
  perbaiki, tanpa mengubah jumlah stok."
- **Gejala:** Staging (satu klien): `600/600` transaksi, `kuota=0`, `terjual=500`:
  sempurna. Produksi (50 klien): `2000/2000`, **`terjual` jauh di atas 500** (di mesin
  referensi 2000) dan `kuota` tidak nol (kurang lebih 440), angkanya berbeda tiap
  run. Tidak ada satu error pun. Kuota + terjual tidak sama dengan 500.
- **Petunjuk 1 (penuntun):** Apa yang beda antara satu klien dan 50 klien? Baca
  `fs_salah.pgb` baris demi baris: berapa perintah SQL, dan ada berapa transaksi?
- **Petunjuk 2 (arah):** Dua klien membaca `q` yang sama. Apa yang masing-masing tulis?
  Siapa yang menjamin `q` masih benar saat kamu `UPDATE`?
- **Akar masalah:** Pola baca-hitung-tulis di aplikasi: `SELECT` kuota, lalu `UPDATE ... SET
  available_quota = :q - 1`. Banyak klien membaca nilai yang sama sebelum ada yang menulis,
  lalu masing-masing menjual dan menimpa kuota dengan nilai usang (lost update). Satu
  klien tidak punya pesaing, jadi tes staging tidak pernah menjalankan jendela balapan itu.
- **Perbaikan benar:** Hapus jarak baca dan tulis: `fs_atomic.pgb` (satu `UPDATE ...
  WHERE available_quota >= 1` dalam satu perintah) atau `fs_lock.pgb` (`SELECT ... FOR
  UPDATE`). Buktikan tiga kali dengan 50 klien:
  ```
  for i in 1 2 3; do
    pc -f /sql/konkuren.sql
    docker compose exec -T db pgbench -U idp -d idpconc -n -c 50 -j 4 -t 40 -f /sql/fs_atomic.pgb | grep "actually"
    pc -At -c "SELECT 'kuota=' || available_quota FROM event_ticket_tiers WHERE id = 2" -c "SELECT 'terjual=' || coalesce(sum(qty), 0) FROM ticket_orders WHERE tier_id = 2"
  done
  ```
  Tiap kali: `kuota=0`, `terjual=500`. Jangan memperbaikinya dengan `sleep` atau retry
  acak (hanya menggeser waktu bentrok), dan jangan memperbesar stok (menutupi gejala:
  yang terjual tetap lebih banyak dari yang dicatat).
- **Pemulihan lab:** `pc -f /sql/konkuren.sql`, jalankan `flash beli_fix 1`, lalu
  `pc -c "ALTER TABLE event_ticket_tiers ADD CONSTRAINT quota_tidak_negatif CHECK
  (available_quota >= 0)"`. Review hasil harus lolos lagi.
- **Pertanyaan pencegahan:** "Bagaimana kamu membuat tes otomatis yang menangkap bug ini
  sebelum produksi?" (Tes konkurensi: banyak thread atau klien serentak, lalu periksa
  invarian kuota + terjual = stok, bukan satu pembeli per tes.)

## Skenario 2: Transfer sesekali gagal "deadlock detected"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/db
  dua() { # $1 = berkas skrip; transfer 1->2 (100) dan 2->1 (30) bersamaan
    pc -f /sql/konkuren.sql
    pc -v VERBOSITY=verbose -v dari=1 -v ke=2 -v jumlah=100 -v jeda=1 -f /sql/$1.sql 2>&1 | grep -v -e LOCATION -e HINT -e CONTEXT -e '^DETAIL' -e 'Process' | sed 's/^/[T1] /' &
    sleep 0.3
    pc -v VERBOSITY=verbose -v dari=2 -v ke=1 -v jumlah=30 -v jeda=1 -f /sql/$1.sql 2>&1 | sed 's/^/[T2] /'
    wait; pc -At -c "SELECT 'saldo ' || id || '=' || balance FROM accounts ORDER BY id"
  }
  dua transfer_lama
  ```
  Beri tahu mentee: "Dua transfer yang berlawanan arah kadang bentrok. Pelanggan
  melihat error, uangnya tidak berpindah, dan tim support curiga bug perhitungan. Di
  tes unit tidak pernah muncul. Perbaiki penyebabnya."
- **Gejala:** Tepat satu transfer gagal: `ERROR:  40P01: deadlock detected`. Di
  referensi T1 gagal dan saldo `1=1030.00`, `2=970.00`: hanya transfer 2 ke 1 yang
  berlaku (T1 dan T2 bisa tertukar di mesin mentee). Muncul kurang lebih dua detik setelah
  transfer mulai (jeda satu detik, lalu satu detik menunggu detektor).
- **Petunjuk 1 (penuntun):** Lihat `DETAIL` di log: siapa menunggu transaksi siapa?
  Baris mana yang dikunci lebih dulu oleh tiap transfer?
- **Petunjuk 2 (arah):** Transfer 1 ke 2 mengunci baris 1 lalu 2. Transfer 2 ke 1?
  Apa yang harus sama di kedua jalur supaya siklus tunggu tidak mungkin ada?
- **Akar masalah:** Dua transaksi mengunci baris yang sama dalam urutan **berbeda**
  (urutan mengikuti arah transfer), jadi bisa saling menunggu. Detektor deadlock
  membatalkan salah satu.
- **Perbaikan benar:** Kunci kedua baris dalam urutan id di awal transaksi, apa pun arah
  transfer: `transfer.sql` (K5) memakai `SELECT ... WHERE id IN (...) ORDER BY id FOR
  UPDATE`. Buktikan:
  ```
  dua transfer
  ```
  Kedua `SELESAI`, `saldo 1=930.00`, `saldo 2=1070.00`. Uji juga **perbaikan yang
  salah** untuk melihat bedanya:
  ```
  (echo "SET deadlock_timeout = '3s';"; cat sql/transfer_lama.sql) > sql/transfer_lambat.sql
  t0=$(date +%s); dua transfer_lambat; echo "lama: $(( $(date +%s) - t0 )) detik"
  ```
  Deadlock **tetap terjadi**, hanya terdeteksi lebih lambat (kurang lebih dua detik lebih
  lama dari bawaan). Menaikkan `deadlock_timeout` memperlama penderitaan, bukan menghapus siklus.
  Retry di aplikasi untuk `40P01` boleh sebagai jaring pengaman tambahan, tetapi bukan
  pengganti urutan lock yang benar.
- **Pemulihan lab:** `rm -f sql/transfer_lambat.sql`, lalu pulihkan keadaan lab seperti
  skenario 1: `pc -f /sql/konkuren.sql`, `flash beli_fix 1`, dan tambahkan lagi
  constraint `quota_tidak_negatif`.
- **Pertanyaan pencegahan:** "Bagaimana aturan urutan lock dijaga di tim, ketika
  transaksi baru ditulis oleh orang berbeda?" (Satu fungsi bersama yang mengunci, review
  kode, dan tes konkurensi dua arah.)
