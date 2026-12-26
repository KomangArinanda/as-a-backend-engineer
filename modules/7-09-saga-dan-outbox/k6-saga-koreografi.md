# K6. Saga koreografi dan kompensasi [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saga memecah satu proses bisnis lintas layanan (checkout: Order, Payment, Inventory) menjadi rangkaian
  transaksi lokal. Tiap layanan menyelesaikan transaksi database sendiri, lalu menerbitkan event yang memicu
  langkah berikutnya. Tidak ada transaksi yang membentang di semua layanan. Kalau satu langkah gagal, langkah
  yang sudah sukses dibatalkan oleh **kompensasi**: transaksi baru yang membalik efeknya secara bisnis, bukan rollback.
  Di koreografi, tiap layanan bereaksi ke event layanan lain tanpa pengatur pusat.
- **Mekanisme:** Alur lab: `OrderCreated` (topik `lab-saga-order`) memicu pembayaran (`bayar`), yang menulis
  `PaymentCompleted` atau `PaymentFailed` ke outbox (`lab-saga-payment`). `PaymentCompleted` memicu inventory
  (`reservasi`) yang menerbitkan `InventoryReserved` (`lab-saga-inventory`). Layanan order (`perbaruiOrder`) mendengar
  `InventoryReserved` lalu mengubah order jadi `CONFIRMED`, dan mendengar `PaymentFailed` lalu mengubahnya jadi
  `CANCELLED` (kompensasi). Tiap method satu transaksi: cek `processed_event` (consumer idempoten, versi minimal dari
  7-05), efek bisnis, tulis event berikut ke outbox, commit, baru `ack` (7-04). Order sempat `PENDING`: saga
  konsisten **akhirnya** (eventually consistent), bukan seketika, dan tidak punya isolasi: keadaan antara terlihat
  oleh pembaca lain. Kompensasi harus idempotent (bisa terbit dua kali) dan tidak boleh gagal permanen tanpa
  jejak. Koreografi cocok untuk alur pendek. Alur panjang dengan banyak cabang lebih mudah dilacak dengan orkestrator
  (layanan yang memerintah tiap langkah): [B].
- **Analogi:** Estafet: tiap pelari menyerahkan tongkat ke pelari berikutnya tanpa wasit di tengah. Kalau satu pelari
  jatuh, pelari sebelumnya tidak bisa "membatalkan" lari yang sudah ditempuh, ia hanya bisa mengirim pelari
  lain untuk mengembalikan tongkat. Analogi ini berhenti di satu titik: tongkat estafet tidak bisa terbit dua kali.
- **Contoh konkret:** Pelanggan `c-1`: order jadi `CONFIRMED`. Pelanggan `c-gagal` (selalu ditolak): `PaymentFailed`,
  order jadi `CANCELLED`, tidak ada reservasi stok. Event kompensasi di sini hanya satu langkah karena stok belum
  diambil. Kalau inventory yang gagal setelah pembayaran sukses, kompensasinya refund (soal di Debrief).
- **Salah kaprah umum:** (1) "Saga adalah transaksi terdistribusi yang rollback otomatis." Tidak ada rollback, ada
  kompensasi yang kamu tulis. (2) "Kompensasi mengembalikan keadaan persis seperti semula." Hanya secara bisnis:
  email "order dibuat" sudah terkirim. (3) "Tiap layanan menulis ke database dan Kafka langsung." Itu K1 lagi:
  tiap layanan butuh outbox. (4) "Koreografi tidak perlu dilacak." Tanpa `eventId` dan `orderId` di log dan trace
  (7-08), alur sulit dibaca.
- **Pendalaman:** [S] Timeout langkah: order yang `PENDING` terlalu lama perlu pembatalan terjadwal. [B] Orkestrasi
  saga, state machine, dan state saga disimpan di tabel.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pembayaran sukses, lalu layanan order mati dan baru hidup dua jam kemudian. Apa yang terjadi pada
  event, status order, dan pelanggan, dan apa yang tidak boleh terjadi?
- **Pertanyaan varian:** Event `PaymentFailed` sampai dua kali ke layanan order. Apa yang menjaga status tetap benar,
  dan apa yang terjadi kalau `processed_event` tidak ada tetapi `UPDATE ... SET status = 'CANCELLED'` yang dipakai?
- **Kriteria tuntas:** Event menunggu di topik (consumer group menyimpan offset), order tetap `PENDING`, saga
  lanjut saat hidup lagi; tidak boleh: event hilang atau langkah dijalankan ulang secara ganda dengan efek ganda.
  Varian: `processed_event` membuat kedua salinan satu efek; di kasus ini `SET status = 'CANCELLED'` sendiri
  idempotent, tetapi kompensasi refund tidak, jadi dedup tetap wajib.
- **Jawaban keliru yang lazim:** "Order rollback otomatis kalau pembayaran gagal."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua order: `c-1` dan `c-gagal`. Status akhir keduanya sebelum dan sesudah
  kompensasi diisi? Berapa baris `pembayaran` dan `reservasi`?
- **Perintah:**
  ```
  cd ~/labs/spring/7-09
  ulang; nyala --lab.poller=true --lab.saga=true
  api "/pesan?id=s-1&pelanggan=c-1" -X POST; api "/pesan?id=s-2&pelanggan=c-gagal" -X POST; sleep 8
  for o in s-1 s-2; do echo "$o: $(api /order/$o)"; done
  sed -i.bak 's|{ /\* TODO(lab).*\*/ }|ubahStatus(id, "CANCELLED");|' $S/SagaService.java
  ulang; nyala --lab.poller=true --lab.saga=true
  api "/pesan?id=s-1&pelanggan=c-1" -X POST; api "/pesan?id=s-2&pelanggan=c-gagal" -X POST; sleep 8
  for o in s-1 s-2; do echo "$o: $(api /order/$o)"; done
  pm -c "SELECT aggregate_id, event_type FROM outbox ORDER BY id"
  pm -c "SELECT order_id, status FROM pembayaran ORDER BY id" -c "SELECT order_id FROM reservasi"
  mati
  ```
- **Hasil diharapkan:** Sebelum kompensasi: `s-1: CONFIRMED`, `s-2: PENDING` (saga macet di langkah terakhir, tanpa
  error). Sesudah: `s-2: CANCELLED`. Outbox: `s-1` punya `OrderCreated`, `PaymentCompleted`, `InventoryReserved`; `s-2`
  punya `OrderCreated`, `PaymentFailed`. `pembayaran`: `s-1|PAID`, `s-2|DITOLAK`. `reservasi`: hanya `s-1`. Perintah ini
  butuh `TODO(lab)` di K2 dan K3 sudah terisi.
- **Fakta tambahan (diverifikasi, slot uji):** Setelah `processed_event` untuk `s-1` dan `s-2`: `g-pay|2`, `g-inv|2`, `g-ord|3`
  (`g-ord` mencatat tiap event yang ia terima walau tidak mengubah apa-apa). Saga yang macet di tengah: bila `PaymentCompleted`
  memuat `order_id` (bukan `orderId`), `reservasi` gagal `null value in column "order_id"`, `DefaultErrorHandler` mencoba sepuluh
  kali lalu mencatat `Backoff ... exhausted for lab-saga-payment-1@0`; order tetap `PENDING`, `pembayaran` `PAID`, `g-inv` tidak
  muncul di `processed_event`, dan `kafka-consumer-groups --describe --group g-inv` menampilkan `CURRENT-OFFSET -` dan `LAG -`
  (belum ada offset yang di-commit), bukan angka lag. Memasukkan salinan `PaymentCompleted` yang sudah diperbaiki (`eventId` sama)
  ke outbox membuat order `CONFIRMED` (grup lain tidak memprosesnya dua kali). Menjalankan ulang aplikasi memunculkan `exhausted`
  sekali lagi untuk record lama sebelum record baru diproses. Penanganan record gagal: 7-06.
- **Gerbang 2:** Kalau mentee mengira `s-2` sudah `CANCELLED` tanpa kode: minta ia menunjuk siapa yang mengubah
  status, dan kenapa `PENDING` yang menggantung tidak menimbulkan error.
