# Debrief

## Jelaskan balik
1. Siapa yang membuka dan menutup transaksi, dan kapan ia tidak ikut campur?
2. Exception mana yang rollback, dan apa arti rollback-only?
3. Kapan `REQUIRES_NEW` layak, dan apa harganya?
4. `@Transactional`, `@Version`, dan `@Lock` masing-masing menjamin apa?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Flash sale: service Spring memeriksa stok, menyimpan order, memanggil gateway
  pembayaran, lalu mengirim email, semuanya dalam satu method `@Transactional`. Stok terjual
  melebihi jumlahnya, pool koneksi habis saat ramai, dan beberapa pelanggan menerima email untuk
  order yang tidak ada." Jelaskan penyebab tiap gejala dan rancang ulang.
- **Kriteria tuntas:** (1) Oversell: baca lalu tulis tanpa penjagaan; atomic `UPDATE`,
  pessimistic, atau `@Version` dengan alasan. (2) Pool: panggilan jaringan di dalam transaksi
  menahan koneksi; pecah menjadi transaksi pendek (pesan/reservasi, bayar di luar, konfirmasi)
  dengan status dan kompensasi. (3) Email: sesudah commit (listener atau outbox). (4) Menyebut
  self-invocation atau batas bean kalau memecah method. (5) Menyebut idempotency pembayaran
  (3-07 K6). TODO(mentor): bobot tiap poin dan batas "cukup".
