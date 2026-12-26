# Debrief

## Jelaskan balik
1. Apa yang dijanjikan `send()` yang sukses pada `acks=0`, `1`, dan `all`, dan di mana kamu melihat
   hasilnya (callback, bukan log)?
2. Bagaimana retry bisa menggandakan event, dan apa yang dilakukan idempotent producer? Apa yang tidak
   dicakupnya?
3. Apa yang naik dan turun saat `linger.ms` dan `batch.size` dinaikkan, dan kapan keduanya tidak berpengaruh?
4. Apa isi amplop event dan kenapa `eventId` harus stabil?
5. Kenapa satu pesan rusak bisa menghentikan consumer, dan apa yang diubah `ErrorHandlingDeserializer`?
6. Perubahan skema mana yang aman, mana yang tidak, dan urutan deploy apa yang kamu pakai?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan `pembayaran` menerbitkan event `PaymentCompleted` ke topik `payment-events`
  dan dibaca layanan `pengiriman` dan `notifikasi`. Ada dua permintaan: (a) kirim event dengan
  latensi serendah mungkin karena puncak kurang lebih 50 event per detik per instance, dan (b) tim
  akuntansi ingin menambah `taxAmount`, mengganti `amount` dari `long` menjadi `decimal` bertipe
  string, dan menghapus `method`. Layanan `notifikasi` dimiliki tim lain yang deploy dua minggu
  sekali. Jelaskan konfigurasi producer yang kamu pilih untuk (a) dan apa yang kamu tolak, lalu
  rencanakan (b) langkah demi langkah, termasuk apa yang terjadi pada event yang sudah ada di topik."
- **Kriteria tuntas:** (1) `acks=all` dan idempotence tetap dipertahankan: latensi diatur lewat
  `linger.ms` kecil (0 sampai 5), bukan lewat `acks=0` atau `1` (yang bisa hilang atau mematikan
  idempotence), dan pada 50 event per detik batch tetap kecil. Menyebut bahwa consumer tetap perlu dedup
  lewat `eventId`. (2) Menambah `taxAmount` aman dan dilakukan bertahap. Mengubah `amount` menjadi string
  dan menghapus `method` merusak: pakai field atau `type` baru (`amountDecimal`) dengan dual-publish,
  `version` dinaikkan, consumer diperbarui lebih dulu, dan field lama dideprecate lalu dihapus
  sesudah semua consumer pindah. (3) Menyebut dua minggu dari tim `notifikasi` menentukan jadwal
  penghapusan field lama. (4) Event lama tetap berbentuk lama selama masih dalam retensi, jadi
  consumer harus membaca keduanya. (5) Menyebut `ErrorHandlingDeserializer` agar satu event
  yang tidak cocok tidak menghentikan consumer, dan DLQ di 7-06. TODO(mentor): bobot tiap poin dan
  batas "cukup".
