# K3. Memperbaiki: atomic UPDATE, FOR UPDATE, dan optimistic locking [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Ada tiga cara menutup jarak antara membaca dan menulis. **(a) Atomic
  UPDATE bersyarat:** jangan baca dulu, biarkan database mengecek dan mengurangi dalam
  satu perintah: `UPDATE ... SET quota = quota - n WHERE id = ? AND quota >= n`, lalu
  periksa **jumlah baris yang terpengaruh**: 1 berarti berhasil, 0 berarti stok tidak
  cukup. **(b) Pessimistic lock:** kunci barisnya dulu dengan `SELECT ... FOR UPDATE`,
  baru baca dan tulis. Yang lain menunggu. **(c) Optimistic lock:** tidak mengunci,
  tetapi tulisan hanya berlaku kalau barisnya belum berubah sejak dibaca, diperiksa
  lewat kolom `version`. Kalau berubah, ulangi dari awal.
- **Mekanisme:** (a) `UPDATE` mengunci barisnya saat berjalan. Sesi kedua menunggu
  sampai sesi pertama commit, lalu **mengevaluasi ulang `WHERE`** dengan nilai
  terbaru, jadi pembeli kedua melihat `quota = 2` dan gagal cek, tanpa error. Satu
  round trip, tanpa transaksi panjang. Cocok untuk satu baris dengan aturan sederhana.
  (b) `FOR UPDATE` mengunci baris yang dibaca sampai `COMMIT` atau `ROLLBACK`. Sesi
  lain yang ingin mengunci baris yang sama **menunggu**, lalu membaca nilai terbaru.
  Cocok kalau aturannya rumit dan butuh membaca beberapa hal sebelum menulis.
  Biayanya: lock ditahan selama transaksi, jadi transaksi harus pendek dan tidak boleh
  memanggil layanan lain di tengah. `NOWAIT` membuat sesi langsung gagal (kode
  `55P03`) alih-alih menunggu. `lock_timeout` membatasi lama menunggu. `SKIP LOCKED`
  melewati baris yang sedang dikunci sesi lain: tepat untuk antrean pekerjaan (setiap
  worker mengambil pekerjaan berbeda), salah untuk stok (kamu akan melewatkan baris
  yang kamu butuhkan). (c) Baca `quota` dan `version`, hitung, tulis dengan `UPDATE ...
  SET ..., version = version + 1 WHERE id = ? AND version = ?`. Kalau 0 baris
  terpengaruh, ada yang mendahului: **ulangi dari membaca**. Tanpa lock tertahan, tetapi
  di baris yang panas (flash sale) banyak yang bentrok dan mengulang, jadi biaya
  berpindah dari menunggu ke kerja ulang. Cocok untuk konflik langka (edit profil,
  edit dokumen). Untuk satu baris yang diperebutkan ribuan orang, (a) hampir selalu
  pilihan pertama. Jaring pengaman tambahan: `CHECK (available_quota >= 0)`.
- **Analogi:** (a) loket yang mengurangi stok sambil mencoret papan dalam satu gerakan.
  (b) kamu mengambil kunci ruang arsip, yang lain antre di luar. (c) kamu membawa fotokopi
  dokumen bernomor revisi, dan arsip menolak kalau nomornya sudah berganti. Analogi
  berhenti di satu titik: antre di ruang arsip tidak punya batas waktu, di database
  kamu bisa memasang `lock_timeout`.
- **Salah kaprah umum:** (1) "`FOR UPDATE` mengunci tabel." Hanya baris yang dipilih.
  (2) "Optimistic locking mencegah konflik." Ia hanya **mendeteksi** konflik, dan aplikasi
  wajib mengulang. (3) "Cukup cek `quota > 0` di aplikasi, database tetap menjaga."
  Cek di aplikasi bisa usang, cek di `WHERE` tidak.
- **Pendalaman:** [S] `FOR NO KEY UPDATE`, `FOR SHARE`. [B] Advisory lock
  (`pg_advisory_xact_lock`) untuk mengunci sesuatu yang bukan baris.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kenapa `UPDATE ... SET quota = quota - 3 WHERE id = 1 AND quota >=
  3` aman untuk dua sesi bersamaan, padahal tidak ada `FOR UPDATE`? Apa yang aplikasi
  periksa setelahnya, dan apa jadinya kalau lupa?
- **Pertanyaan varian:** Pembeli harus dicek ke layanan pembayaran (300 ms) di tengah
  proses sebelum kuota dikurangi. Strategi mana yang kamu hindari dan kenapa? Dan untuk
  antrean 1.000 email dengan 10 worker, kenapa `SKIP LOCKED` tepat di sana tetapi
  keliru untuk stok?
- **Kriteria tuntas:** Sesi kedua menunggu lock baris, lalu mengevaluasi ulang `WHERE`
  dengan data yang sudah di-commit, jadi `quota >= 3` salah dan 0 baris berubah. Aplikasi
  memeriksa jumlah baris: lupa berarti membuat order untuk pembeli yang ditolak.
  Varian: hindari `FOR UPDATE` selama menunggu layanan luar (lock tertahan 300 ms,
  antrean menumpuk). Lebih baik pesan dulu (kurangi atomik), bayar, lalu kembalikan
  kalau gagal, atau pakai optimistic. `SKIP LOCKED` di antrean: setiap worker mengambil
  pekerjaan yang belum dipegang orang lain, tidak ada yang menunggu. Di stok, melewati
  baris yang terkunci berarti pembeli ditolak padahal stok ada.
- **Jawaban keliru yang lazim:** "`FOR UPDATE` selalu lebih aman, pakai di mana-mana."
  "Optimistic berarti tidak perlu retry." "`SKIP LOCKED` mempercepat query biasa."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Ulangi percobaan K2 (Ayu dan Budi, 3 dari 5)
  dengan tiga skrip perbaikan. Berapa kuota dan tiket terjual akhirnya? Pada `beli_opt`,
  berapa nilai `version` akhirnya, dan apa yang dilakukan Budi saat konflik? Saat
  satu sesi menahan lock, apa yang terjadi pada `NOWAIT` dan `SKIP LOCKED`?
- **Perintah:** (di `~/labs/db`)
  ```
  cd ~/labs/db
  cat > sql/beli_atomic.sql <<'EOF'
  -- (a) satu UPDATE bersyarat, cek jumlah baris yang terpengaruh.
  BEGIN;
  UPDATE event_ticket_tiers SET available_quota = available_quota - :qty, updated_at = now()
   WHERE id = :tier AND available_quota >= :qty;
  \if :ROW_COUNT
    INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (:tier, :'buyer', :qty);
    SELECT pg_sleep(:jeda) \g /dev/null
    COMMIT;
    \echo :buyer BERHASIL beli :qty
  \else
    ROLLBACK;
    \echo :buyer DITOLAK (kuota tidak cukup)
  \endif
  EOF
  cat > sql/beli_lock.sql <<'EOF'
  -- (b) kunci barisnya dulu, baru baca dan tulis.
  BEGIN;
  SELECT available_quota AS q, (available_quota >= :qty) AS cukup
    FROM event_ticket_tiers WHERE id = :tier FOR UPDATE \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  \if :cukup
    UPDATE event_ticket_tiers SET available_quota = :q - :qty, updated_at = now() WHERE id = :tier;
    INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (:tier, :'buyer', :qty);
    COMMIT;
    \echo :buyer BERHASIL beli :qty (kuota yang dibaca: :q)
  \else
    ROLLBACK;
    \echo :buyer DITOLAK (kuota yang dibaca: :q)
  \endif
  EOF
  cat > sql/beli_opt.sql <<'EOF'
  -- (c) optimistic locking dengan kolom version. Konflik: ulangi dari awal.
  SELECT available_quota AS q, version AS v, (available_quota >= :qty) AS cukup
    FROM event_ticket_tiers WHERE id = :tier \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  \if :cukup
    BEGIN;
    UPDATE event_ticket_tiers
       SET available_quota = :q - :qty, version = version + 1, updated_at = now()
     WHERE id = :tier AND version = :v;
    \if :ROW_COUNT
      INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (:tier, :'buyer', :qty);
      COMMIT;
      \echo :buyer BERHASIL beli :qty (version :v)
    \else
      ROLLBACK;
      \echo :buyer KONFLIK di version :v, ulangi
      \i /sql/beli_opt.sql
    \endif
  \else
    \echo :buyer DITOLAK (kuota yang dibaca: :q)
  \endif
  EOF
  beli() { pc -v buyer=$1 -v tier=1 -v qty=3 -v jeda=1 -f /sql/$2.sql; }
  st() { pc -At -c "SELECT 'kuota=' || available_quota || ' version=' || version FROM event_ticket_tiers WHERE id = 1" -c "SELECT 'terjual=' || coalesce(sum(qty), 0) FROM ticket_orders WHERE tier_id = 1"; }
  for s in beli_atomic beli_lock beli_opt; do
    echo "=== $s"; pc -f /sql/konkuren.sql
    beli Ayu $s & sleep 0.3; beli Budi $s; wait; st
  done
  ```
  Lalu `NOWAIT`, `lock_timeout`, dan `SKIP LOCKED` (satu sesi menahan baris VIP):
  ```
  pc -f /sql/konkuren.sql
  cat > sql/pegang.sql <<'EOF'
  BEGIN;
  SELECT id FROM event_ticket_tiers WHERE id = 1 FOR UPDATE \g /dev/null
  SELECT pg_sleep(:jeda) \g /dev/null
  ROLLBACK;
  EOF
  pc -v jeda=3 -f /sql/pegang.sql & sleep 1
  pc -v ON_ERROR_STOP=0 -c "SELECT id FROM event_ticket_tiers WHERE id = 1 FOR UPDATE NOWAIT"
  pc -v ON_ERROR_STOP=0 -c "SELECT id FROM event_ticket_tiers WHERE id = 1 FOR UPDATE SKIP LOCKED"
  pc -v ON_ERROR_STOP=0 -c "SET lock_timeout = '500ms'" -c "SELECT id FROM event_ticket_tiers WHERE id = 1 FOR UPDATE"
  wait
  cat > sql/worker.sql <<'EOF'
  -- Worker antrean: ambil 2 pekerjaan NEW yang belum dikunci worker lain.
  BEGIN;
  WITH ambil AS (
    SELECT id FROM job_queue WHERE status = 'NEW' ORDER BY id LIMIT 2 FOR UPDATE SKIP LOCKED
  )
  UPDATE job_queue j SET status = 'DIAMBIL-' || :'worker' FROM ambil WHERE j.id = ambil.id
  RETURNING j.id, j.status \g /dev/stdout
  SELECT pg_sleep(:jeda) \g /dev/null
  COMMIT;
  EOF
  pc -v worker=A -v jeda=1 -f /sql/worker.sql & sleep 0.3; pc -v worker=B -v jeda=1 -f /sql/worker.sql; wait
  pc -At -c "SELECT string_agg(id || ':' || status, ' ' ORDER BY id) FROM job_queue"
  ```
- **Hasil diharapkan:** `beli_atomic`: Ayu `BERHASIL`, Budi `DITOLAK (kuota tidak
  cukup)`, `kuota=2 version=0`, `terjual=3` (Budi menunggu Ayu commit, lalu gagal
  cek). `beli_lock`: Ayu `BERHASIL (kuota yang dibaca: 5)`, Budi `DITOLAK (kuota yang
  dibaca: 2)`: Budi menunggu di `FOR UPDATE` lalu membaca nilai **terbaru**. Kuota 2,
  `terjual=3`. `beli_opt`: Ayu `BERHASIL (version 0)`, Budi `KONFLIK di version 0,
  ulangi`, lalu `DITOLAK (kuota yang dibaca: 2)`, `kuota=2 version=1`, `terjual=3`.
  `NOWAIT`: `ERROR:  could not obtain lock on row in relation "event_ticket_tiers"`.
  `SKIP LOCKED`: tabel hasil kosong (`(0 rows)`). `lock_timeout`: `ERROR:  canceling
  statement due to lock timeout`. Worker A mendapat id 1 dan 2, worker B mendapat 3
  dan 4, dan antrean akhir `1:DIAMBIL-A 2:DIAMBIL-A 3:DIAMBIL-B 4:DIAMBIL-B 5:NEW 6:NEW`.
- **Gerbang 2:** Kalau mentee menjawab bahwa Budi di `beli_lock` "langsung gagal":
  minta ia membandingkan kolom "kuota yang dibaca" Budi dengan Ayu.
