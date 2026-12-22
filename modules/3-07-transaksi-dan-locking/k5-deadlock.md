# K5. Deadlock, urutan lock, dan transaksi yang menahan lock [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Deadlock** terjadi saat dua transaksi saling menunggu: A memegang baris 1
  dan menunggu baris 2, B memegang baris 2 dan menunggu baris 1. Tidak ada yang bisa
  maju selamanya. PostgreSQL mendeteksinya, membatalkan salah satu dengan error
  `40P01` (`deadlock detected`), dan membiarkan yang lain lanjut. Kasus klasik:
  dua transfer saling berlawanan arah (1 ke 2, dan 2 ke 1) yang masing-masing mengurangi
  pengirim lebih dulu. Deadlock tidak muncul di tes satu pengguna, dan di produksi
  muncul acak, karena butuh dua transaksi pada baris yang sama dengan waktu yang tepat.
- **Mekanisme:** Pencegahan utama: **urutan lock yang konsisten**. Kalau semua transaksi
  mengunci baris dalam urutan yang sama (mis. id terkecil dulu), siklus tunggu tidak
  mungkin terbentuk. Caranya: `SELECT id FROM accounts WHERE id IN (a, b) ORDER BY id FOR
  UPDATE` sebelum mengubah apa pun. Detektor bekerja setelah sesi menunggu lebih dari
  `deadlock_timeout` (bawaan 1 detik): menaikkannya hanya membuat kedua transaksi
  menunggu lebih lama sebelum salah satu dibatalkan, bukan menghapus penyebabnya.
  Aplikasi tetap perlu siap mengulang transaksi yang kena `40P01` (seperti `40001` di
  K4), tetapi itu jaring pengaman, bukan perbaikan. Masalah serupa yang lebih sering:
  **transaksi yang terlalu lama**. Sesi yang menjalankan `BEGIN` + `UPDATE` lalu diam
  (aplikasi menunggu layanan luar, atau lupa `COMMIT`) berstatus `idle in transaction` dan
  **menahan lock barisnya**; semua yang menyentuh baris itu antre di belakangnya. Alat
  diagnosis: `pg_stat_activity` (kolom `state`, `wait_event_type`, `wait_event`, dan
  fungsi `pg_blocking_pids(pid)` yang menyebut siapa yang memblokir) dan `pg_locks`.
  Kunci baris disimpan di baris itu sendiri, jadi di `pg_locks` yang tampak adalah
  menunggu `transactionid` milik pemegang. Obat: transaksi pendek, tanpa memanggil layanan
  luar di tengah, plus `idle_in_transaction_session_timeout` dan `lock_timeout` sebagai
  pagar. Menutup sesi yang memblokir dengan `pg_terminate_backend(pid)` adalah obat
  darurat, bukan perbaikan.
- **Analogi:** Dua mobil di jalan sempit dari arah berlawanan, masing-masing menunggu
  yang lain mundur. Aturan "semua mobil masuk dari ujung timur" menghapus masalahnya.
  Analogi berhenti di satu titik: polisi (detektor) memaksa satu mobil mundur, dan di
  database mobil itu otomatis "dihapus" (`ROLLBACK`).
- **Salah kaprah umum:** (1) "Deadlock berarti database rusak atau kurang resource." Itu
  bug urutan di aplikasi. (2) "Naikkan `deadlock_timeout`." Itu hanya memperlama.
  (3) "`idle in transaction` itu tidak berbahaya karena tidak melakukan apa-apa." Ia
  tetap memegang lock dan menghambat pembersihan data lama.
- **Pendalaman:** [S] `log_lock_waits` dan `deadlock` di log server. [B] Advisory lock
  untuk menserialkan pekerjaan yang bukan baris.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua transfer berjalan: 1 ke 2 dan 2 ke 1, masing-masing `UPDATE`
  pengirim lalu penerima. Gambarkan siapa memegang dan menunggu apa. Apa perbaikan
  kodenya, dan kenapa menaikkan `deadlock_timeout` bukan perbaikan?
- **Pertanyaan varian:** Pengguna melapor "aplikasi macet hanya untuk akun tertentu",
  tidak ada error. Dengan dua query, bagaimana kamu menemukan siapa yang menahan lock dan
  apa yang sedang ia lakukan?
- **Kriteria tuntas:** T1 memegang baris 1 menunggu 2, T2 memegang 2 menunggu 1: siklus.
  Perbaikan: kunci baris dalam urutan id yang sama di kedua jalur (urutkan id lalu
  `FOR UPDATE`) sebelum mengubah. `deadlock_timeout` hanya menentukan berapa lama
  menunggu sebelum salah satu dibatalkan. Varian: `pg_stat_activity` dengan
  `pg_blocking_pids(pid)` menunjukkan yang menunggu dan pemblokirnya, lalu cari baris
  pemblokir: `state = 'idle in transaction'` dan kolom `query` berisi perintah
  terakhirnya. Obat jangka panjang: transaksi pendek dan
  `idle_in_transaction_session_timeout`.
- **Jawaban keliru yang lazim:** "Bungkus dengan `try/catch` dan abaikan." "Tambahkan
  `Thread.sleep` di salah satu transfer." "Restart database."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Transfer 1 ke 2 (100) dan 2 ke 1 (30) dimulai
  hampir bersamaan, dengan jeda 1 detik di tengah. Kira-kira berapa detik sebelum salah
  satu gagal? Berapa saldo akhir kalau yang dibatalkan hanya satu? Dan setelah perbaikan
  urutan lock, apa yang berubah?
- **Perintah:** (di `~/labs/db`)
  ```
  cd ~/labs/db
  cat > sql/transfer_lama.sql <<'EOF'
  -- Transfer: kurangi pengirim, lalu tambah penerima. Variabel: dari, ke, jumlah, jeda.
  BEGIN;
  UPDATE accounts SET balance = balance - :jumlah WHERE id = :dari;
  SELECT pg_sleep(:jeda) \g /dev/null
  UPDATE accounts SET balance = balance + :jumlah WHERE id = :ke;
  COMMIT;
  \echo transfer :dari -> :ke sebesar :jumlah SELESAI
  EOF
  cat > sql/transfer.sql <<'EOF'
  -- Transfer yang aman: kunci kedua baris dalam urutan id, baru ubah.
  BEGIN;
  SELECT id FROM accounts WHERE id IN (:dari, :ke) ORDER BY id FOR UPDATE \g /dev/null
  UPDATE accounts SET balance = balance - :jumlah WHERE id = :dari;
  SELECT pg_sleep(:jeda) \g /dev/null
  UPDATE accounts SET balance = balance + :jumlah WHERE id = :ke;
  COMMIT;
  \echo transfer :dari -> :ke sebesar :jumlah SELESAI
  EOF
  dua() { # $1 = berkas skrip; transfer 1->2 (100) dan 2->1 (30) bersamaan
    pc -f /sql/konkuren.sql
    pc -v VERBOSITY=verbose -v dari=1 -v ke=2 -v jumlah=100 -v jeda=1 -f /sql/$1.sql 2>&1 | grep -v -e LOCATION -e HINT -e CONTEXT -e '^DETAIL' -e 'Process' | sed 's/^/[T1] /' &
    sleep 0.3
    pc -v VERBOSITY=verbose -v dari=2 -v ke=1 -v jumlah=30 -v jeda=1 -f /sql/$1.sql 2>&1 | sed 's/^/[T2] /'
    wait; pc -At -c "SELECT 'saldo ' || id || '=' || balance FROM accounts ORDER BY id"
  }
  echo "=== urutan lama"; dua transfer_lama
  echo "=== urutan lock konsisten"; dua transfer
  ```
  Lalu diagnosis: satu sesi menahan transaksi terbuka, satu sesi lain antre:
  ```
  pc -f /sql/konkuren.sql
  ( printf "BEGIN;\nUPDATE accounts SET balance = balance + 1 WHERE id = 1;\n"; sleep 6 ) | pc &
  sleep 1
  pc -c "SELECT pid, state, wait_event_type, wait_event, left(query, 45) AS query FROM pg_stat_activity WHERE datname = 'idpconc' AND state LIKE 'idle in%'"
  pc -v ON_ERROR_STOP=0 -c "SET lock_timeout = '3s'" -c "UPDATE accounts SET balance = 0 WHERE id = 1" &
  sleep 1.5
  pc -c "SELECT pid, state, wait_event_type, wait_event, pg_blocking_pids(pid) AS diblokir_oleh FROM pg_stat_activity WHERE datname = 'idpconc' AND pid <> pg_backend_pid() ORDER BY pid"
  pc -c "SELECT locktype, mode, granted FROM pg_locks l JOIN pg_stat_activity a USING (pid) WHERE a.datname = 'idpconc' AND locktype = 'transactionid' ORDER BY granted DESC, mode"
  wait
  ( printf "SET idle_in_transaction_session_timeout = '1s';\nBEGIN;\nSELECT 1;\n"; sleep 3; echo "SELECT 2;" ) | pc -v ON_ERROR_STOP=0 2>&1 | grep FATAL
  ```
- **Hasil diharapkan:** Urutan lama: setelah kurang lebih satu detik menunggu, tepat
  satu transfer gagal: `ERROR:  40P01: deadlock detected`, yang lain `SELESAI`. Di
  percobaan referensi, T1 (yang mulai lebih dulu) selalu jadi korban, jadi `[T2] transfer
  2 -> 1 sebesar 30 SELESAI` dan saldo `1=1030.00`, `2=970.00` (hanya transfer yang
  selesai berlaku). Mentee boleh melihat T1 dan T2 tertukar: yang pasti tepat satu
  korban dan saldo konsisten. Urutan konsisten: kedua `SELESAI`, saldo `1=930.00`, `2=1070.00`.
  Diagnosis: sesi pertama berstatus `idle in transaction` dengan `wait_event` `ClientRead` dan
  `query` terakhirnya `UPDATE accounts ...`. Sesi kedua `active`, `wait_event_type`
  `Lock`, `wait_event` `transactionid`, dan `diblokir_oleh` berisi pid sesi pertama. Di
  `pg_locks` ada satu `ShareLock` dengan `granted` `f` (yang menunggu transaksi pemegang)
  dan dua `ExclusiveLock` dengan `granted` `t` (satu per transaksi). Sesi kedua berakhir dengan `canceling statement due to lock
  timeout`. Terakhir: `FATAL:  terminating connection due to idle-in-transaction timeout`.
- **Gerbang 2:** Kalau mentee menyebut `deadlock_timeout` sebagai perbaikan: minta ia
  menjelaskan apa yang berubah pada siklus tunggu, bukan pada waktunya.
