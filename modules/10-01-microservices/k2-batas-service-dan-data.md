# K2. Batas service dan kepemilikan data [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Dua tim mengubah tabel yang sama. Perubahan satu tim merusak aplikasi tim lain.
- **Inti:** Batas service mengikuti urusan (*bounded context*), dan setiap data punya tepat satu pemilik yang boleh
  menyentuh databasenya. Pihak lain bertanya lewat API.
- **Istilah:** *bounded context* (wilayah urusan tempat sebuah kata punya satu arti), *pemilik data*, *database per
  service*, *kontrak* (bentuk request dan response yang dijanjikan), *shared database* (beberapa service memakai
  satu database), *foreign key* (aturan bahwa nilai harus ada di tabel lain), *snapshot* (salinan nilai pada saat
  kejadian).
- **Analogi:** Buku kas tiap organisasi: organisasi lain boleh bertanya, tidak boleh mencoret. Analogi berhenti di
  sini: bendahara bisa mengingat siapa yang bertanya, sedangkan service perlu kontrak tertulis.
- **Mekanisme:**
  1. Cari kata benda dan aturan yang berubah bersama: stok dan harga milik katalog, pesanan milik pesanan.
  2. Beri tiap service database dan pengguna database sendiri.
  3. Data lintas batas diambil lewat API, bukan lewat tabel.
  4. Foreign key dan satu transaksi tidak menyeberang database; aturan itu kini tanggung jawab kode.
  5. Nilai yang harus tetap seperti saat kejadian disalin (snapshot).
- **Contoh:** harga 5000, pesanan 2 buah. Harga naik menjadi 6000. Total yang dihitung ulang menjadi 12000,
  total yang disimpan tetap 10000.
- **Salah kaprah:** "Satu tabel satu service." Batas mengikuti urusan. "Baca saja dari database orang lain tidak
  apa-apa." Pembaca ikut bergantung pada nama kolom. "Menyalin data selalu duplikasi yang buruk."
- **Rangkuman:** satu data satu pemilik; akses lewat kontrak; yang hilang (foreign key, transaksi) harus
  digantikan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi klinik punya urusan jadwal dokter dan urusan tagihan. Tim tagihan ingin membaca langsung
  tabel jadwal karena "cuma baca". Apa risikonya dan apa alternatifnya?
- **Pertanyaan varian:** Riwayat peminjaman menampilkan nama anggota. Anggota
  mengganti namanya. Kapan service peminjaman sebaiknya menyimpan salinan nama, dan kapan bertanya ke pemiliknya?
- **Kriteria tuntas:** menyebut ketergantungan pada bentuk tabel dan menawarkan API (atau salinan yang dikirim
  pemilik). Varian: salinan bila yang dicatat adalah nama
  pada saat kejadian; bertanya ke pemilik bila yang dibutuhkan nama terkini.
- **Jawaban keliru yang lazim:** "Aman karena tidak menulis."

## Hands-on
- **Persiapan penjelasan:** `\dt` mendaftar tabel. Query kedua menampilkan foreign key. Perintah ketiga mencoba
  masuk ke database katalog memakai pengguna `toko`.
- **Prediksi (pertanyaan ke mentee):** Bisakah pengguna `toko` membuka `katalogdb`?
- **Perintah:**
  ```
  pm -U toko -d tokodb -c '\dt'
  pm -U toko -d tokodb -Atc "SELECT conname, pg_get_constraintdef(oid) FROM pg_constraint WHERE contype='f'"
  pm -U toko -d katalogdb -c 'SELECT 1'
  ```
- **Hasil diharapkan:** tabel `pesanan` dan `produk`; satu baris `pesanan_produk_id_fkey|FOREIGN KEY (produk_id)
  REFERENCES produk(id)`; lalu galat `permission denied for database "katalogdb"` (ini memang diharapkan).
- **Gerbang 2:** Database sendiri membuat pemisahan ditegakkan mesin, bukan sekadar kesepakatan.
