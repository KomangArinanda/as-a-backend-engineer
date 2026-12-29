# K3. Join dan konsistensi: tabel vs dokumen [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a, ikuti urutannya)
- **Masalahnya:** Nomor ponsel ketua kelas ditulis ulang di sepuluh catatan
  teman. Ia ganti nomor. Berapa catatan yang harus diubah, dan bagaimana bila
  satu terlewat? Cara lain: semua catatan hanya menulis "ketua kelas", dan
  nomornya ada di satu daftar kontak.
- **Inti:** Simpan satu fakta di satu tempat lalu gabungkan saat dibaca
  (**join**), atau salin ke dalam catatan yang memerlukannya saat ditulis
  (**embed**).
- **Istilah (perkenalkan saat dibutuhkan):** **Foreign key**: aturan bahwa nomor
  rujukan harus menunjuk baris yang ada. **Constraint**: aturan data yang dijaga
  database. **Transaksi**: beberapa perubahan yang berhasil semua atau batal
  semua, diapit `BEGIN` dan `COMMIT`. **Snapshot**: salinan yang sengaja
  dibekukan. **Lost update**: perubahan yang tertimpa perubahan lain.
- **Analogi:** Join seperti membuka buku kontak saat menulis amplop; embed
  seperti menyalin alamat ke tiap amplop. Analogi berhenti di sini: komputer
  bisa mengubah banyak salinan sekaligus, asal tahu di mana semuanya.
- **Mekanisme:** (1) Tabel menulis fakta sekali, jadi ubah satu baris cukup.
  (2) Join mengumpulkan baris saat dibaca. (3) Dokumen dibaca sekali jadi, tetapi
  tiap salinan harus diubah. (4) Database menjaga foreign key pada kolom, bukan
  pada isi JSON. (5) Membaca, mengubah di program, lalu menulis seluruh isi bisa
  menimpa tulisan orang lain.
- **Contoh nyata:** Harga di struk adalah snapshot. Nama toko di laporan harus
  mengikuti nama terbaru.
- **Salah kaprah:** "Join pasti lambat." Join ber-index untuk sedikit baris
  murah; ukur dulu. "Sudah pakai transaksi, pasti aman." Dengan pengaturan bawaan,
  pola baca lalu tulis masih bisa menimpa (3-07).
- **Pendalaman:** [S] Eventual consistency: salinan menyusul setelah jeda.
  [B] Version column: tulis hanya bila nomor versi belum berubah.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Klinik menyimpan satu dokumen per dokter berisi daftar janji
  temu. Dua petugas memesan jam 10.00 pada saat yang sama. Apa saja hasil buruk
  yang mungkin, dan bagaimana mencegahnya?
- **Pertanyaan varian:** Kampus menyalin nama mata kuliah ke transkrip tiap
  lulusan dan ke halaman jadwal semester ini. Nama mata kuliah diganti. Mana yang
  sebaiknya berubah, dan siapa yang memutuskan?
- **Kriteria tuntas:** Satu janji tertimpa, atau dua pasien mendapat jam sama.
  Pencegahan: tabel janji dengan aturan unik (dokter, waktu), perubahan dihitung
  di dalam database, atau pemeriksaan versi. Varian: transkrip adalah snapshot,
  jadwal mengikuti nama baru; yang memutuskan pemilik aturan (akademik), lalu
  dicatat.
- **Jawaban keliru yang lazim:** "Pakai `BEGIN` dan `COMMIT` saja cukup."

## Hands-on
- **Perintah:** siapkan dulu. `REFERENCES` adalah cara menulis foreign key. Tabel `lat_nota`
  menyimpan nomor barang. Tabel `lat_nota_doc` menyimpan salinan nama di JSON.
  ```
  pm <<'SQL'
  DROP TABLE IF EXISTS lat_nota_doc, lat_nota, lat_barang;
  CREATE TABLE lat_barang (id int PRIMARY KEY, nama text NOT NULL);
  CREATE TABLE lat_nota (id int PRIMARY KEY, barang_id int NOT NULL REFERENCES lat_barang);
  CREATE TABLE lat_nota_doc (id int PRIMARY KEY, doc jsonb NOT NULL);
  SQL
  ```
  ```
  pm <<'SQL'
  INSERT INTO lat_barang VALUES (1, 'Buku'), (2, 'Pena');
  INSERT INTO lat_nota SELECT i, 1 FROM generate_series(1, 3) i;
  INSERT INTO lat_nota_doc SELECT i, '{"barang_id": 1, "nama": "Buku"}' FROM generate_series(1, 3) i;
  SQL
  ```
- **Prediksi (pertanyaan ke mentee):** Apakah kedua tabel menerima nota untuk
  barang nomor `99` yang tidak ada?
  ```
  pm -c "INSERT INTO lat_nota_doc VALUES (4, '{\"barang_id\": 99, \"nama\": \"Hantu\"}')"
  pm -c "INSERT INTO lat_nota VALUES (4, 99)"
  ```
- **Hasil diharapkan:** yang pertama `INSERT 0 1` (diterima), yang kedua gagal dengan
  `violates foreign key constraint "lat_nota_barang_id_fkey"` (memang diharapkan).
- **Prediksi kedua:** Nama barang 1 diganti di `lat_barang`. Apa isi tiap daftar?
  ```
  pm -c "UPDATE lat_barang SET nama = 'Buku Tulis' WHERE id = 1"
  pm -c "SELECT n.id, b.nama FROM lat_nota n JOIN lat_barang b ON b.id = n.barang_id ORDER BY 1"
  pm -c "SELECT id, doc->>'nama' AS nama FROM lat_nota_doc ORDER BY 1"
  pm -c "DROP TABLE lat_nota_doc, lat_nota, lat_barang"
  ```
- **Hasil:** join menampilkan `Buku Tulis` tiga kali. Dokumen tetap `Buku` tiga
  kali, ditambah `Hantu`.
- **Gerbang 2:** Database tidak tahu bahwa `barang_id` di dalam JSON adalah
  rujukan, jadi tidak menjaganya.
