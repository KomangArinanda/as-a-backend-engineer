# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa bedanya `GROUP BY` dan window function pada
   jumlah baris hasil, dan kenapa filter peringkat tidak bisa ditulis di
   `WHERE` yang sama dengan window function-nya?
2. `ROW_NUMBER`, `RANK`, dan `DENSE_RANK` untuk nilai `90, 90, 80`: tulis
   nomornya, lalu sebut kapan masing-masing jawaban yang benar untuk "tiga
   teratas".
3. Apa bedanya `ROWS` dan `RANGE` pada frame, dan kenapa running total tanpa
   frame eksplisit bisa memberi angka sama di dua baris berbeda?
4. Bagaimana recursive CTE berjalan putaran demi putaran, apa yang
   menghentikannya, dan tiga cara melindungi dari data siklik?
5. Dari ukuranmu: kapan CTE dihitung sekali dan kapan ditempel ke query
   utama, dan kapan `LATERAL` mengalahkan window dan kapan sebaliknya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Kamu mewarisi layanan antrean klinik. (1) "Kunjungan terakhir
  tiap pasien" diambil dengan `max(waktu)` per pasien lalu di-join balik, dan
  sebagian pasien muncul dua baris. (2) Kolom "jeda dari pasien sebelumnya" di
  layar dokter kadang negatif atau berjam-jam pada pasien pertama hari itu.
  (3) Rekap per poli punya dua baris tanpa nama poli dengan angka berbeda.
  (4) Fitur "rantai rujukan" antarklinik sejak kemarin tidak pernah selesai
  dimuat. Untuk tiap gejala: dugaan penyebab, bukti yang kamu ambil dari
  database, perbaikan, dan keputusan apa yang harus ditanyakan ke pemilik
  produk.
- **Kriteria tuntas:** (1) Dua kunjungan punya `waktu` yang sama, join
  meloloskan keduanya. Bukti: `GROUP BY pasien_id, waktu HAVING count(*) > 1`.
  Perbaikan: `ROW_NUMBER` (atau `DISTINCT ON`) dengan pembeda tertulis; produk
  memutuskan mana yang "terakhir". (2) `LAG` tanpa `PARTITION BY` dokter dan
  tanggal, atau `ORDER BY` yang tidak menentukan satu urutan. Bukti: tampilkan
  baris sebelumnya lewat `lag(dokter_id)`, `lag(waktu)`. Perbaikan: partisi per
  dokter per tanggal, urut `waktu, id`; baris pertama `NULL` ditampilkan
  sebagai kosong. (3) Satu baris total dari `ROLLUP`, satu baris pasien yang
  polinya `NULL`. Bukti: kolom `GROUPING(poli)`. Perbaikan: beri label dari
  `GROUPING`; produk memutuskan label untuk poli kosong. (4) Rujukan berputar.
  Bukti: query rekursif dengan `CYCLE` dan `statement_timeout`. Perbaikan:
  `CYCLE` di query, bersihkan data, tolak siklus saat menulis. Pencegahan: data
  uji yang sengaja seri, kosong, dan siklik.
