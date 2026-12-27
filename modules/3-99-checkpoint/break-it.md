# Break-it

Hanya di lab (`~/labs/db`, database `idpcheck`). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos `review.md` dan
`sql/perbaikan.sql` mentee ada. Muat perkakas: `source sql/uji.sh` (fungsi `pc`,
`xq`, `flash`). Jangan beri tahu mentee isi sabotase sebelum ia mencoba
mendiagnosis. Kedua skenario meniru regresi sesudah insiden "selesai": perbaikan
yang tidak dijaga akan lepas lagi. Keduanya hanya menyentuh `idpcheck`.

## Skenario 1: Ringkasan merchant melambat lagi setelah "pembersihan index"
- **Prasyarat:** lolos review hasil, `xq q_merchant "EXPLAIN (ANALYZE, COSTS OFF)" -At`
  memakai index berawalan `merchant_id` dan selesai beberapa milidetik.
- **Sabotase (perintah):** seorang DBA menjalankan "pembersihan" dan tanpa sengaja
  menjatuhkan semua index yang berawalan `merchant_id` di `transactions`.
  ```
  cd ~/labs/db
  pc <<'SQL'
  DO $$
  DECLARE r record;
  BEGIN
    FOR r IN SELECT indexrelid::regclass AS i FROM pg_index
             WHERE indrelid = 'transactions'::regclass AND NOT indisprimary
               AND pg_get_indexdef(indexrelid) ~ '\(merchant_id'
    LOOP EXECUTE 'DROP INDEX ' || r.i; END LOOP;
  END $$;
  SQL
  ```
  Beri tahu mentee: "Halaman detail merchant melambat sejak semalam, SRE bilang
  CPU database naik. Tidak ada deploy aplikasi. Cari tahu apa yang berubah dan
  perbaiki, lalu pastikan tidak terulang."
- **Gejala:** `xq q_merchant "EXPLAIN (ANALYZE, COSTS OFF)" -At` kini menampilkan
  `Parallel Seq Scan on transactions` dan waktu puluhan sampai ratusan ms (run pertama
  bisa lebih dari satu detik karena tabel belum di memori), dibanding beberapa ms saat sehat.
  Hasil query tetap benar. Tidak ada error. Angka mentee berbeda.
- **Petunjuk 1 (penuntun):** Plan-nya sama dengan yang kamu lihat saat insiden
  atau berbeda? Apa yang berbeda di node paling dalam?
- **Petunjuk 2 (arah):** Bandingkan daftar index sekarang dengan yang kamu tulis
  di `perbaikan.sql`. Apa yang hilang, dan dari mana kamu tahu itu pernah ada?
- **Akar masalah:** Index yang melayani query itu tidak ada lagi, dan tidak ada
  yang memeriksa bahwa query kritis masih terlayani. Query-nya tidak berubah.
- **Perbaikan benar:** Buat ulang index dengan menjalankan ulang
  `perbaikan.sql` (ia idempoten, jadi aman). Ukur ulang dengan `xq`. Jangan
  memperbaikinya dengan menaikkan `work_mem`, menambah worker paralel, atau
  menambah index baru di kolom lain: itu menutupi gejala.
- **Pemulihan lab:** `pc -f /sql/perbaikan.sql`. Lalu `xq q_merchant
  "EXPLAIN (COSTS OFF)" -At` harus menampilkan `Index Cond: ((merchant_id`.
  Jalankan `review.md` sampai lolos lagi.
- **Pertanyaan pencegahan:** "Bagaimana kamu menjaga agar index yang kamu perlukan
  tidak dibuang oleh orang lain, dan bagaimana kamu tahu index mana yang aman
  dibuang?" (Jawaban kuat: `perbaikan.sql` atau migrasi di repo sebagai sumber
  kebenaran, tes plan untuk query kritis, `pg_stat_user_indexes` dalam jangka
  panjang bukan satu hari, dan review sebelum menjalankan skrip pembersihan.)

## Skenario 2: Pencairan dobel lagi setelah "impor ulang"
- **Prasyarat:** skenario 1 sudah dipulihkan. `payouts` berisi 400 baris dan
  ber-constraint (`review.md` bagian T1 lolos).
- **Sabotase (perintah):** skrip impor ulang dari CSV melepas semua constraint
  `UNIQUE` dan `CHECK` di `payouts` "supaya impor tidak gagal", lalu memasukkan
  lima baris kembar, satu status liar, dan satu jumlah negatif.
  ```
  pc <<'SQL'
  DO $$
  DECLARE r record;
  BEGIN
    FOR r IN SELECT conname FROM pg_constraint
             WHERE conrelid = 'payouts'::regclass AND contype IN ('u', 'c')
    LOOP EXECUTE format('ALTER TABLE payouts DROP CONSTRAINT %I', r.conname); END LOOP;
  END $$;
  INSERT INTO payouts (merchant_id, period, amount, status, paid_at)
  SELECT merchant_id, period, amount, 'paid', paid_at FROM payouts
   WHERE period = '2026-11' AND merchant_id <= 5;
  INSERT INTO payouts (merchant_id, period, amount, status, paid_at)
  VALUES (7, '2026-12', -150000.00, 'Paid ', TIMESTAMPTZ '2026-12-05 10:00:00+07');
  SQL
  ```
  Beri tahu mentee: "Finance bilang total pencairan November naik tanpa ada
  pencairan baru, dan ada satu baris Desember yang jumlahnya negatif. Cari
  penyebabnya dan perbaiki."
- **Gejala:** `payouts` berisi 406 baris dengan 401 pasangan (merchant, periode)
  berbeda, `sum(amount)` naik, ada status `paid` dan `Paid `, satu `amount`
  negatif, dan `\d payouts` tidak menampilkan `UNIQUE` atau `CHECK`. Menjalankan
  ulang `perbaikan.sql` mentee gagal di constraint jumlah positif.
- **Petunjuk 1 (penuntun):** Apa yang tidak lagi dijaga tabel ini? Bandingkan
  `\d payouts` sekarang dengan yang kamu rancang.
- **Petunjuk 2 (arah):** Kenapa `perbaikan.sql` gagal sekarang padahal dulu lolos?
  Apa yang ada di data yang tidak ada waktu itu?
- **Akar masalah:** Constraint dilepas oleh skrip luar, dan data buruk masuk lewat
  celah itu. Constraint hanya melindungi selama ia ada.
- **Perbaikan benar:** Bersihkan data dengan jejak (deduplikasi, normalisasi
  status, putuskan nasib baris negatif lewat bukti, bukan tebakan), baru pasang
  ulang constraint lewat `perbaikan.sql`. Opsional: `ADD CONSTRAINT ... NOT VALID`
  lalu `VALIDATE CONSTRAINT`. Jangan memperbaikinya dengan `LIMIT` atau `DISTINCT`
  di laporan finance.
- **Pemulihan lab:** `pc -c "DELETE FROM payouts WHERE period = '2026-12'"` (satu-
  satunya baris Desember adalah baris negatif sabotase), lalu `pc -f
  /sql/perbaikan.sql` (ia membuang kembaran, merapikan status, dan memasang ulang
  constraint). Jalankan `review.md` sampai lolos lagi. Hasil acuan: 400 baris,
  `FAILED=40 PAID=280 PENDING=80`.
- **Pertanyaan pencegahan:** "Bagaimana kamu mencegah skrip impor atau migrasi
  melepas constraint tanpa terlihat, dan di mana perbaikan data seharusnya hidup
  agar bisa diulang?" (Jawaban kuat: migrasi yang direview, hak akses `ALTER`
  dibatasi, tabel staging untuk impor lalu `INSERT ... ON CONFLICT`, tes yang
  memeriksa keberadaan constraint, dan skrip yang menulis ke staging, bukan ke
  tabel inti.)
