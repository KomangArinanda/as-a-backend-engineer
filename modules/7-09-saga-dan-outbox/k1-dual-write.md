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
- **Pertanyaan:** Method `pesan` menyimpan order, lalu memanggil `send`, lalu return. Sebutkan dua kejadian
  berbeda yang masing-masing membuat database dan Kafka tidak sepakat, dan apa yang dilihat layanan pembayaran
  pada tiap kejadian.
- **Pertanyaan varian:** Tim memindahkan `send` ke `@TransactionalEventListener(AFTER_COMMIT)` dan menambah
  retry tiga kali. Kejadian mana yang sudah teratasi, dan mana yang belum?
- **Kriteria tuntas:** (1) `send` sebelum commit lalu exception atau commit gagal: Kafka punya event, database
  tidak ada order; pembayaran memproses order hantu. (2) Commit lalu proses mati sebelum `send`: order ada,
  event tidak ada; pembayaran tidak pernah tahu. (3) Varian: after-commit menghilangkan kejadian pertama,
  tetapi kejadian kedua tetap ada karena retry tidak selamat dari proses yang mati, dan tidak ada tempat
  durable yang mencatat "event ini belum terkirim".
- **Jawaban keliru yang lazim:** "Taruh `send` di `finally`." (mengirim juga saat rollback)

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
- **Gerbang 2:** Kalau mentee memprediksi `d-1` ada di database: minta ia membaca `OrderService.pesan` dan
  menunjuk baris `send` dan baris yang melempar exception, lalu menjelaskan siapa yang membatalkan yang mana.
