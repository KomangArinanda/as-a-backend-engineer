# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa itu predikat sargable, kenapa `date(created_at) =
   X` tidak bisa memakai index di `created_at`, dan dua cara memperbaikinya?
   Kenapa menambah index lain bukan jawabannya?
2. Kapan partial index lebih baik daripada index penuh, apa yang sebenarnya kamu
   hemat (bukan kecepatan baca), dan dua bentuk query yang membuat planner
   tidak memakainya?
3. Kenapa `OFFSET` besar lambat walau index ada, apa yang dilakukan keyset
   pagination, dan apa yang tidak lagi bisa dilakukan pengguna?
4. Dari hasil ukurmu: berapa kali lebih lambat `INSERT` dengan lima index
   dibanding tanpa index, apa bedanya `UPDATE` kolom terindeks dan tidak
   terindeks, dan bukti apa yang kamu minta sebelum membuang sebuah index?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi kurir menampilkan tugas per gudang: hanya pesanan
  berstatus `SIAP_KIRIM` (sekitar 3 persen dari tabel), diurutkan `batas_kirim`
  paling dekat dulu, dengan tombol "muat lebih banyak". Tiap pesanan berganti
  status empat kali sepanjang hidupnya. Tabel sudah punya index `(gudang_id)`,
  `(status)`, `(batas_kirim)`, dan `(status, gudang_id, batas_kirim)`. Sebuah
  job ekspor membuka satu transaksi selama 40 menit tiap pagi. Rancang query
  dan index-nya, tentukan nasib index lama, lalu jelaskan cara mengirim
  perubahan ke produksi dan cara membuktikan hasilnya. `batas_kirim` tidak
  pernah `NULL`.
- **Kriteria tuntas:** (1) Partial index `(gudang_id, batas_kirim, id) WHERE
  status = 'SIAP_KIRIM'`, dan status ditulis tetap di query (bukan parameter)
  supaya terbukti pada generic plan. (2) Keyset `(batas_kirim, id) > (:b, :id)
  ORDER BY batas_kirim, id LIMIT n`, tanpa `Sort` dan tanpa `OFFSET`. (3) Index
  lama dinilai satu per satu dengan `idx_scan`, plan query lain, dan peran
  `UNIQUE`/foreign key; tiap index yang memuat `status` atau menjadikannya
  syarat membuat perubahan status tidak bisa HOT, termasuk index partial baru.
  Harga itu disebut. (4) `CREATE INDEX CONCURRENTLY` di luar transaksi dan di
  luar jam ekspor, karena transaksi 40 menit menahan build. Cek `indisvalid`,
  baru `DROP INDEX CONCURRENTLY` yang lama. (5) Bukti: `EXPLAIN (ANALYZE,
  BUFFERS)` sebelum dan sesudah (`rows=` mendekati `n`, waktu datar di halaman
  dalam), ukuran index, dan waktu tulis.
