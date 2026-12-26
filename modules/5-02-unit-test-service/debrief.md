# Debrief

## Jelaskan balik
1. Dengan kata sendiri: di tes service, apa yang nyata dan apa yang di-mock, dan pertanyaan
   apa yang dijawab level ini? Sebut satu bug yang tidak mungkin ia tangkap.
2. Apa beda stub, spy, fake, dan mock, dan kapan kamu memilih tes state dibanding tes
   interaksi?
3. Kenapa jalur gagal di `bayar` (kompensasi) harus punya tes sendiri, dan apa yang kamu
   tegaskan selain status?
4. Dari Break-it 1: kenapa tes yang penuh `verify(any())` hijau padahal stok bocor, dan
   bagaimana kamu menulis ulang tes itu?
5. Kapan sebuah mock tergolong berlebihan? Beri dua contoh dari modul ini.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim menulis `LayananRefund` yang menghitung nilai refund (potong 10% biaya
  admin kalau lewat 7 hari sejak pembayaran), memanggil `PaymentClient.refund`, lalu
  menandai pesanan `DIBATALKAN` lewat repository. Tesnya me-mock `HitungBiaya`, repository,
  dan `PaymentClient`, dengan `verify` pada tiap panggilan, dan `LocalDate.now()` dipakai di
  service. Tiga hal terjadi. Pertama, refund dipotong 10% pada hari ke-7 tepat padahal aturannya
  mulai hari ke-8. Kedua, setelah refactor yang memindahkan perhitungan ke satu method, empat
  tes merah padahal perilaku sama. Ketiga, laporan bulanan memuat pesanan `DIBATALKAN` yang
  tidak pernah direfund, karena query laporan memakai status yang salah." Untuk tiap kasus:
  kemungkinan penyebab, level tes yang tepat (dan kenapa level lain kurang pas), tes konkret
  pertama yang kamu tulis, dan perubahan desain atau kebiasaan di tim.
- **Kriteria tuntas:** (1) Hari ke-7: batas yang tidak diuji dan jam sistem. Level: unit
  service, `Clock.fixed` di hari ke-7 dan ke-8, assert nilai refund eksplisit. Desain:
  inject `Clock`. (2) Merah setelah refactor: tes mengunci implementasi dan me-mock tipe
  sendiri yang murni. Perbaikan: pakai `HitungBiaya` asli, assert nilai refund dan status
  lewat captor, `verify` hanya `refund(referensi)` dengan argumen eksplisit. (3) Query
  laporan: bug SQL, level repository dengan database nyata (5-04), bukan tes service
  (mock tidak menjalankan query). Tes pertama: dua pesanan beda status, query harus
  mengembalikan yang benar. Tim: aturan "mock hanya batas", `Clock` disuntik, pilih level
  dari jenis bug (K5), dan tes dibuktikan bisa gagal (mutasi). Bonus: menyebut bahwa
  transaksi dan mapping JPA butuh integration test (5-05). TODO(mentor): menyebut
  insiden nyata dari tim bila ada.
