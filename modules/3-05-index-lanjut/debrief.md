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
- **Skenario:** Halaman "riwayat transaksi" aplikasi pembayaran memakai
  `ORDER BY created_at DESC LIMIT 20 OFFSET :n`. Pengguna yang membuka
  halaman 5000 menunggu belasan detik, dan makin lambat saat jam sibuk karena
  banyak pengguna aktif menulis transaksi baru. Tim menjawab dengan "tambah
  index di `created_at`" (sudah ada) lalu "tambah index lagi di `(created_at,
  user_id)`", dan sekarang `INSERT` ikut melambat. Usul berikutnya: menambah
  index lagi dengan `CREATE INDEX` biasa saat jam sibuk karena "cuma beberapa
  menit". Jelaskan apa yang salah di tiap langkah, apa desain yang kamu
  usulkan (query dan index), bagaimana kamu mengirim perubahan itu ke produksi
  dengan aman, dan bagaimana kamu membuktikan hasilnya.
- **Kriteria tuntas:** (1) Akar masalah: `OFFSET` membaca dan membuang `n` baris
  tiap permintaan, jadi waktu naik sebanding nomor halaman, dan index tambahan
  tidak mengubahnya. Pengguna aktif memperburuk karena baris baru menggeser
  `OFFSET` (halaman bisa menampilkan baris dobel atau terlewat) dan tulis
  bersaing dengan baca. (2) Desain: keyset pagination `WHERE (created_at, id)
  < (:ts, :id) ORDER BY created_at DESC, id DESC LIMIT 20` dengan index yang
  melayani filter dan urutan (`(user_id, created_at DESC, id DESC)` kalau
  riwayat per user), tanpa `Sort`. Konsekuensi: tidak ada lompat ke halaman
  tertentu, dan kunci halaman terakhir dikirim klien. (3) Biaya: tiap index
  tambahan memperberat `INSERT` dan tidak bisa HOT kalau kolomnya berubah.
  Index duplikat atau tak terpakai dibuang berdasarkan `idx_scan` periode
  panjang, bukan tebakan. Jangan membuang `PRIMARY KEY`/`UNIQUE`. (4) Produksi:
  `CREATE INDEX` biasa menahan semua tulis selama build, jadi pakai `CREATE
  INDEX CONCURRENTLY` di luar jam puncak dan di luar transaksi, cek tidak ada
  transaksi panjang, lalu periksa `indisvalid`. Kalau gagal, buang dengan `DROP
  INDEX CONCURRENTLY` dan ulangi. Migrasi lewat alat seperti Flyway memerlukan
  pengaturan khusus (Track 4). (5) Bukti: `EXPLAIN (ANALYZE, BUFFERS)` di
  staging sebelum dan sesudah, `rows=` mendekati 20 bukan `OFFSET + 20`,
  waktu datar di halaman berapa pun, dan benchmark `INSERT` dengan dan tanpa
  index baru. Bonus: menyebut bahwa angka laptop dan produksi berbeda (cache,
  ukuran tabel), dan bahwa `count(*)` untuk "total halaman" juga mahal.
