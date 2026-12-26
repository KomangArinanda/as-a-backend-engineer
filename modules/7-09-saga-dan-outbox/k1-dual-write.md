# K1. Dual-write: database dan Kafka tidak commit bersama [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Dual-write artinya satu aksi bisnis menulis ke dua sistem yang tidak berbagi transaksi: database dan
  Kafka. Tidak ada commit atomik di antara keduanya. Apa pun urutannya, ada jendela waktu di mana satu sistem
  sudah berubah dan yang lain belum. Hasilnya salah satu dari dua kerusakan: event untuk data yang tidak pernah
  ada, atau data yang tidak pernah diumumkan.
- **Mekanisme:** Ada dua urutan. (1) Kirim di dalam transaksi, sebelum commit: kalau commit gagal atau method
  melempar exception sesudah `send`, database rollback tetapi Kafka sudah menerima event. Itu event "bohong": layanan
  lain menagih order yang tidak ada. `KafkaTemplate.send` tidak ikut rollback Spring, karena Kafka bukan resource
  transaksi di sini. (2) Kirim sesudah commit (pola after-commit dari 4-08 K6): kalau JVM mati, di-deploy, atau
  broker tidak terjangkau tepat sesudah commit, order ada tetapi event tidak pernah terbit, dan tidak ada
  yang tahu karena tidak ada exception yang bisa dibaca siapa pun. Mengulang kirim tidak menolong kalau prosesnya sudah
  mati: ingatan "event ini belum terkirim" hanya ada di memori. `acks=all` dan idempotent producer (7-03) menjaga
  pengiriman setelah `send` dipanggil, bukan jarak antara commit dan `send`.
- **Analogi:** Mentransfer uang dengan dua slip terpisah di dua loket tanpa petugas yang menyatukan. Kalau loket
  kedua tutup setelah loket pertama mencap, uang keluar tetapi tidak masuk. Analogi ini berhenti di satu titik:
  slip bisa dicari ulang di loket pertama, sedangkan event yang tidak pernah ditulis tidak meninggalkan bekas.
- **Contoh konkret:** `OrderService.pesan` punya tiga mode. `langsung`: `send` di dalam transaksi lalu `gagal=true`
  memicu rollback. `setelah`: `send` sesudah commit, dan `crash=true` mematikan JVM tepat sesudah commit
  (`Runtime.halt`, bukan pola produksi: ia meniru deploy atau OOM di jendela itu).
- **Salah kaprah umum:** (1) "Kirim di akhir method, jadi aman." Method yang sama bisa gagal di commit, dan proses
  bisa mati sesudah commit. (2) "Pakai retry." Retry hanya hidup selama proses hidup. (3) "`@Transactional` pada
  method yang memanggil `send` membuat keduanya atomik." Hanya database yang ikut. (4) "Transaksi Kafka
  (`transactional.id`) menyelesaikannya." Itu membuat tulisan antar-topik Kafka atomik, bukan database plus Kafka.
- **Pendalaman:** [S] Dengan `send(...).join()` di dalam transaksi, koneksi database ikut ditahan selama
  menunggu broker. [B] Two-phase commit (XA) secara teori menyatukan keduanya, jarang dipakai dengan Kafka.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan menambah `@Retryable` tiga kali pada seluruh method `pesan` (mode `langsung`: `send` di dalam
  transaksi). Percobaan pertama gagal di commit, percobaan kedua sukses. Apa isi database dan topik sesudahnya, dan
  apa yang dilakukan layanan pembayaran?
- **Pertanyaan varian:** Method `pesan` tidak menulis ke Kafka, tetapi memanggil layanan HTTP `notifikasi` sesudah
  commit. Apakah masalah K1 berlaku, dan bagian mana dari K1 yang khusus Kafka dan tidak ikut berlaku?
- **Kriteria tuntas:** (1) Satu order, dua event di topik dengan `eventId` berbeda (setiap percobaan membuat `eventId`
  baru): retry mengubah event hantu menjadi event ganda; pembayaran menagih dua kali kalau consumer tidak membuang
  salinan (lab: dua baris `d-5|PAID`). (2) Varian: berlaku, karena dua sistem tanpa transaksi bersama
  selalu punya jendela commit lalu mati sebelum panggilan kedua, dan panggilan HTTP juga tidak meninggalkan catatan
  durable. Yang khusus Kafka: `acks`, idempotent producer, dan perilaku `Future` (7-03).
- **Jawaban keliru yang lazim:** "Retry membereskan event hantu." (ia menggandakannya); "Taruh `send` di `finally`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Mode `langsung` dengan `gagal=true`: ada order di database? ada event di
  topik? Mode `setelah` dengan `crash=true`: ada order? ada event baru di topik?
- **Perintah:**
  ```
  cd ~/labs/spring/7-09
  ulang; buat lab-dw 1
  nyala
  api "/pesan?id=d-1&mode=langsung&topik=lab-dw&gagal=true" -X POST
  echo "order: $(api /order/d-1)   event di topik: $(jumlah lab-dw)"
  api "/pesan?id=d-2&mode=setelah&topik=lab-dw&crash=true" -X POST; sleep 1
  pm -c "SELECT order_id, status FROM orders"
  echo "event di topik: $(jumlah lab-dw)"
  mati
  ```
- **Hasil diharapkan:** Baris pertama `galat IllegalStateException: commit dibatalkan`, lalu `order: TIDAK ADA   event di
  topik: 1` (event hantu untuk `d-1`). Panggilan kedua tidak mengembalikan apa pun (JVM mati, `curl` diam).
  `pm` mencetak `d-2|PENDING` dan topik tetap `1`: order `d-2` ada, event-nya tidak pernah terbit.
- **Fakta tambahan (diverifikasi, slot uji):** Dengan `--lab.saga=true`, `d-1` mode `langsung` + `gagal=true`
  menghasilkan baris `pembayaran` `d-1|PAID` padahal `/order/d-1` menjawab `TIDAK ADA`. Mode `setelah` + `gagal=true`:
  tidak ada event dan tidak ada pembayaran. Mode `setelah` + `crash=true`, sesudah aplikasi hidup lagi: `d-2|PENDING`
  tanpa event dan tanpa pembayaran, tidak ada yang berubah sendiri. Mode `langsung` dua kali untuk id yang sama
  (gagal lalu sukses): satu order, dua event, dua baris `pembayaran`.
- **Gerbang 2:** Kalau mentee memprediksi `d-1` ada di database: minta ia membaca `OrderService.pesan` dan
  menunjuk baris `send` dan baris yang melempar exception, lalu menjelaskan siapa yang membatalkan yang mana.
