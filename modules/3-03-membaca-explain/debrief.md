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
- **Skenario:** Laporan klaim harian biasanya beberapa detik, pagi ini sekitar 40
  detik. Rekan mengirim potongan `EXPLAIN (ANALYZE)` dari staging:
  ```
  Nested Loop (rows=120) (actual time=0.5..39000 rows=90000 loops=1)
    -> Seq Scan on klaim (rows=120) (actual time=0.1..900 rows=90000 loops=1)
    -> Index Scan on polis (rows=1) (actual time=0.3..0.4 rows=1 loops=90000)
  ```
  Ia lalu mau menjalankan `EXPLAIN ANALYZE INSERT INTO ringkasan_harian SELECT
  ...` di produksi "untuk konfirmasi", dan menambah index di `polis`. Di mana
  waktunya, apa dugaanmu, apa urutan langkahmu, dan apa yang kamu tolak?
- **Kriteria tuntas:** (1) Sisi dalam 0,4 ms x 90000 = sekitar 36 detik dari 39.
  (2) Tebakan sisi luar 120, nyata 90000 (750 kali), jadi Nested Loop dipilih
  atas dasar yang salah. Dugaan utama statistik `klaim` basi; dibuktikan lewat
  `last_analyze` atau `last_autoanalyze` dan apa yang berubah pada tabel itu.
  Kalau statistiknya segar, cari penyebab lain (kondisi berkorelasi atau kondisi
  yang tidak ada statistiknya). (3) `ANALYZE klaim`, lalu bandingkan plan dan
  blok, beberapa kali. (4) Menolak `EXPLAIN ANALYZE INSERT` di produksi karena
  benar-benar menulis ringkasan; cukup `EXPLAIN` biasa, atau di staging dalam
  `BEGIN ... ROLLBACK`. (5) Index baru di `polis` tidak perlu: sisi dalam sudah
  memakai index, yang salah jumlah ulangannya. Tidak mematikan `enable_nestloop`
  secara permanen.
