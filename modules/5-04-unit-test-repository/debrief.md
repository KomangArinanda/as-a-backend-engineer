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
- **Skenario:** "Tim menambah laporan bulanan: query native yang mengelompokkan pesanan per
  pelanggan dengan `date_trunc('month', created_at)` dan `sum(total_amount)`, hanya status
  `DIBAYAR`. Tes repositorynya memakai H2 dengan `MODE=PostgreSQL`, dan satu tes lain di
  kelas yang sama menyimpan data dengan `@Commit` supaya 'laporan punya data'. Tiga hal terjadi.
  Pertama, di produksi laporan menghitung pesanan `DIBATALKAN` juga, padahal tes hijau.
  Kedua, tes laporan lulus kalau dijalankan sendirian tetapi gagal di CI. Ketiga, setelah
  pindah dari `EAGER` ke `LAZY`, halaman daftar pesanan memakan 200 query per request tanpa
  ada tes yang merah." Untuk tiap kasus: kemungkinan penyebab, level tes yang tepat (dan
  kenapa level lain kurang pas), tes konkret pertama yang kamu tulis, dan perubahan kebiasaan
  di tim.
- **Kriteria tuntas:** (1) Filter status yang salah atau hilang di query: bug SQL, level
  repository dengan PostgreSQL asli. Tes: pesanan `DIBAYAR` dan `DIBATALKAN` dengan total
  berbeda, tegaskan jumlah per pelanggan persis. H2 tidak membuktikan dialek PostgreSQL
  (`date_trunc` dan perilaku tipe). (2) Data sisa dari `@Commit` dan database yang dipakai
  bersama: tes bergantung urutan. Perbaikan: tiap tes menanam datanya sendiri, rollback bawaan,
  tanpa `@Commit`; jalankan tiap tes sendirian dan acak urutan. (3) N+1 tidak terlihat oleh
  tes isi hasil. Tes: hitung statement dengan statistik Hibernate dengan data lebih dari satu
  baris, tegaskan angka eksplisit (`join fetch` = 1). Tim: aturan "tes SQL di database yang
  sama dengan produksi", pembersihan data lewat rollback, dan satu tes jumlah SQL untuk
  query yang dipakai halaman utama. Bonus: menyebut bahwa transaksi dan konfigurasi lintas
  layer butuh integration test (5-05), dan skema produksi sebaiknya dari migrasi (4-05).
  TODO(mentor): menyebut insiden nyata dari tim bila ada.
