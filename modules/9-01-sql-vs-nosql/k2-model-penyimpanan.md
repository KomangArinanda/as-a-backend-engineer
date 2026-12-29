# K2. Lima model penyimpanan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a, ikuti urutannya)
- **Masalahnya:** Anda menyimpan barang di kampus dengan cara berbeda: loker
  bernomor, map berkas per orang, buku presensi, katalog perpustakaan. Tiap cara
  enak untuk satu keperluan dan merepotkan untuk keperluan lain.
- **Inti:** Database juga punya beberapa cara menyusun data, disebut **model
  data**. Pilih menurut pola akses (K1).
- **Istilah dan lima model (perkenalkan bertahap):**
  1. **Relasional:** tabel yang saling merujuk. **Join** menggabungkan tabel saat
     ditanya.
  2. **Key-value:** seperti loker: beri nomor kunci, dapat isinya. Isinya tidak
     diperiksa. **Cache** adalah salinan sementara agar baca cepat.
  3. **Dokumen:** satu map berisi semua data satu objek, boleh bertingkat.
  4. **Wide-column** [B]: baris dikelompokkan menurut satu kunci, lalu diurutkan
     di dalam kelompok; untuk menulis data sangat banyak.
  5. **Search:** daftar kata beserta tempat kata itu muncul (**inverted index**),
     untuk mencari teks bebas.
- **Analogi:** Alat dapur: tiap alat bisa meniru sebagian alat lain, tetapi
  kurang baik. Analogi berhenti di sini: database tambahan menyimpan salinan data
  yang harus disamakan.
- **Mekanisme:** (1) Lihat pola akses. (2) Cari model yang membuat pola itu
  murah. (3) Periksa apa yang jadi mahal. (4) Tentukan satu **sumber kebenaran**:
  tempat yang dipercaya bila salinan berbeda.
- **Contoh nyata:** PostgreSQL (database relasional di lab ini) bisa meniru
  key-value (tabel berkunci), dokumen (kolom `jsonb`, yaitu JSON di dalam tabel),
  dan search sederhana.
- **Salah kaprah:** "NoSQL tidak punya aturan data." Aturannya berpindah ke
  program. "Satu jenis pertanyaan butuh satu server (komputer atau program yang
  melayani)." Sering kali satu database cukup.
- **Pendalaman:** [S] Cache dibahas di 9-02, dokumen di 9-03, search di 9-04.
  [B] Wide-column: satu tabel per query, data sengaja digandakan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Teman mengusulkan saldo dompet digital kantin hanya disimpan di
  key-value di memori (hilang bila listrik mati) karena sering dibaca. Apa yang
  bisa salah, dan untuk apa key-value itu masih berguna?
- **Pertanyaan varian:** Toko hanya menyimpan daftar barang dan harga di mesin
  search. Daftar katanya rusak. Apa yang terjadi?
- **Kriteria tuntas:** Saldo hilang saat mesin mati, jadi catatan utamanya harus
  di database yang menyimpan ke disk; key-value boleh memegang salinan untuk
  dibaca. Varian: tidak ada sumber lain untuk membangun ulang, sehingga data
  barang dan harga ikut terancam.
- **Jawaban keliru yang lazim:** "Tidak apa-apa, memorinya besar."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Ada tabel sesi (catatan "siapa sedang
  login") berisi 20.000 baris. Kunci barisnya punya index. Query mana yang
  memakai index: cari menurut kunci, atau menurut isi nilai?
- **Perintah:** bagian 1, sesi. `CREATE TABLE` membuat tabel, `PRIMARY KEY` menandai kolom
  unik yang otomatis ber-index, `generate_series` membuat angka berurutan,
  `ANALYZE` memberi database ringkasan isi tabel, `->>` mengambil satu nilai dari
  JSON.
  ```
  pm <<'SQL'
  DROP TABLE IF EXISTS lat_sesi;
  CREATE TABLE lat_sesi (kunci text PRIMARY KEY, nilai jsonb NOT NULL);
  INSERT INTO lat_sesi SELECT 'sesi:' || i, jsonb_build_object('pelanggan_id', i % 2000 + 1) FROM generate_series(1, 20000) i;
  ANALYZE lat_sesi;
  SQL
  ```
  ```
  pm -c "EXPLAIN (COSTS OFF) SELECT nilai FROM lat_sesi WHERE kunci = 'sesi:777'"
  pm -c "EXPLAIN (COSTS OFF) SELECT kunci FROM lat_sesi WHERE nilai->>'pelanggan_id' = '778'"
  pm -c "DROP TABLE lat_sesi"
  ```
- **Hasil diharapkan:** pertama `Index Scan using lat_sesi_pkey`, kedua `Seq Scan on lat_sesi`.
- **Bagian 2, salah ketik.** `ILIKE '%teks%'` mencari deretan huruf persis, tanpa
  membedakan huruf besar. Extension (tambahan) `pg_trgm` menilai kemiripan huruf
  dengan skor 0 sampai 1; ambang adalah skor minimum agar dianggap cocok. Tanya
  dulu: berapa produk ditemukan `ILIKE` untuk ketikan `sepaut`?
  ```
  pm -c "SELECT count(*) AS cocok_ilike FROM produk WHERE nama ILIKE '%sepaut%'"
  pm -c "CREATE EXTENSION IF NOT EXISTS pg_trgm"
  pm <<'SQL'
  SET pg_trgm.word_similarity_threshold = 0.3;
  SELECT nama, round(word_similarity('sepaut', nama)::numeric, 2) AS skor FROM produk WHERE 'sepaut' <% nama ORDER BY skor DESC, id LIMIT 3;
  SQL
  ```
- **Hasil:** `cocok_ilike` `0`, lalu `Sepatu Nomor 4`, `9`, `14` dengan skor
  `0.57`. Dengan ambang bawaan (0.6) hasilnya kosong.
- **Gerbang 2:** Key-value cepat lewat kunci saja. Ambang terlalu rendah
  memunculkan hasil yang tidak relevan.
