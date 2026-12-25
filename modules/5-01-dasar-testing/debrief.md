# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa pertanyaan yang dijawab tiap level tes (unit service,
   slice controller, slice repository, integration, automation API), dan kenapa mock
   repository tidak menguji SQL?
2. Apa yang membuat sebuah tes "bisa gagal", dan bagaimana kamu membuktikan ke
   rekan bahwa tesmu bisa gagal tanpa menunggu bug asli?
3. Kenapa tes yang memanggil `LocalDate.now()` itu rapuh, dan kenapa mengulang tes
   yang merah (retry) bukan perbaikan?
4. Coverage 100% sudah kamu lihat tidak menangkap mutasi. Apa yang diukur coverage, dan
   apa yang kamu laporkan ke tim sebagai gantinya angka itu saja?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim membangun layanan pesanan. Laporan CI: 94% line coverage, 0 tes
  gagal, build hijau. Seminggu setelah rilis, tiga hal muncul. Pertama, pesanan
  dengan kode promo sah ditolak tiap pergantian bulan, tidak pernah gagal di tes.
  Kedua, endpoint `GET /pesanan/{id}` mengembalikan 200 dengan body kosong ketika
  pesanan tidak ada, padahal seharusnya 404. Ketiga, ada tes `testHitungDiskon` yang gagal
  sekali tiap dua minggu di CI dan lulus saat diulang, dan rekan sudah menambahkan retry
  otomatis." Untuk tiap kasus, jelaskan kemungkinan penyebabnya, level tes yang
  tepat untuk menangkapnya (dan kenapa level lain kurang pas), tes konkret yang kamu tulis
  pertama, dan apa yang kamu ubah di tim.
- **Kriteria tuntas:** (1) Pergantian bulan: logika yang bergantung tanggal dan tes
  tidak menguji batas (hari terakhir, tengah malam) dan/atau memakai jam sistem. Level:
  unit service dengan `Clock.fixed` pada batas. Tes pertama: tanggal 1 dan hari
  terakhir bulan sebelumnya. (2) 200 tanpa body: kontrak HTTP, bukan logika bisnis.
  Level: slice controller dengan service di-mock yang mengembalikan "tidak ada", tes
  menegaskan status 404. Unit service tidak memeriksa status HTTP. (3) Flaky tiap dua
  minggu: kemungkinan bergantung waktu atau data/urutan bersama. Cari dengan membaca
  tes (`now()`, state `static`, urutan). Perbaikan: `Clock` atau isolasi data. Retry
  menyembunyikan bug asli dan merusak kepercayaan suite. Hapus retry. (4) Tim:
  angka coverage bukan target. Tiap tes punya assert spesifik dan dibuktikan bisa gagal
  (mutasi manual atau mutation testing). Aturan "tanpa `now()` tanpa `Clock`" di
  review. Pilih level dari jenis bug (K1). Bonus: menyebut bahwa 94% bisa dicapai oleh tes
  tanpa assert, dan bahwa tes slice controller dibahas di 5-03. TODO(mentor): menyebut
  tes yang lambat dan dampaknya ke kebiasaan menjalankan tes bila relevan.
