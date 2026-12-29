# K1. Inverted index dan analyzer [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Mesin pencari tidak membaca semua teks saat ditanya. Ia menyiapkan
  **inverted index**: daftar kata, dan untuk tiap kata, dokumen yang memuatnya.
  **Analyzer** menentukan kata apa yang masuk daftar itu.
- **Istilah:** **Dokumen**: satu data yang dicari, misalnya satu produk.
  **Index** (di Elasticsearch): kumpulan dokumen sejenis. **Term**: satu kata
  hasil olahan yang tercatat di daftar.
- **Mekanisme:** Saat dokumen disimpan, analyzer memecah teks menjadi potongan
  (**token**) lalu merapikannya, misalnya menjadi huruf kecil. Analyzer bawaan
  bernama `standard`: memecah per kata, membuang sebagian besar tanda baca, dan
  mengecilkan huruf. Kata yang diketik pengguna diolah dengan cara yang sama,
  supaya keduanya bisa bertemu. Analyzer `whitespace` hanya memotong di spasi.
- **Analogi:** Daftar indeks di belakang buku. Analogi berhenti di sini: indeks
  buku disusun penulis untuk kata pilihan, inverted index memuat semua term.
- **Contoh konkret:** "Sepatu Lari" menjadi `sepatu`, `lari` pada `standard`.
- **Salah kaprah umum:** (1) "Elasticsearch mengerti arti kalimat." Pencarian
  teks biasa mencocokkan term. (2) "Analyzer mengubah data asli." Yang diolah
  adalah daftar term; dokumen asli tetap tersimpan utuh.
- **Pendalaman:** [S] Ada analyzer per bahasa, termasuk `indonesian`, yang juga
  memangkas imbuhan. Uji hasilnya sebelum dipakai.
- **Sumber:**
  https://www.elastic.co/docs/manage-data/data-store/text-analysis ,
  https://www.elastic.co/docs/reference/text-analysis/analysis-standard-analyzer ,
  https://www.elastic.co/docs/reference/text-analysis/analysis-whitespace-analyzer ,
  https://www.elastic.co/docs/reference/text-analysis/analysis-lang-analyzer

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Judul produk "Lampu Kemah Anti-Air" diolah `standard`.
  Pengguna mengetik "AIR lampu". Term apa yang tercatat, dan apakah produk itu
  bisa ditemukan?
- **Pertanyaan varian:** Judul "Kompor Gas Mini" diolah `standard`. Pengguna
  mengetik "komporgas" tanpa spasi. Apa yang terjadi, dan mengapa?
- **Kriteria tuntas:** Term `lampu`, `kemah`, `anti`, `air`. Kata yang diketik
  menjadi `air`, `lampu`, keduanya ada, urutan tidak menjadi syarat pada
  pencarian kata biasa. Varian: tidak ketemu; ketikan menjadi satu term
  `komporgas`, sedangkan yang tercatat `kompor` dan `gas`. Pencocokan memakai
  term utuh, bukan potongan huruf.
- **Jawaban keliru yang lazim:** "Tidak ketemu karena huruf besarnya beda."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga judul: (1) "Tas Kamera Kecil",
  (2) "Tas Gunung", (3) "Kamera Saku". Kata mana yang menunjuk dua dokumen?
- **Perintah:** buat berkas lalu tulis inverted index dengan tangan:
  ```
  mkdir -p ~/labs/track9/9-04 && cd ~/labs/track9/9-04
  printf 'term -> nomor dokumen\n' > k1.txt
  ```
  Buka `k1.txt` dengan editor, satu baris per term.
- **Hasil diharapkan:** `tas -> 1,2`, `kamera -> 1,3`, `kecil -> 1`,
  `gunung -> 2`, `saku -> 3`.
- **Gerbang 2:** Untuk "tas kamera", gabungkan daftar kedua term. Dokumen 1
  memuat keduanya.
