# K3. Cache-aside dan write-through [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Petugas perpustakaan ditanya "buku ini tersedia?" lima puluh
  kali, dan tiap kali ia berjalan ke rak.
- **Inti:** Tulis jawabannya di kertas di meja. Bila ada di kertas, langsung
  jawab; bila tidak, cek rak lalu catat. Salinan ini disebut cache.
- **Istilah:** *database* (tempat data disimpan tetap), *query* (pertanyaan ke
  database), *cache* (salinan yang cepat dibaca), *hit* (ada di cache), *miss*
  (tidak ada), *latency* (lama menunggu jawaban).
- **Analogi:** Kertas di meja. Analogi berhenti di sini: kertas dipakai satu
  orang, sedangkan cache dibaca dan diubah oleh banyak program.
- **Mekanisme:** (cache-aside)
  1. Aplikasi bertanya ke cache.
  2. Hit: langsung jawab.
  3. Miss: tanya database.
  4. Simpan hasilnya ke cache dengan TTL, lalu jawab.
- **Pola lain:** *write-through* menyimpan ke database dan cache setiap kali
  data berubah, sebelum menjawab "berhasil". *Write-behind* menyimpan ke cache
  dulu dan ke database belakangan; cepat, tetapi data bisa hilang.
- **Cache mati:** tangkap error dari Redis, batasi lama menunggu (*timeout*),
  anggap sebagai miss, dan tulis catatan di *log* (catatan jalannya program).
- **Contoh:** produk disimpan dengan key `produk:v1:<id>`. `v1` adalah versi
  bentuk data.
- **Salah kaprah:** "Semua data harus di-cache." "Cache memperbaiki query yang
  lambat." Saat miss, query itu tetap jalan.
- **Rangkuman:** database adalah sumber kebenaran; cache hanya salinan;
  gangguan cache jangan menjatuhkan aplikasi.
- **Pendalaman:** [S] Menyimpan penanda "tidak ada" dengan TTL pendek. Spring
  juga punya `@Cacheable`; pahami dulu alur manualnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Cache kosong. Dalam satu menit, halaman produk 7 dibuka 120
  kali, tersebar rata. Kira-kira berapa kali database ditanya bila TTL 10 menit?
  Bila TTL 5 detik?
- **Pertanyaan varian:** Halaman produk 999, yang tidak ada, dibuka 1.000 kali.
  Aplikasi hanya menyimpan produk yang ditemukan. Berapa kali database ditanya,
  dan mengapa?
- **Kriteria tuntas:** Sekali; kira-kira 12 kali (satu kali tiap salinan habis).
  Varian: 1.000 kali karena tidak pernah ada salinan, jadi selalu miss.
- **Jawaban keliru yang lazim:** "Sudah pakai cache, jadi database tidak pernah
  ditanya."

## Hands-on
- **Persiapan penjelasan:** fungsi `baca` adalah cache-aside kecil. `GET` key;
  bila ada cetak `hit`; bila tidak, ambil harga dari database, simpan 60 detik,
  cetak `miss`.
- **Prediksi (pertanyaan ke mentee):** Sesudah cache terisi, harga diubah
  langsung di database. Apa yang dicetak `baca` berikutnya?
- **Perintah:**
  ```
  baca() { local v; v=$(rc GET latihan:harga:7); if [ -n "$v" ]; then echo "hit  $v"; else v=$(pm -At -c "SELECT harga FROM produk WHERE id = 7"); rc SET latihan:harga:7 "$v" EX 60 >/dev/null; echo "miss $v"; fi; }
  rc FLUSHDB
  baca
  baca
  pm -c "UPDATE produk SET harga = 11000 WHERE id = 7"
  baca
  rc DEL latihan:harga:7
  baca
  ```
- **Kembalikan data:**
  ```
  pm -q -c "UPDATE produk SET harga = 10700 WHERE id = 7"
  rc DEL latihan:harga:7
  ```
- **Hasil diharapkan:** `miss 10700.00`, `hit  10700.00`, `UPDATE 1`,
  `hit  10700.00` (salinan lama), lalu setelah `DEL`: `miss 11000.00`.
- **Gerbang 2:** Database tidak tahu cache itu ada. Aplikasi yang bertanggung
  jawab mengisi dan membuang salinan.
