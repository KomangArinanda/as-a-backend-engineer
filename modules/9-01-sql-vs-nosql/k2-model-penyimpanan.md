# K2. Lima model penyimpanan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Relasional, key-value, dokumen, wide-column, dan search berbeda pada
  cara data disusun dan pertanyaan apa yang murah dijawab. Masing-masing memberi
  sesuatu dengan mengorbankan yang lain.
- **Mekanisme:** **Relasional**: tabel, constraint, join, transaksi banyak baris;
  cocok untuk data yang saling terkait dan pertanyaan yang berubah.
  **Key-value**: nilai diambil lewat kunci, sering di memori dengan TTL (time to
  live, masa berlaku); cocok untuk sesi dan cache; mencari menurut isi nilai
  tidak didukung atau mahal. **Dokumen**: satu dokumen bersarang per objek,
  dibaca utuh; cocok untuk data yang dipakai bersama sebagai satu kesatuan;
  relasi antar dokumen menjadi urusan aplikasi. **Wide-column** [B]: baris
  dikelompokkan menurut partition key dan diurutkan menurut clustering key;
  cocok untuk tulis sangat banyak dengan query yang sudah ditentukan.
  **Search**: inverted index (kata menunjuk ke dokumen), mendukung teks bebas,
  relevansi, dan salah ketik; biasanya salinan turunan yang tertinggal dari
  sumber kebenaran (source of truth).
- **Analogi:** Alat dapur. Pisau, blender, dan oven bisa saling meniru sebagian,
  tetapi buruk melakukannya. Analogi berhenti di sini: tiap store tambahan
  membawa biaya operasi dan salinan data yang harus disinkronkan.
- **Contoh konkret:** PostgreSQL bisa berperan sebagai key-value (primary key
  dan satu kolom), dokumen (`jsonb`), dan search sederhana (full-text search
  dan `pg_trgm`). Sering kali itu cukup sebelum menambah server baru.
- **Salah kaprah umum:** (1) "NoSQL berarti tanpa skema." Skemanya pindah ke
  kode aplikasi. (2) "Search engine bisa jadi database utama." Ia dibangun
  untuk mencari, dan indeksnya bisa dibangun ulang dari sumber lain.
  (3) "NoSQL tidak punya transaksi." Banyak yang punya, dengan cakupan dan
  biaya berbeda, jadi baca dokumentasinya.
- **Pendalaman:** [S] Cache bukan sumber kebenaran (9-02). Model dokumen
  dibahas di 9-03, search di 9-04. [B] Wide-column: rancang satu tabel per
  query, gandakan data dengan sengaja.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan mengusulkan menyimpan saldo dompet pengguna hanya di
  key-value store di memori "karena dibaca terus". Apa yang bisa salah, dan
  di mana store itu tetap berguna?
- **Pertanyaan varian:** Katalog barang dipindahkan ke search engine dan tabel
  relasionalnya dihapus. Apa risikonya saat harga berubah atau indeks rusak?
- **Kriteria tuntas:** Saldo butuh ketahanan (durability) dan perubahan atomik
  bersama catatan transaksi, jadi sumber kebenarannya database transaksional.
  Key-value boleh menjadi cache turunan dengan TTL atau invalidasi. Varian:
  tidak ada sumber untuk membangun ulang indeks, dan indeks tidak menjaga
  constraint.
- **Jawaban keliru yang lazim:** "Aktifkan persistence, selesai."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pada tabel sesi 20.000 baris, query mana
  yang memakai index: cari menurut kunci, atau cari menurut isi nilai? Berapa
  produk yang ditemukan `ILIKE` untuk ketikan `sepaut`?
- **Perintah:**
  ```
  pm <<'SQL'
  DROP TABLE IF EXISTS lat_sesi;
  CREATE TABLE lat_sesi (kunci text PRIMARY KEY, nilai jsonb NOT NULL);
  INSERT INTO lat_sesi SELECT 'sesi:' || i, jsonb_build_object('pelanggan_id', i % 2000 + 1) FROM generate_series(1, 20000) i;
  ANALYZE lat_sesi;
  EXPLAIN (COSTS OFF) SELECT nilai FROM lat_sesi WHERE kunci = 'sesi:777';
  EXPLAIN (COSTS OFF) SELECT kunci FROM lat_sesi WHERE nilai->>'pelanggan_id' = '778';
  SELECT count(*) AS cocok_ilike FROM produk WHERE nama ILIKE '%sepaut%';
  CREATE EXTENSION IF NOT EXISTS pg_trgm;
  SET pg_trgm.word_similarity_threshold = 0.3;
  SELECT nama, round(word_similarity('sepaut', nama)::numeric, 2) AS skor FROM produk WHERE 'sepaut' <% nama ORDER BY skor DESC, id LIMIT 3;
  DROP TABLE lat_sesi;
  SQL
  ```
- **Hasil diharapkan:** Rencana pertama `Index Scan using lat_sesi_pkey`, kedua
  `Seq Scan on lat_sesi`. `cocok_ilike` `0`. Tiga baris `Sepatu Nomor 4`, `9`,
  `14` dengan skor `0.57`. Dengan ambang bawaan (0.6) hasilnya kosong, itu
  sebabnya ambang diturunkan.
- **Gerbang 2:** Key-value cepat lewat kunci saja. Pencarian toleran salah ketik
  butuh struktur dan ambang tersendiri, dan ambang yang terlalu rendah
  mengembalikan hasil yang tidak relevan.
