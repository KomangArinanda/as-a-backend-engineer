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
- **Skenario:** Laporan "top 3 pelanggan per kota" di aplikasi marketplace
  kadang menampilkan 4 pelanggan untuk satu kota, kadang hanya 2 untuk kota
  lain, dan hari ini daftar kota Bandung berbeda dari kemarin padahal tidak
  ada transaksi baru. Query-nya memakai `DENSE_RANK() ... WHERE r <= 3` di
  satu tempat dan `ROW_NUMBER()` di tempat lain. Seorang rekan mengusulkan
  menambah `LIMIT 3` ke seluruh query. Di modul lain, halaman "struktur
  organisasi" yang memakai recursive CTE sesekali menggantung dan DBA melihat
  file sementara tumbuh. Jelaskan penyebab tiap gejala, bukti yang kamu
  kumpulkan di database, perbaikan yang kamu pilih (termasuk keputusan yang
  harus diambil bisnis), dan apa yang kamu ubah supaya tidak terulang.
- **Kriteria tuntas:** (1) Penyebab "4 pelanggan": `RANK` atau `DENSE_RANK`
  memberi nomor sama untuk nilai sama, jadi `<= 3` meloloskan semua yang seri
  (`DENSE_RANK` bahkan bisa jauh lebih banyak). Bukti: hitung berapa
  pelanggan per kota yang punya nilai sama di batas peringkat, dan bandingkan
  jumlah baris per fungsi. (2) Penyebab "2 pelanggan" dan daftar yang
  berubah: kemungkinan `ROW_NUMBER` tanpa pembeda yang memilih sendiri
  di antara yang seri, atau filter yang membuang pelanggan sebelum diberi
  peringkat (misalnya `WHERE` status di tempat yang salah). Bukti: ubah plan
  (`max_parallel_workers_per_gather`) atau jalankan dua kali dan bandingkan
  dengan `EXCEPT`. Kota yang punya kurang dari tiga pelanggan wajar
  menampilkan dua: pastikan itu bukan bug. (3) `LIMIT 3` global memotong
  seluruh hasil, bukan per kota, dan tidak menyelesaikan seri. (4) Perbaikan:
  **keputusan bisnis** untuk seri ("tepat 3" memakai `ROW_NUMBER` dengan
  pembeda tertulis misalnya total belanja lalu id, atau "semua yang seri
  ikut" memakai `RANK`), ditulis di dokumen atau komentar, dan filter
  peringkat di CTE luar. (5) Recursive CTE: siklus di data membuat rekursi tak
  berhenti. Bukti: query "naik" dengan `CYCLE` mengenali simpul anggota
  siklus, `pg_stat_database.temp_bytes` naik, query panjang di
  `pg_stat_activity`. Perbaikan: `CYCLE` atau array jalur di query, perbaiki
  data dan sumber migrasinya, `statement_timeout` untuk role aplikasi,
  validasi di penulisan. (6) Pencegahan: tes dengan data yang sengaja seri dan
  sengaja siklik, serta pemeriksaan berkala. Bonus: menyebut bahwa hasil
  "top N" harus stabil di plan apa pun, dan bahwa `LATERAL` dengan index
  dipertimbangkan kalau jumlah kota kecil dan tiap kota besar.
