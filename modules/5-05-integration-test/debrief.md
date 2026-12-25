# Debrief

## Jelaskan balik
1. Dengan kata sendiri: di tes integrasi, apa yang nyata dan apa yang di-mock, dan pertanyaan
   apa yang dijawab level ini? Sebut satu bug yang tidak mungkin ia tangkap.
2. Kenapa `@Transactional` di tes slice data benar, tetapi di tes integrasi dengan port acak
   menyesatkan? Sebut dua akibat konkret.
3. Bagaimana klien diarahkan ke WireMock tanpa mengubah kode produksi, dan kenapa nilainya tidak
   boleh ditulis permanen di `application.properties`?
4. Apa bedanya stub dan verify, dan kenapa tes gateway sukses yang hanya menstub bisa tetap
   hijau saat header penting hilang?
5. Dari Break-it 1: kenapa tes service dengan Mockito hijau pada kode yang `@Transactional`-nya
   tidak aktif, dan asersi apa di tes integrasi yang membuatnya merah?
6. Kenapa 4xx dan respons rusak tidak dicoba ulang, dan apa risiko mencoba ulang tagihan
   tanpa `Idempotency-Key`?
7. Kenapa jumlah tes integrasi sengaja sedikit, dan bagaimana kamu memilih jalur mana yang diuji?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim menambah pengiriman email konfirmasi lewat layanan SMTP setelah checkout
  sukses, dipanggil dari `OrderService.checkout` yang sama. Tes baru ditulis dengan `@Transactional`
  di kelas dan `@MockitoBean` untuk `EmailSender`, supaya cepat. Tiga hal terjadi. Pertama,
  di produksi order tersimpan dan pembayaran tertagih, tetapi `checkout` melempar exception
  karena SMTP mati, sehingga transaksi di-rollback dan pelanggan sudah ditagih tanpa order.
  Kedua, tes baru hijau, dan suite integrasi sekarang makan tiga kali lebih lama. Ketiga, satu tes
  memanggil SMTP staging sungguhan dan gagal tiap malam."
  Untuk tiap kasus: kemungkinan penyebab, level tes yang tepat (dan kenapa level lain kurang pas),
  tes konkret pertama yang kamu tulis, dan perubahan kebiasaan di tim.
- **Kriteria tuntas:** (1) Efek samping pihak luar di dalam transaksi bersama: kegagalannya
  menggulung data yang sudah di-commit di sistem lain (tagihan). Level integrasi: stub SMTP gagal,
  tegaskan apakah order dan tagihan konsisten. Perbaikan desain: kirim email sesudah commit atau lewat
  outbox (7-05), jangan di dalam transaksi bayar. `@Transactional` di tes dan `@MockitoBean`
  menutupi persis kegagalan ini, karena tidak ada commit sungguhan dan outbound dianggap sukses.
  (2) `@MockitoBean` membuat konteks baru per kombinasi, jadi suite melambat. Ganti dengan
  stub di level HTTP/SMTP yang bisa dipakai bersama, dan satu konfigurasi. (3) Layanan sungguhan
  membuat tes bergantung jaringan: ganti dengan server tiruan (WireMock atau server SMTP uji)
  dan pindahkan pemeriksaan "SMTP staging hidup" ke automation API atau monitoring (5-06).
  Tim: aturan "hanya pihak luar yang di-mock", tanpa `@Transactional` di tes integrasi, dan
  satu tes per kegagalan outbound yang berarti. Bonus: menyebut bahwa tagihan ganda butuh
  rekonsiliasi dan idempotency, bukan tes saja. TODO(mentor): menyebut insiden nyata dari tim bila ada.
