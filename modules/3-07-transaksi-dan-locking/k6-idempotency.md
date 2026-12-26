# K6. Idempotency lewat constraint: UNIQUE dan ON CONFLICT [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pesan yang sama sering datang dua kali: pengguna menekan tombol bayar dua
  kali, jaringan mengulang request, atau sistem antrean mengirim ulang pesan. Operasi
  yang **idempoten** menghasilkan akibat yang sama walau dijalankan berkali-kali. Cara
  paling andal: beri tiap pesan **kunci idempoten** (id kejadian) dan simpan di tabel
  dengan `UNIQUE` atau `PRIMARY KEY`. Pesan yang kuncinya sudah ada dilewati.
- **Mekanisme:** Pola yang salah: "cek dulu, baru insert". `SELECT` mengecek kunci belum
  ada, lalu `INSERT`. Dua pesan kembar yang tiba bersamaan sama-sama lolos cek (jarak
  baca dan tulis dari K2), jadi efek bisnisnya (menambah saldo) terjadi dua kali. Kalau
  tabelnya tanpa `UNIQUE`, tidak ada error sama sekali. Kalau ada `UNIQUE`, yang kedua gagal
  dengan error `23505`: saldo benar, tetapi aplikasi harus menangkap error itu. Pola yang
  benar: `INSERT ... ON CONFLICT DO NOTHING`, lalu periksa jumlah baris. 1 berarti ini
  pesan baru, jalankan efek bisnisnya. 0 berarti duplikat, lewati. **Semuanya dalam satu
  transaksi**: pencatatan kunci dan efek bisnis berhasil atau batal bersama. Kalau
  pencatatan dilakukan lebih dulu di tempat lain (mis. flag di cache sebelum efek
  bisnis), kegagalan di tengah membuat pesan tercatat "sudah diproses" padahal belum, dan
  pengulangan berikutnya dilewati: pesan hilang. Sesi kedua yang membawa kunci sama
  **menunggu** transaksi pertama selesai, lalu melihat hasilnya: commit berarti
  duplikat, rollback berarti ia boleh melanjutkan. Duplikat bukan kesalahan: jawab
  pengirim dengan "berhasil" supaya ia berhenti mengulang. Constraint ini adalah fondasi
  deduplikasi consumer di modul Kafka di track berikutnya.
- **Analogi:** Stempel "LUNAS" di kuitansi: sebelum memproses, kamu lihat stempelnya,
  tetapi yang menjamin tidak ada dua stempel adalah mesin yang menolak stempel kedua di
  nomor kuitansi yang sama. Analogi berhenti di satu titik: kuitansi fisik hanya satu
  lembar, sedangkan request bisa tiba kembar.
- **Salah kaprah umum:** (1) "Cek dulu di aplikasi sudah cukup." Itu lagi-lagi baca lalu
  tulis. (2) "`ON CONFLICT DO NOTHING` menelan error yang penting." Hanya pelanggaran
  unik yang diabaikan, dan kamu tetap memeriksa jumlah barisnya. (3) "Idempoten berarti
  hanya satu request yang diterima." Semua diterima, hanya efeknya satu.
- **Pendalaman:** [S] `ON CONFLICT DO UPDATE` (upsert). [B] Batas waktu retensi tabel
  kunci idempoten.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Layanan poin dan layanan voucher sama-sama menerima event `PAY-9`, dan
  keduanya memakai satu tabel `processed_event (event_id PRIMARY KEY)` dengan pola
  `ON CONFLICT DO NOTHING`. Apa yang salah, dan bagaimana memperbaikinya?
- **Pertanyaan varian:** Efek bisnisnya sekarang mengirim email, bukan mengubah tabel.
  Apakah mencatat kunci dan mengirim email dalam satu transaksi menjamin tepat satu
  email? Tunjukkan titik mati yang merusaknya.
- **Kriteria tuntas:** Layanan yang datang kedua melihat kunci sudah ada dan melewati
  pekerjaannya sendiri, padahal belum pernah dikerjakan. Kunci harus unik per layanan,
  mis. `PRIMARY KEY (consumer, event_id)`, atau tabel terpisah. Varian: tidak. Email
  tidak ikut `ROLLBACK`: mati sesudah kirim sebelum `COMMIT` membuat email terkirim dua
  kali saat diulang. Dibalik (commit dulu, baru kirim), mati di antaranya membuat email
  hilang. Harus memilih "minimal sekali" atau "maksimal sekali", atau memakai kunci
  idempoten di penyedia email bila tersedia.
- **Jawaban keliru yang lazim:** "Sudah `PRIMARY KEY`, jadi aman." "Transaksi juga
  membatalkan email."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Event `EVT-1` (kredit 100 ke Ayu) tiba dua kali
  bersamaan. Berapa saldo Ayu akhirnya pada tiga skenario: tabel tanpa `UNIQUE`,
  tabel dengan `PRIMARY KEY` tetapi pola cek-dulu, dan `ON CONFLICT DO NOTHING`? Dan
  apa yang dilihat sesi kedua di skenario terakhir?
- **Perintah:** (di `~/labs/db`)
  ```
  cd ~/labs/db
  cat > sql/kredit_cek.sql <<'EOF'
  -- Cek dulu, baru insert. Variabel: event, jumlah, jeda.
  BEGIN;
  SELECT NOT EXISTS (SELECT 1 FROM processed_event WHERE event_id = :'event') AS baru \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  \if :baru
    INSERT INTO processed_event (event_id) VALUES (:'event');
    UPDATE accounts SET balance = balance + :jumlah WHERE id = 1;
    \echo :event diproses
  \else
    \echo :event duplikat, dilewati
  \endif
  COMMIT;
  EOF
  cat > sql/kredit.sql <<'EOF'
  -- Biarkan UNIQUE memutuskan. Variabel: event, jumlah, jeda.
  BEGIN;
  INSERT INTO processed_event (event_id) VALUES (:'event') ON CONFLICT DO NOTHING;
  \if :ROW_COUNT
    SELECT pg_sleep(:jeda) \g /dev/null
    UPDATE accounts SET balance = balance + :jumlah WHERE id = 1;
    \echo :event diproses
  \else
    \echo :event duplikat, dilewati
  \endif
  COMMIT;
  EOF
  kembar() { # $1 = skrip, $2 = definisi tabel
    pc -f /sql/konkuren.sql; pc -c "CREATE TABLE processed_event ($2)"
    pc -v event=EVT-1 -v jumlah=100 -v jeda=1 -f /sql/$1.sql & sleep 0.3
    pc -v event=EVT-1 -v jumlah=100 -v jeda=1 -f /sql/$1.sql 2>&1 | grep -v -e DETAIL; wait
    pc -At -c "SELECT 'saldo Ayu=' || balance FROM accounts WHERE id = 1" -c "SELECT 'baris processed_event=' || count(*) FROM processed_event"
  }
  echo "=== tanpa UNIQUE"; kembar kredit_cek "event_id text NOT NULL, processed_at timestamptz NOT NULL DEFAULT now()"
  echo "=== PRIMARY KEY, cek dulu"; kembar kredit_cek "event_id text PRIMARY KEY, processed_at timestamptz NOT NULL DEFAULT now()"
  echo "=== ON CONFLICT DO NOTHING"; kembar kredit "event_id text PRIMARY KEY, processed_at timestamptz NOT NULL DEFAULT now()"
  ```
- **Hasil diharapkan:** Tanpa `UNIQUE`: kedua `EVT-1 diproses`, `saldo Ayu=1200.00`,
  `baris processed_event=2`: duplikat lolos, tanpa error. `PRIMARY KEY` dengan cek dulu: satu
  `EVT-1 diproses`, satu `ERROR:  duplicate key value violates unique constraint
  "processed_event_pkey"`, `saldo Ayu=1100.00`, satu baris. Saldo benar, tetapi aplikasi
  mendapat error yang harus ditangani. `ON CONFLICT DO NOTHING`: satu `EVT-1 diproses`,
  satu `EVT-1 duplikat, dilewati`, `saldo Ayu=1100.00`, satu baris, tanpa error. Sesi
  kedua menunggu sesi pertama commit sebelum mengambil keputusan.
- **Gerbang 2:** Kalau mentee menganggap `PRIMARY KEY` saja sudah cukup: minta ia
  menjelaskan apa yang dilihat aplikasi pada duplikat, dan apa yang harus ditangkapnya.
