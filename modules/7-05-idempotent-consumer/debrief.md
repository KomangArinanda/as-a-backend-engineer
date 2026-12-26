# Debrief

## Jelaskan balik
1. Dari mana duplikat datang pada consumer at-least-once, dan kenapa `acknowledge()` sesudah commit tidak
   menghilangkannya?
2. Apa kunci dedup yang benar, kenapa `consumer_group` ikut di dalamnya, dan kenapa `offset` bukan pilihan?
3. Urutkan: `BEGIN`, dedup, efek, `COMMIT`, `acknowledge()`. Apa yang terjadi kalau JVM mati di tiap titik, dan apa yang
   terjadi kalau dedup ada di transaksi lain?
4. Kenapa `ON CONFLICT DO NOTHING` aman saat dua consumer berlomba, dan apa bedanya dengan `SELECT` lalu `INSERT`?
5. Apa dua syarat retensi tabel dedup, dan apa yang terjadi kalau baris dihapus terlalu cepat?
6. Kapan kamu tidak butuh tabel dedup sama sekali, dan syarat apa yang sering dilupakan?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan `penagihan` membaca `payment-events` (4 partisi, dua pod). Tiap event membuat satu invoice di
  database dan memanggil API gateway pembayaran untuk menagih kartu. Ada tiga keluhan: (a) setelah deploy, beberapa
  pelanggan ditagih dua kali, invoice-nya tetap satu; (b) satu pelanggan punya invoice tetapi tidak pernah ditagih, tanpa
  error; (c) tim finance me-replay satu bulan event untuk membuat laporan dan tabel dedup ikut dibersihkan 'supaya cepat'.
  Jelaskan penyebab tiap keluhan, rancangan yang kamu pilih, dan apa yang tidak bisa dijamin database."
- **Kriteria tuntas:** (1) (a) Pemanggilan gateway ada di luar transaksi database: dedup dan invoice sekali, tagihan dua
  kali kalau crash terjadi setelah panggilan tetapi sebelum commit. Kirim `Idempotency-Key` dari `eventId` ke gateway, atau
  catat niat tagih dulu di tabel (outbox, 7-09) dan kirim dari proses terpisah. (2) (b) Dedup atau status invoice di
  transaksi lain dari efek tagih, atau `acknowledge()` sebelum proses: catatan ada, efek tidak. Satu transaksi untuk dedup
  dan invoice, dan tagih dicoba ulang dari status invoice. (3) (c) Retensi dedup harus lebih panjang dari jendela replay
  yang direncanakan. Replay laporan sebaiknya memakai group terpisah dan efek baca-saja, bukan consumer yang sama.
  (4) Yang tidak dijamin database: efek ke sistem luar. Itu butuh kunci idempotensi di pihak penerima. (5) Bonus:
  dua pod menerima salinan di dua partisi: `UNIQUE` dengan `ON CONFLICT`, bukan `SELECT` dulu. `TODO(mentor)`: bobot tiap
  poin dan batas "cukup".
