# K2. Embed atau reference [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Data yang berhubungan bisa **di-embed** (disimpan di dalam dokumen
  yang sama) atau **di-reference** (disimpan terpisah, dan dokumen hanya
  menyimpan `_id`-nya). Pilih berdasarkan cara data dibaca dan diubah.
- **Mekanisme:** Embed membuat satu pembacaan mendapat semuanya, dan perubahan
  pada satu dokumen bersifat atomik (utuh atau tidak sama sekali). Reference
  memerlukan pembacaan kedua atau `$lookup`, tetapi data hanya ditulis di satu
  tempat dan bisa tumbuh tanpa membesarkan dokumen induk. Satu dokumen dibatasi
  16 MB. Embed cocok bila jumlahnya sedikit, terbatas, dan selalu dibaca
  bersama induknya. Reference cocok bila jumlahnya bisa terus bertambah, dibaca
  sendiri, atau dipakai banyak induk.
- **Analogi:** Embed seperti menulis alamat di bungkus paket. Reference seperti
  menulis "lihat buku alamat nomor 7". Analogi berhenti di sini: database bisa
  mengambil keduanya dalam hitungan milidetik, manusia harus membuka buku.
- **Contoh konkret:** Atribut produk di-embed. Ulasan produk disimpan di koleksi
  `ulasan` dengan `produk_id`, karena jumlahnya bisa ribuan.
- **Salah kaprah umum:** (1) "Di MongoDB semuanya di-embed." Array yang terus
  bertambah membuat dokumen membesar. (2) "Salinan data selalu buruk." Harga saat
  membeli memang harus disalin ke pesanan. (3) "Reference menjaga hubungan
  seperti foreign key." MongoDB tidak memeriksa bahwa `_id` yang dirujuk ada.
- **Pendalaman:** [S] Pola gabungan: simpan beberapa item terbaru di dokumen
  induk dan seluruhnya di koleksi terpisah. Batasi array dengan `$slice`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Profil pengguna memiliki alamat pengiriman (paling banyak
  beberapa) dan riwayat klik (puluhan per hari). Mana yang Anda embed?
- **Pertanyaan varian:** Halaman daftar menampilkan 50 buku beserta rata-rata
  bintang, dihitung dari ribuan ulasan di koleksi lain. Halaman itu lambat. Apa
  usul Anda, dan apa biayanya?
- **Kriteria tuntas:** Alamat di-embed karena sedikit, terbatas, dan dibaca
  bersama profil; klik di-reference (koleksi sendiri) karena tumbuh terus. Varian:
  simpan jumlah ulasan dan total bintang di dokumen buku, diperbarui saat ulasan
  ditulis; biayanya penulisan tambahan dan risiko angka tidak selaras.
- **Jawaban keliru yang lazim:** "Semua di-embed agar tidak perlu join."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Nama merek diubah di koleksi `merek`. Apa
  yang dilihat lewat salinan di dokumen barang, dan lewat rujukan?
- **Perintah:**
  ```
  mq --eval 'const l = db.getSiblingDB("latihan"); l.dropDatabase();
  l.merek.insertOne({_id: "m1", nama: "Nusa"});
  l.barang.insertMany([{_id: 1, merek_id: "m1", merek_salinan: "Nusa"}, {_id: 2, merek_id: "m1", merek_salinan: "Nusa"}]);
  l.merek.updateOne({_id: "m1"}, {$set: {nama: "Nusantara"}});
  const b = l.barang.findOne({_id: 1});
  print("salinan: " + b.merek_salinan);
  print("rujukan: " + l.merek.findOne({_id: b.merek_id}).nama);
  l.barang.updateOne({merek_id: "m1"}, {$set: {merek_salinan: "Nusantara"}});
  print(l.barang.countDocuments({merek_salinan: "Nusa"}))'
  ```
- **Hasil diharapkan:** `salinan: Nusa`, `rujukan: Nusantara`, lalu `1`
  (`updateOne` hanya mengubah satu dokumen; masih ada satu yang tertinggal).
- **Gerbang 2:** Salinan harus diperbarui oleh kode Anda. Untuk semua salinan
  dipakai `updateMany`.
