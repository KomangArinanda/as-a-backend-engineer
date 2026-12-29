# K5. Kapan pencarian PostgreSQL sudah cukup [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** PostgreSQL punya **full-text search** (pencarian per kata). Tambah
  Elasticsearch hanya bila kebutuhan nyata tidak terpenuhi.
- **Istilah:** `tsvector`: teks yang sudah diolah menjadi daftar kata.
  `tsquery`: kata yang dicari dalam bentuk olahan. **GIN**: jenis index
  PostgreSQL yang cocok untuk pencarian teks. **Stemming**: memangkas kata ke
  bentuk dasar.
- **Mekanisme:** `to_tsvector` mengolah teks, `websearch_to_tsquery` mengolah
  ketikan, operator `@@` mencocokkan, `ts_rank` memberi peringkat. Konfigurasi
  `simple` mengecilkan huruf tanpa memangkas imbuhan. Index GIN mencegah semua
  baris diolah tiap pencarian. Data tidak perlu disalin ke sistem kedua.
  Elasticsearch menambah server, salinan data, dan sinkronisasi; imbalannya
  pengaturan analyzer dan peringkat yang lebih kaya, toleransi salah ketik
  (`fuzziness`), dan bisa dibagi ke banyak server.
- **Analogi:** Dapur rumah dan jasa katering. Analogi berhenti di sini:
  PostgreSQL bisa melayani data yang besar, ukurannya harus diukur.
- **Contoh konkret:** Toko kecil mencari nama produk dengan `@@` dan index GIN.
- **Salah kaprah umum:** (1) "Pencarian harus pakai Elasticsearch." (2) "`LIKE`
  sama dengan full-text search." (3) "PostgreSQL tidak bisa salah ketik sama
  sekali." Extension `pg_trgm` (lihat 9-01) menilai kemiripan huruf.
- **Sumber:**
  https://www.postgresql.org/docs/current/textsearch-intro.html ,
  https://www.postgresql.org/docs/current/textsearch-controls.html ,
  https://www.postgresql.org/docs/current/textsearch-indexes.html ,
  https://www.postgresql.org/docs/current/pgtrgm.html ,
  https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-match-query

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan berkata, "Pencarian kita lambat, pindah ke
  Elasticsearch." Informasi apa yang Anda minta sebelum setuju?
- **Pertanyaan varian:** Sesudah Elasticsearch terpasang, rekan ingin membuat
  laporan uang masuk bulanan dari sana karena "datanya sudah ada". Pendapat
  Anda?
- **Kriteria tuntas:** Query yang dipakai, apakah ada index dan hasil `EXPLAIN`,
  jumlah data, waktu yang diukur dan targetnya, fitur yang kurang, dan siapa
  yang merawat server tambahan. Varian: laporan uang dibaca dari database
  karena index hanya salinan yang bisa tertinggal atau tidak lengkap.
- **Jawaban keliru yang lazim:** "Elasticsearch selalu lebih cepat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apakah `LIKE '%tenda lipat%'` menemukan
  "Tenda Kemah Lipat"?
- **Perintah:**
  ```
  cd ~/labs/track9/9-04
  printf 'kebutuhan | cukup PostgreSQL? | alasan\n' > k5.txt
  ```
  Isi tiga kebutuhan pencarian dari aplikasi yang Anda kenal.
- **Hasil diharapkan:** Prediksi: tidak, `LIKE` mencari urutan huruf persis itu.
  Tabel berisi alasan yang menyebut kebutuhan, bukan selera teknologi.
- **Gerbang 2:** Kebutuhan mana yang akan membuat Anda berubah pendapat?
