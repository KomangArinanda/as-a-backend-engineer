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
- **Skenario:** "Layanan peminjaman buku. CI hijau, coverage tinggi. Setelah rilis muncul tiga
  hal. Pertama, daftar pinjaman tampil dari yang paling lama, padahal harus yang terbaru; tes service
  memakai repository palsu dan lulus. Kedua, permintaan pinjam dengan `jumlahHari` bernilai `-3`
  dibalas `200`. Ketiga, satu tes hanya merah kalau dijalankan sesudah tes lain, dan rekanmu
  mengusulkan mengunci urutan tes." Untuk tiap kasus: kemungkinan penyebab, level tes yang tepat
  (dan kenapa level lain kurang pas), tes pertama yang kamu tulis, dan apa yang kamu ubah di tim.
- **Kriteria tuntas:** (1) Urutan ditentukan query, sedangkan repository palsu mengembalikan data
  yang sudah diurutkan penulis tes. Level: unit repository dengan database nyata; data dimasukkan
  acak urutannya, hasil ditegaskan dengan urutan. (2) Validasi input tidak ada. Level: slice
  controller, kirim `-3`, harapkan `400`; bila aturannya milik domain, tambah unit service yang
  menegaskan penolakan. (3) Tes berbagi keadaan (`static`, data database, urutan). Tiap tes
  menyiapkan dan membereskan datanya sendiri; mengunci urutan hanya menyembunyikan ketergantungan.
  Di tim: assert spesifik, tes baru pernah dilihat gagal, dan tes flaky diperbaiki, tidak di-retry.
  TODO(mentor): menyebut tes yang lambat dan dampaknya ke kebiasaan menjalankan tes bila relevan.
