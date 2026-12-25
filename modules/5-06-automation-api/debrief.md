# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang nyata di automation API dan apa yang di-mock, dan pertanyaan
   apa yang dijawab level ini? Sebut satu bug yang hanya ia tangkap.
2. Apa bedanya dengan integration test (5-05), dalam tiga hal: apa yang dijalankan, konfigurasi
   siapa yang dipakai, dan apa yang bisa kamu suntikkan ke dalam aplikasi?
3. Kenapa `depends_on` perlu `condition: service_healthy`, dan apa yang dilakukan `--wait`?
4. Kenapa tes automation tidak boleh membaca database atau mengimpor kelas service?
5. Dari Break-it 1: kenapa salah nama variabel tidak membuat service gagal naik, dan kenapa
   tes integrasi tidak melihatnya?
6. Bagaimana tiap tes membuat datanya sendiri, dan kenapa suite harus hijau dua kali berturut-turut?
7. Apa isi smoke yang baik, kapan ia jalan, dan kenapa `down -v` tidak ada di dalam skrip smoke?
8. Dari tabel lima level: untuk lima jenis bug (rumus diskon, field JSON salah nama, query
   salah, `@Transactional` mati, variabel lingkungan salah nama), sebut level termurah yang
   menangkapnya.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim memindahkan service ke platform baru. Setelah deploy ke staging, health
  `UP`, smoke hijau, tetapi tiga hari kemudian tim finance menemukan semua order hari itu
  tersimpan dengan zona waktu yang bergeser tujuh jam. Penyebab: image runtime baru mengatur zona
  waktu default berbeda, dan satu kolom ditulis tanpa zona. Seorang engineer lalu menulis tes
  regresi baru: ia menembak `https://app.perusahaan.id` (produksi) setiap malam, membuat
  order dengan email `tes@perusahaan.id`, dan menegaskan `GET /orders/1`. Tiga masalah: kenapa smoke
  lolos, di mana bug itu bisa ditangkap, dan apa yang salah dengan tes malam itu?"
  Untuk tiap bagian: kemungkinan penyebab, level atau jenis tes yang tepat (dan kenapa
  level lain kurang pas), tes konkret pertama yang kamu tulis, dan perubahan kebiasaan di tim.
- **Kriteria tuntas:** (1) Smoke hanya mengecek hidup dan satu alur nilai sederhana. Bug zona
  waktu hanya terlihat bila tes membandingkan nilai waktu yang disimpan dan dibaca, dan smoke
  tidak menegaskannya. Tambah satu asersi di regresi, bukan di smoke. (2) Bug ini hidup di
  artefak: image dan konfigurasi runtime. Level yang tepat: automation API di lingkungan
  yang memakai image yang sama (buat order, baca kembali, bandingkan zona waktu `dibuat`).
  Tes integrasi memakai JVM dan konfigurasi tes, jadi tidak melihatnya. Perbaikan
  konfigurasi: tetapkan zona waktu eksplisit di image, jangan mengandalkan bawaan, dan tulis
  kolom dengan zona. (3) Tes malam: menembak produksi (menulis data nyata, mengganggu
  pelanggan, bisa memicu efek luar seperti email), data tetap (`tes@perusahaan.id` bentrok di
  malam kedua, tes bergantung data lama), id tetap `1` (milik pelanggan lain), dan tanpa penjaga
  host. Perbaikan: lingkungan efemeral Compose di pipeline atau staging terpisah, data unik,
  id dari respons, penjaga yang menolak host non-lokal kecuali di `HOST_DIIZINKAN`, dan
  untuk produksi hanya smoke yang aman (baca, atau data bertanda yang dibersihkan lewat jalur resmi).
  Tim: aturan "automation hanya ke lingkungan yang dimiliki tes", pemeriksaan konfigurasi
  runtime di pipeline sebelum rilis, dan tabel lima level di dokumen tim supaya bug dipetakan
  ke level yang benar. TODO(mentor): menyebut insiden nyata dari tim bila ada.
