# K3. Join dan konsistensi: tabel vs dokumen [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tabel menyimpan satu fakta di satu tempat lalu menggabungkannya saat
  dibaca (join). Dokumen menggabungkannya saat ditulis (embed), sehingga baca
  utuh murah tetapi fakta yang disalin harus dijaga aplikasi.
- **Mekanisme:** Join butuh beberapa akses index atau hash. Dokumen dibaca dalam
  satu akses. Sebaliknya, database bisa menjaga tabel dengan foreign key dan
  constraint, sedangkan isi `jsonb` tidak diperiksa FK. Update atas satu baris
  otomatis terlihat di semua join. Update atas salinan dalam dokumen harus
  menyentuh tiap salinan, dalam satu transaksi. Pola baca, ubah di aplikasi,
  tulis seluruh dokumen bisa menghilangkan perubahan orang lain (lost update).
  Salinan yang sengaja dibekukan (snapshot, misalnya harga di struk) berbeda
  dari salinan yang harus selalu sama dengan sumbernya. Tentukan jenisnya sejak
  awal.
- **Analogi:** Join seperti membuka buku alamat saat menulis amplop. Embed
  seperti menyalin alamat ke tiap surat. Analogi berhenti di sini: struk memang
  harus menyimpan alamat lama.
- **Contoh konkret:** Nama produk di struk boleh tetap seperti saat dibeli. Nama
  produk di katalog pencarian harus mengikuti nama terbaru.
- **Salah kaprah umum:** (1) "Join itu lambat." Join pada kunci ber-index untuk
  beberapa baris sangat murah, ukur dulu. (2) "Dokumen konsisten karena satu
  tempat." Itu hanya berlaku untuk satu dokumen. (3) "Transaksi database
  otomatis mencegah lost update." Pada isolation level default, pola
  baca lalu tulis tetap bisa menimpa (3-07).
- **Pendalaman:** [S] Eventual consistency: salinan akan sama setelah jeda.
  Harus ada batas jeda dan cara mendeteksi yang gagal. [B] Version column
  (optimistic locking) untuk dokumen.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Klinik menyimpan satu dokumen per dokter berisi daftar janji
  temu. Dua resepsionis memesan slot jam 10.00 pada saat bersamaan. Jelaskan
  dua hasil buruk yang mungkin dan dua cara mencegahnya.
- **Pertanyaan varian:** Alamat cabang disalin ke tiap dokumen faktur. Cabang
  pindah. Faktur mana yang harus berubah, dan siapa yang memutuskan?
- **Kriteria tuntas:** Satu janji hilang (dokumen ditimpa) atau dua pasien
  mendapat slot yang sama. Pencegahan: tabel janji dengan `UNIQUE (dokter_id,
  waktu)`, atau update bersyarat/atomik atau version check, atau row lock.
  Varian: faktur lama adalah snapshot dan tidak berubah; hanya data "alamat
  sekarang" yang mengikuti sumber; keputusannya aturan bisnis, ditulis di ADR.
- **Jawaban keliru yang lazim:** "Pakai `BEGIN ... COMMIT` saja cukup."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga nota menunjuk barang `Buku`. Nama
  barang diganti di tabel barang. Apa yang ditampilkan tabel `lat_nota` dan
  dokumen `lat_nota_doc`? Apakah barang `99` yang tidak ada diterima?
- **Perintah:**
  ```
  pm <<'SQL'
  DROP TABLE IF EXISTS lat_nota_doc, lat_nota, lat_barang;
  CREATE TABLE lat_barang (id int PRIMARY KEY, nama text NOT NULL);
  INSERT INTO lat_barang VALUES (1, 'Buku'), (2, 'Pena');
  CREATE TABLE lat_nota (id int PRIMARY KEY, barang_id int NOT NULL REFERENCES lat_barang);
  CREATE TABLE lat_nota_doc (id int PRIMARY KEY, doc jsonb NOT NULL);
  INSERT INTO lat_nota SELECT i, 1 FROM generate_series(1, 3) i;
  INSERT INTO lat_nota_doc SELECT i, '{"barang_id": 1, "nama": "Buku"}' FROM generate_series(1, 3) i;
  INSERT INTO lat_nota_doc VALUES (4, '{"barang_id": 99, "nama": "Hantu"}');
  SQL
  pm -c "INSERT INTO lat_nota VALUES (4, 99)"
  pm -c "UPDATE lat_barang SET nama = 'Buku Tulis' WHERE id = 1" -c "SELECT n.id, b.nama FROM lat_nota n JOIN lat_barang b ON b.id = n.barang_id ORDER BY 1" -c "SELECT id, doc->>'nama' AS nama FROM lat_nota_doc ORDER BY 1" -c "DROP TABLE lat_nota_doc, lat_nota, lat_barang"
  ```
- **Hasil diharapkan:** `INSERT` ke `lat_nota` gagal dengan
  `violates foreign key constraint "lat_nota_barang_id_fkey"` (itu diharapkan,
  jalankan perintah berikutnya). Join menampilkan `Buku Tulis` tiga kali.
  Dokumen tetap `Buku` tiga kali, ditambah `Hantu`.
- **Gerbang 2:** Tidak ada yang salah dengan `jsonb`. Penjaganya saja yang
  tidak ada: database tidak tahu `barang_id` di dalam dokumen adalah relasi.
