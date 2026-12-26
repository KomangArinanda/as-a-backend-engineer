# Debrief

## Jelaskan balik
1. Dari yang dikirim klien saat upload, apa yang kamu percaya, dan apa yang kamu periksa ulang?
2. Kenapa batas ukuran dipasang di konfigurasi, dan apa yang klien lihat saat terlampaui?
3. Apa yang magic bytes buktikan, dan apa yang tidak?
4. Kenapa unduhan butuh `attachment` dan `nosniff` padahal upload sudah divalidasi?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Layanan kirim berkas besar: staf mengunggah berkas sampai 500 MB, jenis apa saja,
  lalu penerima di luar kantor, tanpa akun, mengunduhnya lewat tautan. Draf rekanmu: tautan
  `/unduh/1041` (nomor urut), berkas disimpan dengan judul yang diketik staf, dan ditampilkan
  `inline` supaya penerima bisa langsung melihat." Sebutkan risikonya dan rancang ulang.
- **Kriteria tuntas:** (1) Jenis bebas berarti allow-list tidak bisa jadi pagar utama, jadi
  unduhan memakai `attachment`, `nosniff`, `Content-Type` dari server, idealnya domain terpisah.
  (2) Nomor urut bisa ditebak: token acak, dengan masa berlaku atau pencabutan karena tidak ada
  akun. (3) Judul tidak pernah jadi path; nama disk buatan server. (4) Batas multipart, disk
  sementara, dan streaming untuk 500 MB kali unggahan bersamaan. (5) Volume (kuota, pembersihan)
  dan malware yang sampai ke penerima sebagai sisa risiko. TODO(mentor): bobot tiap poin dan batas
  "cukup".
