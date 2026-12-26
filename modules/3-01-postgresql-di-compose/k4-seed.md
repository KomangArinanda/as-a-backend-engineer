# K4. Seed dengan generate_series: dua juta baris yang selalu sama [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Modul EXPLAIN dan index butuh tabel besar. Dua juta baris cukup
  besar supaya perbedaan cepat dan lambat terasa, dan cukup kecil untuk dibuat
  dalam hitungan detik. Kita membuatnya di dalam database sendiri dengan
  `generate_series(1, 2000000)` (deret angka) dan `random()`. Hasilnya harus
  **deterministik** (isi sama tiap kali) dan **idempoten** (dijalankan dua kali
  tetap dua juta baris, bukan empat juta).
- **Mekanisme:** `setseed(0.42)` mengunci deret angka acak sesi itu, jadi
  `random()` menghasilkan urutan yang sama tiap kali. Tiap baris butuh satu
  angka acak per atribut, dihitung **sekali** di subquery
  (`random() AS r_pay`), lalu dipetakan ke nilai lewat `CASE` dengan batas
  kumulatif: di bawah 0,35 QRIS, di bawah 0,60 VA_BCA, dan seterusnya. Itu
  yang menghasilkan distribusi 35/25/20/15/5. `user_id` seragam 1 sampai
  50.000, `merchant_id` 1 sampai 500, `amount` 1.000 sampai 5.000.000,
  `created_at` tersebar di 90 hari ke belakang dari `now()`. Idempotensi:
  seed dibuka dengan `BEGIN; TRUNCATE transactions RESTART IDENTITY;`. Kalau
  gagal di tengah, transaksi dibatalkan dan tabel kembali seperti semula.
  `\set ON_ERROR_STOP on` membuat psql berhenti di error pertama. Skema dan seed
  disimpan sebagai berkas terpisah dan dijalankan lewat `psql -f`, bukan lewat
  folder init bawaan image: folder itu hanya jalan sekali di volume kosong,
  jadi kamu tidak bisa mengulang seed tanpa menghapus data. `ANALYZE` di akhir
  menyuruh PostgreSQL mengumpulkan statistik (sebaran nilai tiap kolom).
  Tanpa itu, perencana query bekerja dengan tebakan, dan modul EXPLAIN
  memberi hasil menyesatkan. Satu hal tidak deterministik: `created_at`
  memakai `now()`, jadi nilainya bergeser antar run. Hitungan lain identik.
  `setseed` hanya berlaku di sesi yang memanggilnya: dua `psql -c` terpisah
  berarti dua sesi. Tanpa `ON_ERROR_STOP`, `psql -f` melanjutkan sesudah error
  dan keluar dengan kode 0; dengannya, berhenti dengan kode 3.
  Uji dulu dengan 1.000 baris; periksa jumlah, rentang, sebaran, dan `sum`,
  bandingkan dua run dengan `diff`.
- **Analogi:** Seed seperti mencetak ulang soal ujian dari satu master. Siapa
  pun yang mencetak dari master yang sama mendapat lembar yang sama. Analogi
  ini berhenti di satu titik: master-nya hanya sama kalau urutan pertanyaan
  tidak diubah. Menggeser satu `random()` mengubah semua angka sesudahnya.
- **Salah kaprah umum:** (1) "Menulis `WHEN random() < 0.35 ... WHEN random() <
  0.60` memberi 35% dan 25%." Tidak: tiap `random()` mengundi ulang, jadi
  cabang kedua mendapat sekitar 39%. Undi sekali di subquery. (2) "Seed
  cukup dijalankan lagi kalau ragu." Tanpa `TRUNCATE`, itu menggandakan baris.
  (3) "`ANALYZE` itu opsional." Autovacuum akhirnya melakukannya, tetapi
  "akhirnya" bisa setelah kamu sudah mengukur query dengan statistik kosong.
- **Pendalaman:** [S] Kenapa `setseed` terikat pada sesi, dan apa yang terjadi
  kalau kamu menjalankan seed dari dua koneksi. [B] `INSERT ... SELECT` vs
  `COPY` untuk memuat data besar.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Seed memakai `setseed` dan selalu memberi hitungan per status
  yang sama. Rekan menambah satu kolom lagi di subquery, `random() AS r_promo`,
  ditulis paling akhir "supaya kolom lama tidak terganggu". Apakah hitungan per
  status masih persis sama? Kenapa?
- **Pertanyaan varian:** Berapa persen tiap nilai dari `CASE WHEN r < 0.50 THEN
  'A' WHEN r < 0.30 THEN 'B' ELSE 'C' END`, dengan `r` satu angka acak per
  baris? Jelaskan.
- **Kriteria tuntas:** Tidak persis sama (persentase tetap mirip). Semua
  `random()` mengambil dari satu deret, baris demi baris; tambahan satu
  panggilan per baris membuat baris kedua dan seterusnya menerima angka lain,
  di posisi mana pun kolom itu ditulis. Varian: A sekitar 50, B 0, C sekitar
  50. `CASE` berhenti di syarat pertama yang benar, jadi semua `r < 0.30` sudah
  diambil A.
- **Jawaban keliru yang lazim:** "Ditaruh di akhir, jadi aman." "A 50, B 30, C
  20."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dari dua juta baris, kira-kira berapa
  yang COMPLETED? Kalau seed dijalankan dua kali, berapa baris? Kalau database
  dibuat ulang dari kosong lalu seed lagi, apakah hitungan per status sama
  persis atau hanya mirip?
- **Perintah:** (di `~/labs/db-latihan`)
  ```
  cd ~/labs/db-latihan
  docker compose down -v && docker compose up -d --wait
  cat > sql/schema.sql <<'EOF'
  CREATE TABLE IF NOT EXISTS transactions (
      id             BIGSERIAL PRIMARY KEY,
      trx_code       VARCHAR(32)   NOT NULL,
      user_id        BIGINT        NOT NULL,
      merchant_id    BIGINT        NOT NULL,
      payment_method VARCHAR(30)   NOT NULL,
      amount         NUMERIC(15,2) NOT NULL,
      status         VARCHAR(20)   NOT NULL,
      created_at     TIMESTAMPTZ   NOT NULL
  );
  EOF
  cat > sql/seed.sql <<'EOF'
  \set ON_ERROR_STOP on
  BEGIN;
  TRUNCATE transactions RESTART IDENTITY;
  SELECT setseed(0.42);
  INSERT INTO transactions (trx_code, user_id, merchant_id, payment_method, amount, status, created_at)
  SELECT 'TRX' || lpad(n::text, 10, '0'),
         1 + floor(r_user * 50000)::bigint,
         1 + floor(r_merchant * 500)::bigint,
         CASE WHEN r_pay < 0.35 THEN 'QRIS'
              WHEN r_pay < 0.60 THEN 'VA_BCA'
              WHEN r_pay < 0.80 THEN 'EWALLET'
              WHEN r_pay < 0.95 THEN 'CARD'
              ELSE 'VA_MANDIRI' END,
         round((1000 + r_amount * 4999000)::numeric, 2),
         CASE WHEN r_status < 0.85 THEN 'COMPLETED'
              WHEN r_status < 0.93 THEN 'PENDING'
              WHEN r_status < 0.98 THEN 'FAILED'
              ELSE 'REFUNDED' END,
         now() - r_time * interval '90 days'
  FROM (SELECT n, random() AS r_user, random() AS r_merchant, random() AS r_pay,
               random() AS r_amount, random() AS r_status, random() AS r_time
        FROM generate_series(1, 2000000) AS n) AS g;
  COMMIT;
  ANALYZE transactions;
  EOF
  cat > sql/cek.sql <<'EOF'
  SELECT count(*) AS baris, min(user_id) AS u_min, max(user_id) AS u_max,
         min(merchant_id) AS m_min, max(merchant_id) AS m_max,
         min(amount) AS a_min, max(amount) AS a_max, sum(amount) AS total
  FROM transactions;
  SELECT status, count(*) FROM transactions GROUP BY status ORDER BY status;
  SELECT payment_method, count(*) FROM transactions GROUP BY payment_method ORDER BY payment_method;
  SELECT count(*) AS kode_salah FROM transactions WHERE trx_code <> 'TRX' || lpad(id::text, 10, '0');
  SELECT max(created_at) - min(created_at) > interval '89 days' AS tersebar FROM transactions;
  EOF
  docker compose exec db psql -U idp -d idplab -f /sql/schema.sql
  time docker compose exec db psql -U idp -d idplab -f /sql/seed.sql
  docker compose exec db psql -U idp -d idplab -f /sql/cek.sql > hasil1.txt
  docker compose exec db psql -U idp -d idplab -f /sql/seed.sql
  docker compose exec db psql -U idp -d idplab -f /sql/cek.sql > hasil2.txt
  diff hasil1.txt hasil2.txt && echo seed-dua-kali-sama
  docker compose down -v && docker compose up -d --wait
  docker compose exec db psql -U idp -d idplab -f /sql/schema.sql
  docker compose exec db psql -U idp -d idplab -f /sql/seed.sql
  docker compose exec db psql -U idp -d idplab -f /sql/cek.sql > hasil3.txt
  diff hasil1.txt hasil3.txt && echo volume-baru-sama
  cat hasil1.txt
  ```
- **Hasil diharapkan:** Seed menampilkan `INSERT 0 2000000` dan selesai dalam
  kurang lebih 3 sampai 30 detik (laptop lambat bisa mendekati satu menit).
  Kedua `diff` diam lalu mencetak `seed-dua-kali-sama` dan `volume-baru-sama`.
  Isi `hasil1.txt`: baris `2000000`, `u_min 1`, `u_max 50000`, `m_min 1`,
  `m_max 500`, `a_min 1002.68`, `a_max 4999999.17`, `total 4999528639971.48`.
  Per status: COMPLETED `1699843`, FAILED `100170`, PENDING `160022`, REFUNDED
  `39965`. Per metode: CARD `300853`, EWALLET `400324`, QRIS `700161`, VA_BCA
  `498913`, VA_MANDIRI `99749`. `kode_salah 0`, `tersebar t`. Angka persis ini
  berlaku untuk `seed.sql` di atas. Kalau kamu mengubah urutan atau jumlah
  `random()`, angkanya bergeser walau persentasenya tetap mirip.
- **Gerbang 2:** Kalau mentee menjawab bahwa hitungan akan "mirip saja": minta
  ia menunjuk baris yang membuat urutan acak sama (`setseed`) dan menjelaskan
  apa yang berubah kalau baris itu dihapus.
