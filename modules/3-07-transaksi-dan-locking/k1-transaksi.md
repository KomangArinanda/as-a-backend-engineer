# K1. Transaksi dan ACID secara praktis [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Transaksi** adalah sekumpulan perintah yang diperlakukan sebagai satu
  kesatuan: semuanya berhasil, atau tidak ada yang berlaku. Transfer saldo butuh dua
  `UPDATE` (kurangi pengirim, tambah penerima). Kalau yang kedua gagal, yang pertama
  harus dibatalkan, kalau tidak uang hilang. Itulah **atomicity**, huruf A di **ACID**.
  Tiga huruf lain, secara praktis: **C**onsistency (constraint seperti `CHECK` dan `FK`
  menolak keadaan yang melanggar aturan), **I**solation (sesi lain tidak melihat
  setengah jalan pekerjaanmu, K4), **D**urability (setelah `COMMIT` berhasil, data
  bertahan walau server mati sesudahnya).
- **Mekanisme:** `BEGIN` membuka transaksi, `COMMIT` mengesahkan, `ROLLBACK`
  membatalkan. Tanpa `BEGIN`, PostgreSQL memakai **autocommit**: tiap perintah adalah
  transaksinya sendiri dan langsung disahkan. Itu berarti dua `UPDATE` berurutan tanpa
  `BEGIN` **bukan** satu kesatuan. Kalau terjadi error di dalam transaksi, transaksi
  masuk status **aborted**: semua perintah berikutnya ditolak dengan `current
  transaction is aborted, commands ignored until end of transaction block`, dan
  `COMMIT` hanya mencetak `ROLLBACK`. PostgreSQL tidak membiarkan kamu melanjutkan di
  atas setengah pekerjaan. `SAVEPOINT nama` menandai titik di dalam transaksi, dan
  `ROLLBACK TO nama` membatalkan hanya sampai titik itu sambil menjaga transaksinya
  tetap hidup. Perubahan yang belum di-`COMMIT` tidak terlihat oleh sesi lain, dan
  kalau sesimu putus sebelum `COMMIT`, perubahannya hilang. Pekerjaan yang butuh
  "semua atau tidak sama sekali" di aplikasi (mis. `@Transactional` di Track 4)
  hanya membungkus `BEGIN` dan `COMMIT` ini.
- **Analogi:** Transaksi seperti formulir transfer di teller bank: kamu mengisi semua
  barisnya, lalu teller menstempelnya sekali. Formulir yang belum distempel tidak
  dihitung. Analogi ini berhenti di satu titik: teller bank bekerja satu per satu,
  sedangkan database melayani banyak formulir bersamaan (K2).
- **Salah kaprah umum:** (1) "Dua `UPDATE` berurutan itu otomatis satu transaksi."
  Tanpa `BEGIN`, tiap perintah di-commit sendiri. (2) "Kalau satu perintah error,
  perintah lain tetap jalan." Di dalam `BEGIN`, sisanya ditolak sampai `ROLLBACK`.
  (3) "`ROLLBACK` memutar balik semua yang pernah terjadi." Hanya yang belum
  di-commit di transaksi itu.
- **Pendalaman:** [S] `BEGIN` dengan opsi (`READ ONLY`, isolation level) dan
  `SET LOCAL`. [B] Durability bergantung pengaturan seperti `synchronous_commit`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi mentransfer 300 dari Ayu ke Budi dengan dua `UPDATE`,
  tanpa `BEGIN`. `UPDATE` pertama berhasil, lalu proses mati sebelum yang kedua. Apa
  keadaan data, dan apa perbaikannya? Apa yang terjadi kalau `UPDATE` kedua yang error
  di dalam `BEGIN ... COMMIT`?
- **Pertanyaan varian:** Dalam satu transaksi ada 50 `INSERT` dan satu bagian opsional
  yang kadang gagal. Bagaimana kamu menjaga 50 `INSERT` tetap tersimpan kalau bagian
  opsional itu gagal, tanpa memecah menjadi dua transaksi?
- **Kriteria tuntas:** Autocommit membuat `UPDATE` pertama sudah permanen: uang Ayu
  berkurang, Budi tidak bertambah. Perbaikan: bungkus keduanya dengan `BEGIN ...
  COMMIT`. Kalau yang kedua error di dalam transaksi, seluruhnya aborted dan `COMMIT`
  berubah jadi `ROLLBACK`: tidak ada perubahan. Varian: `SAVEPOINT` sebelum bagian
  opsional, `ROLLBACK TO` kalau gagal, lalu `COMMIT` tetap menyimpan 50 `INSERT`.
- **Jawaban keliru yang lazim:** "Tangkap error-nya lalu lanjutkan perintah berikut."
  (Transaksi sudah aborted tanpa `ROLLBACK TO`.) "Cukup cek hasil `UPDATE` pertama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah transaksi yang `UPDATE` keduanya error,
  berapa saldo Ayu? Apa yang dicetak `COMMIT` pada transaksi aborted? Kalau error
  terjadi tanpa `BEGIN`, saldo yang sudah di-`UPDATE` berubah atau tidak? Dan apa yang
  dilihat sesi lain saat kamu belum `COMMIT`?
- **Perintah:** (di `~/labs/db`, setelah Persiapan di `index.md`)
  ```
  cd ~/labs/db
  pc -f /sql/konkuren.sql
  pc -c "ALTER TABLE accounts ADD CONSTRAINT saldo_tidak_negatif CHECK (balance >= 0)"
  pc -v ON_ERROR_STOP=0 <<'SQL'
  \echo '--- 1 atomicity: error di tengah transaksi'
  BEGIN;
  UPDATE accounts SET balance = balance - 300 WHERE id = 1;
  UPDATE accounts SET balance = balance + 300 WHERE id = 2 AND 1/0 = 1;
  SELECT 'masih bisa lanjut?' AS tanya;
  COMMIT;
  SELECT id, balance FROM accounts ORDER BY id;
  \echo '--- 2 autocommit: tanpa BEGIN, perubahan pertama sudah permanen'
  UPDATE accounts SET balance = balance - 100 WHERE id = 1;
  SELECT 1/0;
  SELECT id, balance FROM accounts ORDER BY id;
  \echo '--- 3 savepoint'
  BEGIN;
  UPDATE accounts SET balance = balance + 100 WHERE id = 1;
  SAVEPOINT opsional;
  SELECT 1/0;
  ROLLBACK TO opsional;
  UPDATE accounts SET balance = balance + 50 WHERE id = 2;
  COMMIT;
  SELECT id, balance FROM accounts ORDER BY id;
  \echo '--- 4 consistency: CHECK menolak saldo negatif, seluruh transaksi batal'
  BEGIN;
  UPDATE accounts SET balance = balance + 900 WHERE id = 2;
  UPDATE accounts SET balance = balance - 2000 WHERE id = 1;
  COMMIT;
  SELECT id, balance FROM accounts ORDER BY id;
  SQL
  ```
  Lalu lihat isolation dengan dua sesi. Terminal T1 (tahan transaksi terbuka):
  ```
  docker compose exec db psql -U idp -d idpconc
  BEGIN;
  UPDATE accounts SET balance = balance - 500 WHERE id = 1;
  SELECT balance FROM accounts WHERE id = 1;
  ```
  Terminal T2 (jangan tutup T1):
  ```
  docker compose exec db psql -U idp -d idpconc -At -c "SELECT balance FROM accounts WHERE id = 1"
  ```
  Kembali ke T1: `ROLLBACK;` lalu `\q`. Versi satu terminal untuk diulang:
  ```
  ( printf "BEGIN;\nUPDATE accounts SET balance = balance - 500 WHERE id = 1;\n"; sleep 3 ) | pc &
  sleep 1; pc -At -c "SELECT balance FROM accounts WHERE id = 1"; wait
  pc -At -c "SELECT balance FROM accounts WHERE id = 1"
  ```
- **Hasil diharapkan:** Bagian 1: `ERROR:  division by zero`, lalu `ERROR:  current
  transaction is aborted, commands ignored until end of transaction block` untuk
  `SELECT` dan hasilnya tidak tercetak. Saldo 1000.00 dan 1000.00: tidak ada yang
  berubah. Bagian 2: saldo Ayu 900.00, Budi 1000.00 (perubahan sebelum error tetap
  ada). Bagian 3: Ayu 1000.00, Budi 1050.00: `UPDATE` setelah savepoint tetap
  tersimpan, `SELECT 1/0` tidak. Bagian 4: `ERROR:  new row for relation "accounts"
  violates check constraint "saldo_tidak_negatif"` dan saldo tetap 1000.00 dan
  1050.00: tambahan 900 untuk Budi ikut batal. Di T2 saldo Ayu tetap `1000.00`
  walau T1 sudah menunjukkan 500 di dalam transaksinya. Versi satu terminal:
  `1000.00`, lalu `1000.00` (sesi yang putus tanpa `COMMIT` tidak meninggalkan apa-apa).
- **Gerbang 2:** Kalau mentee menyangka bagian 2 ikut dibatalkan: minta ia mencari
  `BEGIN` di bagian itu, dan jelaskan arti autocommit.
