# Debrief

## Jelaskan balik
1. Apa yang terjadi pada record sehat di belakang satu record yang gagal dengan blocking retry, dan dari mana
   "kurang lebih lima detik" di 7-04 dan 7-05 berasal?
2. Apa beda kegagalan sementara dan permanen, dan bagaimana `DefaultErrorHandler` memperlakukan masing-masing?
   Kenapa backoff tanpa batas waktu berbahaya?
3. Apa yang dilakukan `DeadLetterPublishingRecoverer`, header apa yang ia tambahkan, dan kenapa partisi DLQ harus
   minimal sama dengan asal?
4. Apa yang terjadi pada offset record terakhir yang dipindahkan ke DLQ dengan ack manual, dan apa gejalanya?
5. Apa yang dibayar `@RetryableTopic` untuk menghindari head-of-line blocking, dan kapan itu tidak boleh dipakai?
6. Urutkan: baca DLQ, kelompokkan, perbaiki penyebab, redrive. Kenapa redrive aman dua kali dan kapan ia dilarang?
7. Kapan kamu me-reset offset sebuah group, apa syaratnya, dan apa yang menjaga efek tidak ganda?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan `notifikasi` membaca `order-events` (6 partisi, tiga pod) dan memanggil API SMS pihak ketiga. Tiga
  laporan: (a) setiap kali API SMS lambat selama dua menit, semua notifikasi terlambat dua menit padahal hanya sebagian
  yang gagal. (b) Senin pagi DLQ berisi 3.000 record dengan tiga kelas exception berbeda dan tidak ada yang tahu apakah
  boleh dikirim ulang. (c) Setelah 'perbaikan' yang me-redrive seluruh DLQ, pelanggan menerima SMS ganda dan sebagian
  record muncul di DLQ lagi. Jelaskan penyebab tiap laporan, rancangan retry dan DLQ yang kamu pilih, dan apa yang tidak
  bisa dijamin database."
- **Kriteria tuntas:** (1) (a) Blocking retry dengan jeda panjang menahan partisi: hentikan retry panjang di jalur utama,
  pakai backoff pendek untuk gangguan singkat dan retry topic atau circuit breaker untuk gangguan panjang, dengan sadar
  bahwa urutan per key bisa berubah. (2) (b) Triage per `exception-cause-fqcn`: sementara dan sudah pulih, redrive
  bertahap. Bug consumer, perbaiki lalu redrive. Data salah dari producer, jangan redrive. Runbook, pemilik, dan alarm
  jumlah DLQ. (3) (c) Redrive tanpa menyaring menghidupkan poison pill dan mengirim ulang efek ke sistem luar. Dedup
  7-05 menjaga efek database, bukan SMS: kirim `Idempotency-Key` dari `eventId` ke penyedia SMS atau catat niat kirim
  di tabel (outbox, 7-09). (4) Retry hanya untuk exception yang layak, backoff berbatas, DLQ dengan partisi cukup dan
  `commitRecovered`. (5) Yang tidak dijamin: efek ke sistem luar dan urutan pada retry topic. `TODO(mentor)`: bobot tiap
  poin dan batas "cukup".
