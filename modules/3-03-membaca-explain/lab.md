# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/db` (dari 3-01), database `idplab`, tabel `transactions`
berisi 2.000.000 baris. Ini Lab 3.2 di draf: profil query dan baca plan-nya.
**Jangan membuat index apa pun** dan jangan mengubah isi `transactions`. Semua
eksperimen yang mengubah data memakai tabel salinan `trx_copy`, yang kamu hapus
di akhir. Fungsi `pl` dari index modul dipakai di semua langkah.

## Hasil akhir
`~/labs/db/PROFIL.md`: tabel kecil profil tiga query (atau lebih), hasil
eksperimen statistik, dan satu kesimpulan "bottleneck-nya di mana", semua
di kata sendiri. Bukti di database: `transactions` tetap 2.000.000 baris dan
tanpa index tambahan, dan `trx_copy` sudah dihapus.

## Langkah
1. **Siapkan.** `cd ~/labs/db`, `docker compose up -d --wait`, definisikan `pl`,
   dan pastikan `count(*)` `transactions` bernilai `2000000`. Simpan query
   di `sql/q1.sql`, `sql/q2.sql`, `sql/q3.sql` supaya mudah diulang.
2. **Tulis tiga query dan profil.** Tiap query dijalankan dengan
   `EXPLAIN (ANALYZE, BUFFERS)` lewat `pl -f /sql/qN.sql`:
   - **Q1, laporan 7 hari:** jumlah dan total `amount` per `payment_method`
     untuk `status = 'COMPLETED'` dalam 7 hari terakhir. Pakai batas waktu
     tetap dari `max(created_at)` dengan `\gset` (K2), bukan `NOW()`, supaya
     hasilmu bisa dicocokkan.
   - **Q2, cari satu transaksi** berdasarkan `id`.
   - **Q3, hitung baris per `status`.**

   Untuk tiap query catat: jenis scan di node terdalam, estimasi `rows`
   vs `actual rows` (ingat dikali `loops`, K2), `shared hit` dan `read` pada
   node scan, dan `Execution Time`.
3. **Dingin vs hangat.** `docker compose restart db`, lalu `docker compose up
   -d --wait`. Jalankan Q2 dua kali berturut-turut, lalu Q1 dua kali. Catat
   `hit` dan `read` tiap jalan. Jawab di `PROFIL.md`: untuk Q2, apa yang
   berubah antara jalan pertama dan kedua dan apa yang tetap? Untuk Q1, apa
   yang berbeda dan apa penjelasanmu (K4)?
4. **Eksperimen statistik.** Di `trx_copy` (salinan `transactions`), bukan
   di tabel aslinya:
   1. Buat salinan, matikan autovacuum untuknya, lalu `ANALYZE`.
   2. Tambahkan minimal 500.000 baris dengan nilai `status` baru yang belum
      ada (mis. `'CANCELLED'`). Ubah `id` supaya tidak bentrok.
   3. `EXPLAIN (ANALYZE)` query `WHERE status = '<nilai baru>'`. Catat `rows`
      estimasi dan nyata, dan `reltuples` serta jumlah blok tabel sekarang.
   4. `ANALYZE` tabel salinan, ulangi `EXPLAIN (ANALYZE)`. Catat estimasi
      baru dan jenis scan-nya.
   5. `DROP TABLE trx_copy`.
5. **Bottleneck.** Untuk Q1, tulis satu kesimpulan: node mana yang paling
   banyak bekerja, berapa persen baris yang dibaca lalu dibuang, dan
   apa yang **belum** bisa kamu simpulkan hanya dari plan ini (petunjuk: apa
   yang kamu perlukan sebelum memutuskan index?).
6. **PROFIL.md (kata sendiri).** Susun: (a) tabel kecil dengan kolom Query,
   Jenis scan, Estimasi rows, Nyata rows, hit, read, ms; (b) dua sampai tiga
   kalimat dingin vs hangat; (c) hasil eksperimen statistik, dengan estimasi
   sebelum dan sesudah `ANALYZE`; (d) satu baris diawali `Bottleneck:`.
   Panjang 10 sampai 40 baris.
7. **Bersih.** Pastikan `trx_copy` sudah tidak ada dan `transactions` tidak
   berubah. Jalankan perintah di `review.md` yang bagian "bukti di database".

## Petunjuk khusus modul
- Langkah 2 macet: "Mulai dari baris terdalam yang paling menjorok. Itu
  node yang menyentuh tabel. Apa namanya, dan apa isi barisnya?"
- Langkah 2, `rows` terlihat kecil: "Baca `loops` di baris itu. Berapa
  total kalau dikali?"
- Langkah 2, bingung kenapa Q1 `Seq Scan`: "Kondisi di `WHERE` memakai kolom
  apa? Kolom itu punya index?"
- Langkah 3, `read` tidak berubah di Q1: "Berapa blok yang dibaca Q1
  total, dan berapa ukuran shared buffers? Bandingkan dengan Q2."
- Langkah 4, estimasi tetap besar setelah INSERT: "Apakah autovacuum
  sempat menjalankan `ANALYZE` di sela? Cek `last_autoanalyze` tabel itu,
  dan pastikan autovacuum dimatikan untuk `trx_copy`."
- Langkah 4, tidak melihat bedanya: "Nilai `status` baru itu sudah ada di
  `most_common_vals` sebelum `ANALYZE`? Bandingkan `pg_stats` sebelum dan sesudah."
- Langkah 5 macet: "Dari seluruh baris yang dibaca, berapa yang akhirnya
  dipakai? Dan apakah plan ini bisa memberi tahu seberapa sering query ini
  dijalankan?"
