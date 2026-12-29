# Break-it

Hanya di lab (`~/labs/track9/9-03`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`.

## Skenario 1: Satu halaman produk makin lambat
- **Prasyarat:** review hasil lolos, aplikasi jalan (`nyala`). Jalankan
  `waktu /api/produk/42` sebagai pembanding.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  ```
  Beri tahu mentee: "Rekan memasang job pencatat stok gudang (`js/job-riwayat.js`).
  Sejak itu halaman produk 42 terasa lebih lambat daripada produk lain, dan makin
  lambat. Cari penyebabnya."
- **Gejala:** Tidak ada error. `waktu /api/produk/42` kurang lebih beberapa kali
  lebih lama daripada `waktu /api/produk/43`, padahal isi responsnya sama kecil.
  Angkanya naik turun antar percobaan.
- **Petunjuk 1 (penuntun):** Apakah yang dikirim ke pengguna sama dengan yang
  dibaca aplikasi dari database?
- **Petunjuk 2 (arah):** Ukur ukuran dokumennya, jalankan job sekali, lalu ukur
  lagi:
  ```
  mq --eval 'JSON.stringify(db.produk.aggregate([{$match: {_id: 42}}, {$project: {byte: {$bsonSize: "$$ROOT"}, entri: {$size: {$ifNull: ["$riwayat_stok", []]}}}}]).toArray())'
  mq --file /js/job-riwayat.js
  ```
- **Akar masalah:** Job menambah 500 entri ke array `riwayat_stok` di dalam
  dokumen produk setiap kali jalan, tanpa batas (dari sekitar 7,6 MB menjadi
  8 MB). Setiap pembacaan produk membawa seluruh array dari disk dan jaringan,
  walau aplikasi tidak menampilkannya. Pada 16 MB, penambahan berikutnya
  ditolak (`BSONObj size ... is invalid`).
- **Perbaikan benar:** Riwayat dipindahkan ke koleksi sendiri, satu catatan per
  dokumen, dengan index. Pindahkan data lama, buang array, lalu ubah job:
  ```
  mq --eval 'db.produk.aggregate([{$match: {_id: 42}}, {$unwind: "$riwayat_stok"}, {$project: {_id: 0, produk_id: "$_id", waktu: "$riwayat_stok.waktu", stok: "$riwayat_stok.stok", catatan: "$riwayat_stok.catatan"}}, {$merge: {into: "riwayat_stok"}}]); db.riwayat_stok.createIndex({produk_id: 1, waktu: -1})'
  mq --eval 'print(db.riwayat_stok.countDocuments({produk_id: 42})); db.produk.updateOne({_id: 42}, {$unset: {riwayat_stok: ""}})'
  cat > js/job-riwayat.js <<'EOF'
  // Job pencatat stok gudang. Satu catatan = satu dokumen.
  const toko = db.getSiblingDB('toko');
  const catatan = 'sinkron gudang '.repeat(60);
  const isi = [];
  for (let i = 0; i < 500; i++) isi.push({ produk_id: 42, waktu: new Date(), stok: i % 50, catatan: catatan });
  toko.riwayat_stok.insertMany(isi);
  print('job riwayat selesai');
  EOF
  mq --file /js/job-riwayat.js
  waktu /api/produk/42
  ```
  Jumlah yang dipindahkan sama dengan jumlah entri tadi, dan waktu kembali
  mendekati produk lain. Pindahkan dan periksa jumlahnya sebelum `$unset`.
  Menaikkan batas tidak bisa, dan `$slice` saja membuang riwayat.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Field array mana yang jumlahnya tidak Anda batasi,
  dan bagaimana tim mengetahui dokumen yang membesar sebelum pengguna mengeluh?"

## Skenario 2: Daftar kategori lambat setelah impor
- **Prasyarat:** `js/index.js` dari tugas mandiri sudah dijalankan, aplikasi
  jalan. Catat `waktu '/api/produk?kategori=laptop&maksHarga=100000'`.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  ```
  Beri tahu mentee: "Job impor katalog (`js/job-impor.js`) berjalan semalam dan
  melapor sukses. Pagi ini daftar produk per kategori lambat. Data tidak hilang."
- **Gejala:** Tidak ada error dan hasilnya tetap benar. Waktu daftar naik dari
  sekitar 0,01 detik menjadi kurang lebih 0,1 detik (berbeda antar mesin).
- **Petunjuk 1 (penuntun):** Bagaimana database menjalankan query itu sekarang?
  Bandingkan dengan catatan `## Sesudah`.
- **Petunjuk 2 (arah):** Periksa `db.produk.getIndexes()` lalu baca job impor.
- **Akar masalah:** Job membuat koleksi baru lalu mengganti yang lama. Index
  milik koleksi lama ikut hilang, sehingga query melakukan collection scan:
  `explain` menunjukkan `SORT > COLLSCAN`, dokumen diperiksa 100000.
- **Perbaikan benar:** Job menyiapkan index pada koleksi baru **sebelum**
  menukarnya:
  ```
  cat > js/job-impor.js <<'EOF'
  const toko = db.getSiblingDB('toko');
  toko.produk.aggregate([{ $set: { diimpor: new Date() } }, { $out: 'produk_baru' }]);
  toko.produk_baru.createIndex({ kategori: 1, harga: 1 });
  toko.produk_baru.renameCollection('produk', true);
  print('job impor selesai: ' + toko.produk.countDocuments() + ' produk');
  EOF
  mq --file /js/job-impor.js
  mq --eval 'ringkas(db.produk.find({kategori: "laptop", harga: {$lte: 100000}}).sort({harga: 1}).limit(20))'
  ```
  Hasilnya `LIMIT > FETCH > IXSCAN | dikembalikan=20 kunci=20 dokumen=20`. Membuat
  index manual sesudahnya hanya bertahan sampai impor berikutnya.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  ```
  Perintah ini menghapus job dan menjalankan `js/index.js` Anda lagi.
- **Pertanyaan pencegahan:** "Bagaimana daftar index yang wajib ada diperiksa
  otomatis setelah impor atau deploy?"
