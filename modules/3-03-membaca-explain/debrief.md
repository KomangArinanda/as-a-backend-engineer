# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa beda `EXPLAIN` dan `EXPLAIN ANALYZE`, kenapa
   yang kedua berbahaya untuk `DELETE`, dan dua cara aman melihat plan
   sebuah perintah yang mengubah data?
2. Ambil satu baris node dari plan-mu. Jelaskan tiap angka: `cost`, `rows`,
   `width`, `actual time`, `loops`. Kenapa `rows` harus dikali `loops`?
3. Apa arti `shared hit` dan `read`, kenapa query yang sama bisa 6 ms lalu
   1 ms, dan kenapa membandingkan blok lebih jujur daripada membandingkan
   milidetik?
4. Apa yang dikerjakan `ANALYZE` biasa, kenapa estimasi `rows=1` bisa membuat
   plan fatal, dan bukti apa yang kamu cari sebelum menambah index?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Layanan pembayaran di produksi melambat sejak kemarin. Kamu
  dimintai tolong. Rekan mengusulkan: "jalankan `EXPLAIN ANALYZE` pada `UPDATE`
  yang lambat itu di produksi untuk melihat plan-nya". Dari log kamu tahu
  tabelnya berisi ratusan juta baris, dan job bulk load berjalan semalam. Apa
  yang kamu lakukan, dalam urutan apa, dan bagian plan mana yang kamu baca?
  Apa yang kamu putuskan untuk **tidak** dilakukan?
- **Kriteria tuntas:** (1) Tidak langsung `EXPLAIN ANALYZE` pada `UPDATE` di
  produksi: perintah itu benar-benar mengubah data, dan pada tabel
  besar bisa lambat dan menambah beban. Mulai dari `EXPLAIN` biasa
  (tidak menjalankan), atau jalankan di replika atau staging dengan data
  serupa, atau `BEGIN; EXPLAIN ANALYZE ...; ROLLBACK;` dengan sadar bahwa
  kunci dan beban tetap terjadi selama berjalan. Perubahan di luar database
  (trigger yang memanggil sistem lain) tidak ikut rollback. (2) Yang dibaca:
  jenis scan di node terdalam, `rows=` estimasi vs `actual rows` (dikali
  `loops`), `Rows Removed by Filter`, `shared hit` dan `read`, bukan hanya
  waktu. (3) Curiga statistik karena bulk load: cek
  `pg_stat_user_tables.last_analyze` dan `last_autoanalyze`, dan bila estimasi
  jauh meleset, `ANALYZE` tabel itu, lalu bandingkan plan lagi. (4) Tidak
  menambah index secara reflek, tidak mengubah pengaturan planner secara
  permanen, dan tidak mengukur sekali lalu menyimpulkan (cache dingin vs
  hangat). Bonus: menyebut bahwa plan hanya membuktikan apa yang dikerjakan
  database, bukan seberapa sering query jalan, jadi keputusan index butuh data
  beban (3-04 dan 3-05).
