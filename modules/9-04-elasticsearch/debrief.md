# Debrief

## Jelaskan balik
1. Dengan kata sendiri: mengapa pencarian bisa cepat tanpa membaca semua teks?
2. Kapan sebuah field `text`, kapan `keyword`?
3. Mengapa hasil pencarian bisa berbeda dari database?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Kampus membuat papan lowongan magang, sekitar 3.000 lowongan di
  PostgreSQL. Mahasiswa mencari kata di judul dan uraian, menyaring kota, dan
  lowongan yang ditutup tidak boleh tampil. Pengelola hanya satu orang. Apa
  rancangan Anda, dan bila kelak memakai Elasticsearch, apa risikonya?
- **Kriteria tuntas:** (1) Mulai dengan full-text search PostgreSQL dan index
  GIN, dengan alasan ukuran dan perawatan, serta pemicu tinjau ulang yang
  terukur. (2) Kota dan status sebagai syarat persis, bukan pencarian kata.
  (3) Bila Elasticsearch: judul dan uraian `text`, kota dan status `keyword`.
  (4) Lowongan ditutup harus tersinkron, dan status akhir diperiksa ke database
  saat mahasiswa melamar.

## Kriteria tuntas
- Menjelaskan inverted index dan peran analyzer.
- Memilih `text` atau `keyword` dengan alasan.
- Menempatkan syarat di query atau filter.
- Menjelaskan jeda refresh dibanding kegagalan sinkronisasi.
- Menimbang PostgreSQL sebelum menambah sistem.
