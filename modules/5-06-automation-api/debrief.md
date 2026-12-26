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
- **Skenario:** "Tim lain punya layanan notifikasi. `POST /kirim` langsung menjawab `202`, lalu
  beberapa saat kemudian layanan memanggil penyedia email lewat HTTP. Rancang tes automation
  black-box-nya: bagaimana membuktikan email benar-benar dikirim, bagaimana tes tidak saling
  mengganggu dan bisa diulang, dan apa yang harus ada (serta tidak boleh ada) di lingkungan tes?"
- **Kriteria tuntas:** (1) Penyedia diganti container WireMock, alamatnya lewat variabel lingkungan.
  `202` hanya berarti diterima: tes bertanya ke jurnal (`/__admin/requests/count`) berulang sampai
  cocok, dengan batas waktu dan pesan gagal yang jelas. Bukan `sleep` tetap, bukan baca database.
  (2) Alamat penerima unik per tes dan dipakai untuk menyaring, karena jurnal menumpuk; tanpa stub
  global dan tanpa mereset jurnal. Kegagalan penyedia disimulasikan dengan stub yang hanya cocok
  untuk penerima itu. (3) Compose berisi service, dependency-nya, dan penyedia palsu, dinaikkan
  dengan healthcheck dan `--wait`. Tidak pernah ke penyedia asli; host sasaran tes dijaga, dan
  alamat penyedia di konfigurasi service diperiksa menunjuk ke yang palsu. TODO(mentor): menyebut
  insiden nyata dari tim bila ada.
