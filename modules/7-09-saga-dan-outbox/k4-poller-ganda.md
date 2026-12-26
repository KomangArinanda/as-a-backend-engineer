# K4. Poller ganda: `SKIP LOCKED` dan batas `@Scheduled` [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@Scheduled` berjalan di tiap instance aplikasi. Dua instance berarti dua poller membaca tabel outbox
  yang sama pada waktu yang sama. Tanpa koordinasi, keduanya mengambil baris yang sama dan mem-publish dua kali.
  Cara paling sederhana yang benar di database: kunci baris yang diambil dengan `SELECT ... FOR UPDATE SKIP LOCKED`,
  sehingga poller kedua melewati baris yang sedang dipegang poller pertama dan mengambil baris lain.
- **Mekanisme:** `FOR UPDATE` mengunci baris yang dipilih sampai transaksi selesai. Tanpanya, dua `SELECT` melihat baris
  `sent_at IS NULL` yang sama. Dengan `FOR UPDATE` saja, poller kedua **menunggu** poller pertama selesai, lalu
  mengevaluasi ulang kondisinya: baris yang sudah ditandai dilewati. Hasil benar, tetapi poller bergantian, bukan
  paralel. `SKIP LOCKED` membuat poller kedua langsung mengambil baris lain: benar dan paralel. Harga `SKIP LOCKED`:
  baris yang dilewati bisa terambil dalam urutan berbeda antar poller, jadi urutan global antar batch tidak terjamin
  (K5). Lab memakai pilihan `lab.lock=skip|tunggu|tidak` untuk membandingkan. Cara lain: satu poller aktif lewat
  ShedLock (6-05 K5: satu baris `shedlock` sebagai kunci, instance lain melewati putaran). Bedanya: ShedLock
  membuat **satu** poller jalan sekaligus dan menjaga urutan lebih baik, tetapi kunci bisa habis
  (`lockAtMostFor`) dan tidak menjamin tepat sekali (6-05 K6), jadi consumer tetap harus idempotent. `SKIP LOCKED`
  membiarkan banyak poller paralel dan melindungi per baris. Lab memakai `SKIP LOCKED`; ShedLock tidak dipasang
  di lab ini. Alternatif ketiga: CDC (K3, [B]).
- **Analogi:** Dua kasir mengambil tumpukan nota dari satu meja. Tanpa aturan, keduanya mengambil nota yang sama.
  Dengan `SKIP LOCKED`, nota yang sedang dipegang satu kasir dilewati kasir lain. Analogi ini berhenti di satu titik:
  nota yang dilewati tidak hilang, ia diambil putaran berikutnya oleh siapa pun yang bebas.
- **Contoh konkret:** 300 baris, dua instance, batch 50, jeda 20 ms. `lock=skip`: tepat 300 event. `lock=tunggu`: 300.
  `lock=tidak`: lebih dari 300 event, di referensi 350 sampai 500 (ganda). Event ganda itu bukan kerusakan outbox: hanya consumer idempotent
  yang bisa menahannya, dan di sini consumer-nya tidak ada.
- **Salah kaprah umum:** (1) "`@Scheduled` otomatis hanya jalan di satu instance." Jalan di semua. (2) "Cukup
  `FOR UPDATE`, hasilnya benar." Benar tetapi serial, dan kalau satu poller lambat menunggu broker, yang lain ikut
  tertahan. (3) "`SKIP LOCKED` menjaga urutan." Ia justru melepasnya antar batch. (4) "Dua instance berarti dua
  kali lebih cepat." Kunci database dan broker tetap batasnya.
- **Pendalaman:** [S] Pilihan lain: kolom `diklaim_oleh` dan `diklaim_sampai` (lease) memakai transaksi pendek, kirim
  di luar transaksi. Lebih rumit, `TODO(verify)`. [B] Partisi tabel outbox per poller.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi punya tiga instance dan satu poller per instance tanpa `FOR UPDATE`. Satu order
  menghasilkan satu baris outbox. Berapa event yang bisa terbit, dan apa yang kamu ubah di query?
- **Pertanyaan varian:** Dengan `SKIP LOCKED`, dua event untuk order yang sama ada di batch berbeda dan diambil
  dua poller berbeda. Apa risikonya untuk urutan, dan apa yang mengatasinya?
- **Kriteria tuntas:** Sampai tiga salinan (kisaran satu sampai tiga, tergantung waktu): tambah `FOR UPDATE SKIP LOCKED`
  di query yang membaca dan menandai dalam satu transaksi, atau pastikan hanya satu poller aktif. Consumer tetap
  harus idempotent. Varian: event kedua bisa terbit lebih dulu dari yang pertama; atasi dengan satu poller (urutan
  ketat), atau menjaga urutan per agregat di sisi consumer/versi event (K5).
- **Jawaban keliru yang lazim:** "Naikkan jeda poller supaya tidak bentrok." (hanya mengurangi peluang)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 300 baris outbox, dua instance poller (port `58081` dan `58082`), batch 50.
  Berapa event di topik untuk `lock=skip`, `tunggu`, `tidak`?
- **Perintah:**
  ```
  cd ~/labs/spring/7-09
  nyala > /dev/null; mati
  for lk in skip tidak tunggu; do
    ulang; buat lab-ob > /dev/null
    pm -c "INSERT INTO outbox (aggregate_id, topic, event_type, payload) SELECT 'o-' || g, 'lab-ob', 'OrderUpdated', '{\"n\":' || g || '}' FROM generate_series(1, 300) g"
    nyala --lab.poller=true --lab.poller-batch=50 --lab.poller-ms=20 --lab.lock=$lk > /dev/null
    lagi --lab.poller=true --lab.poller-batch=50 --lab.poller-ms=20 --lab.lock=$lk
    sleep 8
    echo "lock=$lk event di topik=$(jumlah lab-ob) dari 300, belum terkirim=$(pm -tc 'SELECT count(*) FROM outbox WHERE sent_at IS NULL')"
    mati; mati2
  done
  ```
- **Hasil diharapkan:** `lock=skip` `300`, `lock=tidak` lebih dari `300` (di referensi 350 sampai 500; angkanya berubah tiap
  run), `lock=tunggu` `300`. Belum terkirim `0` di ketiganya. Perintah ini butuh `TODO(lab)` penandaan di K3 sudah terisi.
- **Gerbang 2:** Kalau mentee heran `lock=tunggu` juga benar: minta ia menjelaskan apa yang dilakukan poller kedua saat
  menunggu kunci, dan kenapa baris yang sudah ditandai tidak diambil lagi.
