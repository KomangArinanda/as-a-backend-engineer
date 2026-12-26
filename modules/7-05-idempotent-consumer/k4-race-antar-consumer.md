# K4. Dua consumer berlomba pada event yang sama [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Satu partisi dipegang satu consumer per group, jadi dua consumer memproses event yang sama bersamaan
  hanya kalau salinannya ada di tempat berbeda: dua partisi (producer mengirim ganda), atau consumer lama yang belum
  sadar kehilangan partisi (`lost`, 7-04 K4) dan consumer baru yang sudah mengambilnya. Dedup yang memeriksa dulu
  (`SELECT`) lalu menulis kalah di sini: keduanya melihat "belum ada" lalu keduanya menulis. Penjaga yang benar
  adalah `UNIQUE` di database, bukan pengecekan di aplikasi.
- **Mekanisme:** Tiga pola. (1) `SELECT` lalu `INSERT` tanpa `UNIQUE`: keduanya lolos, efek ganda. (2) `SELECT` lalu
  `INSERT` dengan `PRIMARY KEY`: yang kedua mendapat `DuplicateKeyException` saat `INSERT`, seluruh transaksi
  rollback, `DefaultErrorHandler` mengulang, percobaan ulang melihat duplikat dan lewat. Benar, tetapi memakai
  exception dan satu putaran ulang. (3) `INSERT ... ON CONFLICT DO NOTHING` lebih dulu, efek sesudahnya: transaksi
  kedua **menunggu** di baris indeks yang belum commit (`wait_event=transactionid` di `pg_stat_activity`). Kalau
  yang pertama commit, yang kedua mendapat `0` baris dan lewat tanpa error. Kalau yang pertama rollback, yang
  kedua berhasil menyisipkan dan memproses event itu: tidak ada event hilang. Karena itu `READ COMMITTED` bawaan
  cukup. Menaikkan isolation level atau memakai `synchronized` di Java tidak diperlukan, dan tidak menolong lintas
  instance. Efek samping: transaksi pertama yang lambat menahan transaksi kedua, jadi `proses-ms` ikut menahan
  thread consumer lain.
- **Analogi:** Dua loket menerima tiket bernomor sama. Petugas yang memeriksa "belum ada" di buku lalu menulis bisa
  bersamaan dengan petugas lain. Kalau buku menolak nomor kembar di saat menulis, hanya satu yang tertulis. Analogi
  ini berhenti di satu titik: petugas kedua di Postgres menunggu petugas pertama selesai, bukan langsung ditolak.
- **Contoh konkret:** Satu order dikirim dua kali ke partisi 0 dan 1 (topik 3 partisi, `concurrency=3`).
  `cek-dulu` dengan `PRIMARY KEY`: `fulfillment=1`, `MASUK` 3 (satu percobaan ulang). `cek-dulu` setelah `PRIMARY KEY`
  dihapus: `fulfillment=2`. `unique`: `fulfillment=1`, `MASUK` 2, dan selama thread pertama tidur satu sesi menunggu
  di `INSERT INTO processed_event`.
- **Salah kaprah umum:** (1) "Cek dulu sudah cukup, balapnya jarang." Jarang bukan tidak pernah, dan terjadi saat
  deploy atau lonjakan. (2) "Tangkap `DuplicateKeyException` dan abaikan." Di dalam transaksi yang sama, statement
  berikutnya gagal karena transaksi sudah `aborted`. (3) "`synchronized` atau lock di Java cukup." Hanya satu JVM.
  (4) "Hanya satu consumer per partisi, jadi tidak ada balapan." Salinan di partisi lain dan consumer `lost` melanggarnya.
- **Pendalaman:** [S] Satu event ganda di partisi berbeda juga tidak terjamin urutannya (7-02). [B] Advisory lock
  `pg_advisory_xact_lock` per `eventId` menyerialkan tanpa baris dedup, tetapi `UNIQUE` lebih sederhana.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Consumer menulis `if (!repo.exists(id)) { proses(); repo.save(id); }` dan tabelnya tanpa `UNIQUE`.
  Dua pod mendapat salinan event yang sama dalam selisih 50 ms. Apa yang terjadi, dan apa dua perubahan terkecil
  yang memperbaikinya?
- **Pertanyaan varian:** Kamu pakai `ON CONFLICT DO NOTHING`. Transaksi pertama rollback karena efek gagal. Apa yang
  terjadi pada transaksi kedua yang sedang menunggu?
- **Kriteria tuntas:** Kedua pod melihat `exists=false`, keduanya memproses, dua efek dan dua baris dedup. Perbaikan:
  `PRIMARY KEY (consumer_group, event_id)` dan `INSERT ... ON CONFLICT DO NOTHING` sebagai penjaga, dengan efek
  sesudahnya dalam transaksi yang sama. Varian: transaksi kedua berhasil menyisipkan dan memproses event itu, karena
  catatan pertama tidak pernah ada (rollback). Tidak ada event yang hilang.
- **Jawaban keliru yang lazim:** "Pakai `@Synchronized` atau `ReentrantLock` di method consumer."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Satu order dikirim dua kali (partisi 0 dan 1). Tiga run: `cek-dulu` dengan
  `PRIMARY KEY`, `unique`, dan `cek-dulu` setelah `PRIMARY KEY` dihapus. Berapa `fulfillment`, dan berapa kali
  `MASUK` tercetak di tiap run?
- **Perintah:** (kurang lebih dua menit)
  ```
  cd ~/labs/spring/7-05
  buat lab-k4 3; nyala > /dev/null; kosong; ganda lab-k4 1 2; mati
  nyala --lab.konsumen=true --lab.topik=lab-k4 --lab.concurrency=3 --lab.group=g-k4a --lab.dedup=cek-dulu --lab.jeda-ms=3000 > /dev/null; sleep 10; hasil; grep -c MASUK app.log; mati
  kosong
  nyala --lab.konsumen=true --lab.topik=lab-k4 --lab.concurrency=3 --lab.group=g-k4b --lab.dedup=unique --lab.proses-ms=8000 > /dev/null; sleep 5
  pe -c "SELECT wait_event_type, wait_event, left(query, 60) AS query FROM pg_stat_activity WHERE wait_event_type = 'Lock'"
  sleep 12; hasil; grep -c MASUK app.log; mati
  kosong; pe -c "ALTER TABLE processed_event DROP CONSTRAINT processed_event_pkey"
  nyala --lab.konsumen=true --lab.topik=lab-k4 --lab.concurrency=3 --lab.group=g-k4c --lab.dedup=cek-dulu --lab.jeda-ms=3000 > /dev/null; sleep 10; hasil; mati
  pe -q -c "TRUNCATE processed_event" -c "ALTER TABLE processed_event ADD PRIMARY KEY (consumer_group, event_id)"
  ```
- **Hasil diharapkan:** Run a: `fulfillment=1`, `MASUK` 3. Run b: satu baris `Lock | transactionid | INSERT INTO
  processed_event ...`, lalu `fulfillment=1`, `MASUK` 2. Run c: `fulfillment=2 order_unik=1 dedup=2`. Perintah terakhir
  mengembalikan batasannya. Waktu bisa bergeser: kalau run a menghasilkan `MASUK` 2, tambah `--lab.jeda-ms`.
- **Gerbang 2:** Kalau mentee memprediksi run a menghasilkan dua efek karena "cek dulu": minta ia mencari alasan
  kenapa `PRIMARY KEY` menyelamatkan efek tetapi menambah satu `MASUK`, dan apa yang dilakukan transaksi yang kalah.
