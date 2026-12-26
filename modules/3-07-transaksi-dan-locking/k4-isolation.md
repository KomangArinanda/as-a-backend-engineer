# K4. Isolation level dan anomali yang benar-benar muncul [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Isolation level** menjawab satu pertanyaan: transaksi saya boleh melihat
  perubahan transaksi lain yang di-commit **di tengah jalan** atau tidak? Makin ketat
  levelnya, makin sedikit kejutan, tetapi makin sering database menolak transaksimu dan
  menyuruh mengulang. Tiga level yang berarti di PostgreSQL: **Read Committed** (bawaan),
  **Repeatable Read**, dan **Serializable**. Tabel di buku teks berasal dari standar
  SQL. PostgreSQL berbeda dari standar, jadi **buktikan sendiri**, jangan hafalkan.
- **Mekanisme:** Anomali yang dicoba di sini. **Non-repeatable read:** membaca baris yang
  sama dua kali dalam satu transaksi dan nilainya berubah. **Phantom:** menghitung baris
  dua kali dan jumlahnya berubah karena ada baris baru. **UPDATE bersamaan pada baris
  yang sama:** apa yang terjadi saat kamu mengubah baris yang sudah diubah dan di-commit
  orang lain setelah transaksimu mulai. **Write skew:** dua transaksi membaca keadaan yang
  sama, masing-masing mengubah baris **berbeda** berdasarkan bacaan itu, dan gabungannya
  melanggar aturan (dua dokter jaga sama-sama izin pulang karena "masih ada satu lagi").
  Hasil yang kamu lihat di lab (pada versi referensi): **Read Committed**: tiap perintah
  melihat data terbaru yang sudah di-commit, jadi non-repeatable read dan phantom terjadi;
  `UPDATE` relatif menunggu lalu menghitung ulang (tidak ada lost update di level
  database); write skew terjadi. **Repeatable Read:** transaksi memakai satu **snapshot**
  yang dibuat saat perintah pertamanya (bukan saat `BEGIN`), jadi non-repeatable read
  **dan phantom tidak terjadi** (lebih ketat dari standar); `UPDATE` pada baris yang
  sudah berubah gagal dengan error `40001`; write skew **masih terjadi**. **Serializable:**
  seperti Repeatable Read, tetapi PostgreSQL juga melacak ketergantungan baca-tulis dan
  membatalkan salah satu transaksi yang bisa menghasilkan hasil yang tidak mungkin
  muncul kalau dijalankan satu per satu: write skew ditolak dengan `40001`. `Read
  Uncommitted` diterima tetapi berperilaku sebagai Read Committed: PostgreSQL tidak
  pernah menampilkan dirty read. Aturan wajib untuk level ketat: error `40001`
  (`serialization_failure`) bukan bug, melainkan permintaan **ulangi seluruh transaksi
  dari `BEGIN`**. Aplikasi tanpa retry di level ini akan menghasilkan error acak. Level
  lebih ketat juga bukan pengganti lock: itu cara lain menerima biaya.
- **Analogi:** Read Committed seperti membaca koran terbaru tiap kali membalik halaman.
  Repeatable Read seperti memegang satu edisi koran dari awal sampai akhir. Serializable
  seperti dua orang yang bergantian memakai satu meja kerja: kalau hasil kerja bersama
  tidak mungkin terjadi bergantian, satu orang diminta mengulang. Analogi berhenti di
  satu titik: koran tidak mengubah isinya karena kamu membacanya, transaksi bisa
  menolak sesamanya.
- **Salah kaprah umum:** (1) "Repeatable Read masih punya phantom." Itu di standar. Di
  PostgreSQL tidak (buktikan di lab). (2) "Level lebih tinggi menghapus kebutuhan
  desain lock." Kamu tetap harus mengulang saat `40001`. (3) "Serializable memperlambat
  semua query." Biayanya ada di pelacakan dan transaksi yang dibatalkan, bukan di
  `SELECT` biasa.
- **Pendalaman:** [S] `SET TRANSACTION ISOLATION LEVEL` dan `default_transaction_isolation`.
  [B] Serializable read-only deferrable, dan kapan `SELECT FOR UPDATE` mengubah
  hasilnya di Repeatable Read.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Ayu punya dua dompet masing-masing 100, aturannya total tidak boleh
  negatif. Dua transaksi Repeatable Read berjalan bersamaan: tiap transaksi menjumlah
  kedua dompet, kalau total minimal 150 lalu mengurangi 150 dari dompet yang berbeda.
  Berapa total akhirnya, kenapa tidak ada error, dan dua perbaikan apa yang bisa dipakai?
- **Pertanyaan varian:** Sebuah transaksi membaca saldo, memanggil layanan pengirim SMS
  "penarikan diproses", lalu `UPDATE`. Levelnya Serializable dengan retry otomatis.
  Apa yang bisa dialami pengguna, dan apa yang kamu ubah?
- **Kriteria tuntas:** Total -100: kedua potret melihat 200, dan yang ditulis baris
  berbeda (write skew), jadi tidak ada yang ditolak. Perbaikan: Serializable dengan
  retry `40001`, atau kunci kedua baris dompet (`SELECT ... ORDER BY id FOR UPDATE`)
  sebelum menjumlah. Varian: saat diulang karena `40001`, SMS terkirim lagi, atau
  terkirim untuk transaksi yang akhirnya batal. Pindahkan SMS ke sesudah `COMMIT`.
- **Jawaban keliru yang lazim:** "Repeatable Read pasti menolak salah satunya."
  "`ROLLBACK` menarik SMS-nya." "Retry cukup mengulang `UPDATE`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Isi sendiri tabel di `ISOLATION.md` dengan tebakanmu
  sebelum menjalankan: baris non-repeatable read, phantom, `UPDATE` bersamaan, dan write
  skew, kolom tiga level. Lalu bandingkan dengan hasil.
- **Perintah:** (di `~/labs/db`)
  ```
  cd ~/labs/db
  cat > sql/iso_baca.sql <<'EOF'
  -- Sesi 1: membaca dua kali di dalam satu transaksi. Variabel: iso, jeda.
  BEGIN ISOLATION LEVEL :iso;
  SELECT balance AS b1 FROM accounts WHERE id = 1 \gset
  SELECT count(*) AS n1 FROM ticket_orders \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  SELECT balance AS b2 FROM accounts WHERE id = 1 \gset
  SELECT count(*) AS n2 FROM ticket_orders \gset
  COMMIT;
  \echo saldo Ayu: :b1 lalu :b2
  \echo jumlah order: :n1 lalu :n2
  EOF
  cat > sql/iso_tulis.sql <<'EOF'
  -- Sesi 2: mengubah data lalu commit (autocommit), di tengah transaksi sesi 1.
  UPDATE accounts SET balance = balance + 100 WHERE id = 1;
  INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (2, 'Z', 1);
  EOF
  cat > sql/iso_update.sql <<'EOF'
  -- Sesi 1: baca dulu, lalu UPDATE baris yang sama setelah sesi 2 commit.
  BEGIN ISOLATION LEVEL :iso;
  SELECT balance AS b1 FROM accounts WHERE id = 1 \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  UPDATE accounts SET balance = balance - 50 WHERE id = 1;
  COMMIT;
  \echo sesi 1 commit, saldo yang dibaca awal: :b1
  EOF
  cat > sql/skew.sql <<'EOF'
  -- Aturan: minimal satu orang harus tetap on duty. Variabel: iso, nama, jeda.
  BEGIN ISOLATION LEVEL :iso;
  SELECT (count(*) >= 2) AS aman FROM shift_staff WHERE on_duty \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  \if :aman
    UPDATE shift_staff SET on_duty = false WHERE name = :'nama';
  \endif
  COMMIT;
  \echo :nama selesai (dianggap aman: :aman)
  EOF
  for iso in "READ COMMITTED" "REPEATABLE READ" "SERIALIZABLE"; do
    echo "=== $iso: baca dua kali"; pc -f /sql/konkuren.sql
    pc -v "iso=$iso" -v jeda=2 -f /sql/iso_baca.sql & sleep 1; pc -f /sql/iso_tulis.sql; wait
    echo "=== $iso: UPDATE baris yang sudah berubah"; pc -f /sql/konkuren.sql
    pc -v VERBOSITY=verbose -v "iso=$iso" -v jeda=2 -f /sql/iso_update.sql 2>&1 | grep -v LOCATION & sleep 1; pc -f /sql/iso_tulis.sql; wait
    pc -At -c "SELECT 'saldo akhir Ayu=' || balance FROM accounts WHERE id = 1"
    echo "=== $iso: write skew"; pc -f /sql/konkuren.sql
    pc -v VERBOSITY=verbose -v "iso=$iso" -v nama=Sari -v jeda=1 -f /sql/skew.sql 2>&1 | grep -v LOCATION &
    sleep 0.3; pc -v VERBOSITY=verbose -v "iso=$iso" -v nama=Made -v jeda=1 -f /sql/skew.sql 2>&1 | grep -v LOCATION; wait
    pc -At -c "SELECT 'yang masih jaga=' || count(*) FROM shift_staff WHERE on_duty"
  done
  echo "=== retry setelah 40001"
  pc -v "iso=SERIALIZABLE" -v nama=Made -v jeda=0 -f /sql/skew.sql
  pc -At -c "SELECT 'yang masih jaga=' || count(*) FROM shift_staff WHERE on_duty"
  ```
  Baris `DETAIL` pada error Serializable bisa sedikit berbeda antar versi. Ulangi
  seluruh loop tiga kali dan tulis hasilnya di `ISOLATION.md` (tugas lab).
- **Hasil diharapkan:** Baca dua kali: Read Committed `saldo Ayu: 1000.00 lalu 1100.00` dan
  `jumlah order: 0 lalu 1`. Repeatable Read dan Serializable: `1000.00 lalu 1000.00` dan
  `0 lalu 0`. `UPDATE` bersamaan: Read Committed tanpa error, `saldo akhir Ayu=1050.00`.
  Repeatable Read dan Serializable: `ERROR:  40001: could not serialize access due to
  concurrent update` dan `saldo akhir Ayu=1100.00` (transaksi sesi 1 dibatalkan). Write
  skew: Read Committed dan Repeatable Read: `Sari selesai (dianggap aman: t)`, `Made
  selesai (dianggap aman: t)`, `yang masih jaga=0`. Serializable: Sari selesai, Made
  mendapat `ERROR:  40001: could not serialize access due to read/write dependencies
  among transactions` dengan `HINT:  The transaction might succeed if retried.`, dan
  `yang masih jaga=1`. Retry: `Made selesai (dianggap aman: f)`, masih jaga 1:
  setelah ulang, aturan terbaca dengan data baru dan transaksi tidak mengubah apa-apa.
- **Gerbang 2:** Kalau mentee menyangka Repeatable Read mencegah write skew: minta ia
  menunjuk baris yang diubah Sari dan Made, dan menjelaskan kenapa tidak bentrok.
