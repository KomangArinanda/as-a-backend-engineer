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
- **Skenario:** "Tim menambah `POST /orders/{id}/kirim`: aplikasi memesan penjemputan ke API kurir
  lalu menyimpan nomor resi. Tiga keluhan. Pertama, saat kurir lambat, pengguna menekan tombol lagi
  dan dua kurir datang untuk satu paket, padahal tes hijau (hanya stub sukses). Kedua, tes kurir
  hijau siang hari dan merah tiap malam saat sandbox kurir dipelihara. Ketiga, rekan mengusulkan
  40 kombinasi format alamat diuji lewat integration test."
  Untuk tiap keluhan: dugaan penyebab, level tes yang tepat, tes konkret pertama yang kamu tulis,
  dan kebiasaan tim yang diubah.
- **Kriteria tuntas:** (1) Pesanan ke kurir tidak membawa pengenal yang tetap per order (atau
  aplikasi tidak menolak permintaan kedua). Integrasi: stub lambat melewati timeout, panggil `kirim`
  dua kali, tegaskan semua request membawa pengenal yang sama (atau hanya satu request), dan isi
  database. Menyadari bahwa permintaan bersamaan butuh penjagaan di database atau di kurir, bukan
  hanya `if` di kode. (2) Alamat kurir masih menunjuk sandbox: arahkan ke WireMock lewat
  `@DynamicPropertySource`; cek sandbox hidup pindah ke automation API atau monitoring (5-06).
  (3) Validasi format diuji di unit test atau slice web; integrasi cukup satu atau dua kasus wakil.
  Tim: pihak luar selalu di-stub di tes integrasi, dan tiap outbound baru punya tes lambat dan
  tes gagal. TODO(mentor): sebut insiden nyata dari tim bila ada.
