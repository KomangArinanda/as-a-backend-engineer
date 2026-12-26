# Debrief

## Jelaskan balik
1. Dengan kata sendiri: di tes repository, apa yang nyata dan apa yang di-mock, dan pertanyaan
   apa yang dijawab level ini? Sebut satu bug yang tidak mungkin ia tangkap.
2. Kenapa H2 bisa hijau padahal PostgreSQL merah? Beri satu contoh skema dan satu contoh SQL.
3. Apa yang dilakukan `@ServiceConnection`, kapan container dibuat dan dihapus, dan kenapa
   data bersih antar kelas tetapi tidak antar method?
4. Kenapa tes yang menyimpan entity lalu langsung membacanya lewat `findById` tidak
   membuktikan mapping, dan apa yang kamu tambahkan?
5. Dari Break-it 1: kenapa query yang terbalik lolos di tes service, dan data jebakan seperti
   apa yang membuat tes repository merah?
6. Kapan menghitung jumlah statement berguna, dan apa yang tidak dijangkau angka itu?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim menambah tiga hal dan semua tes repository hijau. Pertama, query 'pelanggan
  paling aktif' (menggabungkan `customers` dan `orders`, menghitung per pelanggan) ternyata
  ikut menghitung pesanan batal; tesnya menanam satu pelanggan dengan dua pesanan lunas.
  Kedua, tes daftar kirim menegaskan urutan persis hasil query turunan tanpa `OrderBy`; di CI
  kadang merah. Ketiga, proses bayar memanggil dua repository dari sebuah service; saat
  panggilan kedua gagal, yang pertama tetap tersimpan." Untuk tiap kasus: kemungkinan
  penyebab, level tes yang tepat (dan kenapa level lain kurang pas), tes konkret pertama yang
  kamu tulis, dan perubahan kebiasaan di tim.
- **Kriteria tuntas:** (1) Syarat status hilang; data tes tidak bisa membedakannya. Level
  repository dengan PostgreSQL asli: beberapa pelanggan, pesanan lunas dan batal, pelanggan
  yang hanya punya pesanan batal, tegaskan jumlah dan urutan persis. (2) Tanpa urutan yang
  diminta, database bebas memilih. Putuskan urutan yang dibutuhkan (dengan penentu bila nilai
  kembar), tulis di query, tanam data dengan urutan masuk berbeda dari yang diharapkan.
  Bukan dengan mengurutkan di tes atau menjalankan ulang sampai hijau. (3) Dua penulisan
  tidak dalam satu transaksi: urusan service, dibuktikan integration test (5-05) dengan
  database nyata yang membuat panggilan kedua gagal lalu memeriksa tidak ada baris tersisa.
  Tes slice tidak pas karena ia sendiri membungkus tiap method dalam transaksi. Kebiasaan:
  tiap syarat query punya baris jebakan, urutan selalu eksplisit, dan batas transaksi diuji
  di levelnya. TODO(mentor): menyebut insiden nyata dari tim bila ada.
