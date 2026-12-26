# Debrief

## Jelaskan balik
1. Laporan baru: `WHERE merchant_id = ? AND status = ? ORDER BY amount DESC LIMIT 5`.
   Rancang index-nya, jelaskan urutan kolomnya, dan sebutkan apa yang kamu harap
   muncul dan hilang di plan.
2. Saldo dompet di-`UPDATE` ribuan kali per menit dan dibaca lewat `user_id`.
   Layakkah covering index yang menitipkan saldo? Timbang untung dan ruginya.
3. Sebuah index `idx_scan`-nya naik puluhan ribu kali sehari, tetapi laporan yang
   dituju tetap lambat. Beri dua penjelasan yang berbeda dan cara membedakannya.
4. Dari `INDEX.md`: pilih satu keputusanmu, sebutkan perubahan data atau beban
   yang akan membaliknya, dan percobaan untuk membuktikannya.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Tabel `kunjungan` klinik berisi 80 juta baris dan terus ditulisi
  dari pagi sampai malam. Tiga query penting: (a) layar dokter, tiap 5 detik:
  `WHERE dokter_id = ? AND status = 'MENUNGGU' ORDER BY jam_daftar LIMIT 10`;
  (b) riwayat pasien: `WHERE pasien_id = ? ORDER BY jam_daftar DESC LIMIT 20`;
  (c) rekap jumlah per poli untuk satu bulan, dijalankan sekali sebulan. Tim
  mengusulkan satu index untuk tiap kolom yang disebut. Rancang usulanmu, sebut
  apa yang kamu tolak, bukti yang kamu kumpulkan, dan cara memasangnya.
- **Kriteria tuntas:** (1) (a) satu composite dengan `dokter_id` dan `status` di
  depan lalu `jam_daftar`, sehingga tidak ada `Sort`; (b) `(pasien_id,
  jam_daftar)`. (2) (c) tidak otomatis mendapat index: hitung porsi satu bulan,
  bandingkan plan, dan timbang jalan sekali sebulan lawan beban tulis terus
  menerus (menjadwalkan di jam sepi atau di replica juga jawaban sah). (3)
  Menolak index satu kolom untuk `status` atau `poli` tanpa bukti, dan menjelaskan
  biaya tulis tiap index. (4) Bukti: `EXPLAIN (ANALYZE, BUFFERS)` sebelum dan
  sesudah di data yang mirip, ukuran index, lalu `idx_scan` setelah periode yang
  mencakup rekap bulanan. (5) Pemasangan: `CREATE INDEX CONCURRENTLY` di luar
  transaksi, cek index tidak valid, satu per satu, siap membuang.
