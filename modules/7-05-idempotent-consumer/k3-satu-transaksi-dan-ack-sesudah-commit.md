# K3. Satu transaksi dengan efek bisnis, ack sesudah commit [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Catatan dedup dan efek bisnis harus **commit bersama atau batal bersama**: satu transaksi database.
  Urutannya: `BEGIN`, sisipkan `processed_event`, tulis efek, `COMMIT`, baru `acknowledge()`. Kalau catatan dedup
  di transaksi lain, ada jendela di mana catatan sudah tercatat dan efek belum terjadi. Di jendela itu event hilang
  tanpa jejak, karena pengiriman ulang akan dianggap duplikat. Ini koreksi untuk draf lama yang memakai Redis
  `SET NX` sebelum memproses: Redis dan database tidak bisa commit bersama.
- **Mekanisme:** `@Transactional` di `PemrosesEvent.proses` (4-08 K1) membuka satu transaksi untuk `INSERT` dedup
  dan `INSERT` efek. Exception di mana pun membatalkan keduanya, jadi tidak ada catatan tanpa efek. Tiga cara
  salah yang pernah terjadi. (1) Dedup di bean lain dengan `REQUIRES_NEW` (4-08 K3): ia commit sendiri dan
  tidak ikut rollback. (2) Lupa `@Transactional`, atau memanggil method transaksional lewat `this` (4-08 K4): tiap
  statement commit sendiri-sendiri. (3) `acknowledge()` sebelum commit: crash menghilangkan record, at-most-once
  (7-04 K3). Titik gagal dengan urutan benar: sebelum commit, rollback dan record datang lagi, efek sekali. Sesudah
  commit sebelum ack, record datang lagi, dedup menolaknya. Sesudah ack, selesai. Efek non-database (HTTP ke
  kurir, email) tidak ikut transaksi: beri `Idempotency-Key` ke pihak itu atau pakai outbox (7-09).
- **Analogi:** Menyetor uang sambil menyobek slip antrean: kalau slip disobek dulu lalu mesin setor macet,
  nasabah dianggap sudah dilayani. Dua langkah wajib jadi satu gerakan. Analogi ini berhenti di satu titik: mesin
  setor yang macet bisa dicoba lagi hari itu juga, sedangkan event yang sudah ditandai selesai tidak ada yang
  memeriksanya lagi.
- **Contoh konkret:** 5 order, order ketiga selalu gagal di efek. Dedup terpisah: `fulfillment=4`, `dedup=5`,
  offset ter-commit 5 dari 5, tidak ada baris `ERROR`: percobaan ulang melihat "sudah diproses" dan lolos.
  Satu transaksi: `fulfillment=4`, `dedup=4`, order ketiga tetap bisa diproses ulang setelah penyebabnya diperbaiki.
- **Salah kaprah umum:** (1) "Dedup di Redis lebih cepat, jadi lebih baik." Cepat tetapi tidak atomik dengan database:
  `SET NX` sukses lalu proses gagal membuat event hilang. (2) "`REQUIRES_NEW` aman karena jelas
  terpisah." Justru itu bocornya. (3) "Kalau `acknowledge()` sesudah commit, tidak perlu dedup." Jendela di antara
  commit dan ack tetap ada (K1). (4) "Transaksi itu sudah cukup menjamin sekali saja." Ia menjamin catatan dan efek
  konsisten, bukan bahwa pesan datang sekali.
- **Pendalaman:** [S] Kalau efek ada di database lain, transaksi tidak mencakup keduanya: pakai outbox atau
  kunci idempotensi di pihak penerima. [B] `ON CONFLICT` dan isolation level: `READ COMMITTED` sudah cukup karena
  `UNIQUE` yang memutuskan (K4).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim memindahkan catatan dedup ke method `@Transactional(propagation = REQUIRES_NEW)` "supaya
  tidak ikut rollback". Seminggu kemudian satu order tidak dipenuhi dan log bersih. Jelaskan urutan kejadiannya.
- **Pertanyaan varian:** `acknowledge()` ada di dalam method `@Transactional`, sebelum method kembali. Apa yang
  terjadi kalau `COMMIT` gagal (mis. constraint lain dilanggar)?
- **Kriteria tuntas:** Catatan dedup commit, efek gagal dan rollback. Percobaan ulang atau redrive menemukan
  catatan dan melewati event itu: efek tidak pernah terjadi. Satu transaksi menggagalkan keduanya dan event
  bisa dicoba lagi. Varian: `acknowledge()` sudah commit offset sebelum database commit, jadi `COMMIT` gagal berarti
  record dianggap selesai padahal efek tidak ada (hilang). `acknowledge()` hanya setelah method transaksional
  kembali.
- **Jawaban keliru yang lazim:** "Tambahkan `try/catch` supaya efeknya diulang di catch."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua percobaan. (a) `unique` dengan mati paksa sebelum commit
  (`--lab.crash-titik=sebelum`). (b) Order ketiga dari lima selalu gagal, dedup `terpisah` lawan `unique`. Berapa
  baris `fulfillment` dan `processed_event`, dan apakah ada `ERROR` di log?
- **Perintah:**
  ```
  cd ~/labs/spring/7-05
  nyala > /dev/null; mati
  sh $A/crash.sh k3a --lab.dedup=unique --lab.crash-titik=sebelum
  buat lab-k3 1; nyala > /dev/null; kirim lab-k3 5; mati
  for m in terpisah unique; do
    kosong; nyala --lab.konsumen=true --lab.topik=lab-k3 --lab.group=g-k3-$m --lab.dedup=$m --lab.gagal-order=o-00003 > /dev/null
    sleep 12; echo "== $m"; hasil; grep -c MASUK app.log; grep -c ' ERROR ' app.log; grup g-k3-$m | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5}'; mati
  done
  ```
- **Hasil diharapkan:** (a) `fulfillment=20 dedup=20`, tidak ada baris ganda: transaksi batal, order ke-7 datang lagi
  dan diproses sekali. (b) `terpisah`: `fulfillment=4 dedup=5`, `MASUK` kurang lebih 6, `ERROR` 0, `committed: 5 dari 5`.
  `unique`: `fulfillment=4 dedup=4`, `MASUK` kurang lebih 14 (sepuluh percobaan untuk order gagal), `ERROR` 1 (`Backoff ...
  exhausted`), `committed: 5 dari 5`. Record yang gagal terus dilewati di kedua mode: 7-06 mengganti ini dengan DLQ.
- **Gerbang 2:** Kalau mentee menyimpulkan `terpisah` "lebih baik karena tanpa ERROR": minta ia menjumlahkan
  `fulfillment` dan membandingkannya dengan `dedup`, lalu menjelaskan apa yang terjadi kalau order ketiga dikirim ulang.
