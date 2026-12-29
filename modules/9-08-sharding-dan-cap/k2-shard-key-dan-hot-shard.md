# K2. Shard key dan hot shard [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** tiga loket, tetapi semua orang antre di loket A.
- **Inti:** *shard key* adalah nilai yang menentukan shard sebuah baris. Kunci
  yang buruk membuat satu shard jauh lebih sibuk (*hot shard*).
- **Istilah:** *hash*, *range*, *directory*, *cardinality* (banyaknya nilai
  berbeda), *skew* (sebaran miring), *hot shard*.
- **Analogi:** loket menurut huruf awal nama. Analogi berhenti di sini: memindahkan
  data antar-shard jauh lebih mahal daripada memindahkan orang.
- **Mekanisme:**
  1. Router mengambil shard key dari request.
  2. Aturan (mis. sisa bagi dengan jumlah shard) menghasilkan nomor shard.
  3. Baca dan tulis memakai aturan yang sama.
  4. Kunci baik: nilai banyak, beban merata, dan dipakai query paling sering.
- **Salah kaprah umum:** "Jumlah baris merata berarti beban merata." "Shard key
  bisa diganti kapan saja."
- **Rangkuman:** pilih dari pola akses; periksa sebaran; mengganti kunci mahal.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Layanan les daring memakai mata pelajaran sebagai shard key. Hanya ada lima pelajaran, sekarang dua shard, dan tahun depan direncanakan delapan shard. Apa masalahnya?
- **Pertanyaan varian:** Sebutkan shard key yang lebih baik bila query paling sering adalah "riwayat les seorang siswa".
- **Kriteria tuntas:** Hanya lima nilai, jadi paling banyak lima shard terpakai dan pelajaran favorit membuat shard panas. Varian: id siswa.
- **Jawaban keliru yang lazim:** "Tambah shard saja, nanti merata."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dari 1000 pesanan, 8 dari 10 milik toko nomor 1, sedangkan pembelinya 200 orang bergiliran. Dengan dua shard, mana yang membagi lebih merata: kunci toko atau kunci pembeli?
- **Perintah:**
  ```
  q0 -c "select toko % 2 as shard, count(*) from (select case when i % 10 < 8 then 1 else 2 + i % 7 end as toko from generate_series(0,999) i) t group by 1 order by 1"
  q0 -c "select pembeli % 2 as shard, count(*) from (select i % 200 + 1 as pembeli from generate_series(0,999) i) t group by 1 order by 1"
  ```
- **Hasil diharapkan:** Kunci toko: shard 0 berisi `114`, shard 1 berisi `886`. Kunci pembeli: `500` dan `500`.
- **Gerbang 2:** `%` adalah sisa bagi. Aturan yang sama, kunci berbeda, hasil jauh berbeda.
