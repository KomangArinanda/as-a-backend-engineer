# Debrief

## Jelaskan balik
1. Kenapa dual-write ke database dan Kafka tidak bisa dibuat atomik, dan dua kerusakan apa yang muncul tergantung
   urutan menulisnya?
2. Apa yang dijamin tabel outbox, di mana jaminan itu bergantung pada transaksi yang sama, dan apa yang tidak ia
   jamin?
3. Kenapa urutan "kirim dulu, tandai sesudahnya" yang dipilih poller, apa harga urutan itu, dan apa yang
   harus benar di consumer sebagai akibatnya?
4. Apa yang terjadi kalau dua poller membaca tabel yang sama, dan apa bedanya `FOR UPDATE` dengan
   `FOR UPDATE SKIP LOCKED`?
5. Kenapa `key = aggregateId` menjaga urutan event satu order, dan apa yang membuat urutan itu hilang walau
   kuncinya benar?
6. Apa bedanya kompensasi dengan rollback, dan kenapa saga hanya konsisten akhirnya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan `loyalti` menerbitkan `PointsAwarded` lewat `@TransactionalEventListener(AFTER_COMMIT)` yang
  memanggil `kafka.send`, dan tim menolak outbox karena 'terlalu rumit'. Setelah dua bulan ada empat keluhan:
  (a) sekitar satu dari seribu order tidak pernah mendapat poin, tanpa error, dan selalu bertepatan dengan deploy;
  (b) setelah mereka mencoba outbox dengan poller di empat instance, event `OrderCancelled` kadang tiba sebelum
  `OrderCreated`; (c) pukul tiga pagi semua poin berhenti masuk, padahal Kafka sehat dan checkout normal;
  (d) refund kadang tercatat dua kali. Jelaskan penyebab tiap keluhan, apa yang kamu ubah, dan apa yang tidak
  bisa dihilangkan oleh perubahan itu."
- **Kriteria tuntas:** (1) (a) Dual-write after-commit: proses mati di antara commit dan `send`, tidak ada catatan
  durable. Solusi: transactional outbox, event ditulis dalam transaksi yang sama. (2) (b) Empat poller tanpa
  koordinasi atau dengan `SKIP LOCKED` menukar urutan antar batch, atau kunci pesan bukan `aggregateId`: pakai satu
  poller aktif (penjadwal terkoordinasi, 6-05), `key = aggregateId`, dan nomor versi agregat yang dicek consumer.
  (3) (c) Baris racun di depan antrean (atau Kafka tidak terjangkau oleh poller saja) menghentikan seluruh outbox:
  tangani per baris, dead-letter, alarm umur baris tertua yang belum terkirim. (4) (d) Outbox at-least-once, event
  refund terbit ganda: consumer idempoten lewat `processed_event` dalam transaksi yang sama dengan efek (7-05), dan
  kompensasi dirancang idempotent. (5) Yang tidak hilang: event bisa terlambat (latensi poller, outbox menumpuk saat
  Kafka mati), event bisa ganda sehingga consumer wajib idempoten, urutan hanya per agregat, dan saga tetap konsisten
  akhirnya (order sempat `PENDING`). TODO(mentor): bobot tiap poin dan batas "cukup".
