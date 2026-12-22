# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang disimpan sebuah B-tree index, operasi apa yang
   dibantunya, dan dua harga yang kamu bayar? Kenapa planner kadang memilih
   `Seq Scan` walau index ada, dan bukti apa yang kamu cari sebelum menyalahkan
   index?
2. Index `(status, created_at)` dan query yang hanya memfilter `created_at`:
   apa yang terjadi di versi yang lebih lama, apa yang bisa terjadi di versi
   referensi, dan kenapa `(user_id, created_at)` tidak ikut tertolong?
3. Apa beda `INCLUDE` dengan kolom key, apa yang membuat `Heap Fetches` tinggi,
   dan kenapa membuang covering index bukan perbaikannya?
4. Dari hasil ukurmu: urutan mana yang kamu pilih untuk covering index, dan
   kenapa selisihnya kecil di satu query dan besar di query lain?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Tim menambah tujuh index di tabel transaksi (kurang lebih 50
  juta baris) karena tiap laporan baru terasa lambat. Dua bulan kemudian,
  `INSERT` batch malam hari memakan waktu dua kali lebih lama, disk bertambah
  puluhan gigabyte, dan dua laporan masih lambat. Kamu diminta merapikan.
  Jelaskan kenapa ini masalah, bagaimana kamu memutuskan index mana yang
  dipertahankan, digabung, atau dibuang, dan bagaimana kamu melakukannya
  dengan aman di produksi.
- **Kriteria tuntas:** (1) Masalah: tiap index memperberat tulis dan memakan
  disk, tidak semuanya dipakai planner, dan index yang dibuat tanpa ukur bisa
  tidak menolong laporan yang dituju (urutan kolom salah, rentang terlalu lebar,
  kolom berkardinalitas rendah). (2) Keputusan berdasar bukti: `idx_scan` dan
  ukuran di `pg_stat_user_indexes` untuk periode yang mencakup beban puncak
  (laporan akhir bulan), `EXPLAIN (ANALYZE, BUFFERS)` laporan di staging dengan
  dan tanpa tiap index, selektivitas tiap filter. Jangan membuang `PRIMARY KEY`
  atau `UNIQUE` karena `idx_scan` nol. (3) Gabung: beberapa index berurutan kolom
  mirip bisa digantikan satu composite atau covering (equality dulu, range
  sesudahnya, `INCLUDE` untuk kolom laporan), dengan menimbang ukuran dan
  `VACUUM` agar Index Only Scan benar-benar bebas heap. (4) Aman di produksi:
  buat yang baru dengan `CREATE INDEX CONCURRENTLY` dan cek tidak ada index tidak
  valid, ukur ulang, baru buang yang lama (satu per satu, siap membuat ulang),
  hindari jam sibuk. Bonus: menyebut bahwa bukti `idx_scan` yang valid butuh
  periode pengamatan yang cukup panjang, dan bahwa angka laptop tidak sama
  dengan produksi (cache, ukuran tabel, jumlah penulisan).
