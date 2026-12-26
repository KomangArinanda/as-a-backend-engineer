# Debrief

## Jelaskan balik
1. Apa beda position dan committed offset, di mana yang kedua disimpan, dan apa yang dipakai consumer saat
   restart?
2. Kenapa `concurrency` di atas jumlah partisi tidak menambah kecepatan, dan group lain mempengaruhi offset
   group kamu atau tidak?
3. Di mana kamu memanggil `acknowledge()`, apa yang hilang atau ganda kalau JVM mati tepat di sebelum dan
   sesudahnya, dan apa bedanya `BATCH` dengan `RECORD` untuk jumlah ganda?
4. Apa yang terjadi di log saat consumer kedua bergabung (eager dan cooperative), dan kapan `lost` muncul?
5. Apa dua cara consumer dikeluarkan dari group, dan setting mana yang menangani masing-masing?
6. Apa yang dilakukan `SIGTERM`, `immediate-stop`, dan `SIGKILL` pada record yang sedang diproses?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan `pengiriman` membaca `payment-events` (6 partisi) dengan tiga instance, masing-masing
  `concurrency=2`. Tiap event memanggil API kurir yang biasanya 200 ms, kadang 20 detik. Ada empat keluhan:
  (a) kurir kadang menerima permintaan yang sama dua kali; (b) tiap rolling deploy pengiriman macet beberapa
  detik berkali-kali; (c) sesekali satu instance 'berputar' tanpa maju dan lag naik; (d) orkestrator
  menghentikan pod setelah 10 detik dan sebagian event diulang. Jelaskan penyebab tiap keluhan,
  konfigurasi yang kamu ubah, dan apa yang tidak bisa dihilangkan oleh konfigurasi."
- **Kriteria tuntas:** (1) (a) Ganda wajar pada at-least-once: crash atau rebalance di antara selesai dan
  commit. Persempit dengan ack per record sesudah proses (`manual_immediate`), tetapi tidak hilang: kurir
  perlu kunci idempotensi dari `eventId` (7-05), dan jangan ack sebelum proses. (2) (b) Eager rebalance
  tiap instance masuk atau keluar: `CooperativeStickyAssignor` dan atau static membership. (3) (c) `max.poll.records`
  x 20 detik terburuk melebihi `max.poll.interval.ms`: kecilkan `max.poll.records`, beri timeout ke API kurir,
  dan naikkan batas dengan sadar. (4) (d) `SIGTERM` menunggu seluruh batch: `immediate-stop=true`, batch
  kecil, dan grace period lebih panjang dari record terlama atau timeout pemanggilan. (5) Delapan thread
  untuk enam partisi: paling banyak enam bekerja, dan `concurrency` bukan jalan keluar. (6) Yang tidak
  hilang oleh konfigurasi: ganda pada crash, sehingga pemrosesan harus idempotent, dan record yang gagal terus
  (7-06). TODO(mentor): bobot tiap poin dan batas "cukup".
