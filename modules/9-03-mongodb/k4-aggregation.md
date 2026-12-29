# K4. Aggregation pipeline [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Aggregation pipeline** adalah rangkaian tahap. Keluaran satu tahap
  menjadi masukan tahap berikutnya. Dipakai untuk menghitung ringkasan, misalnya
  jumlah dan harga termurah per merek.
- **Mekanisme:** Tahap yang sering dipakai: `$match` (menyaring), `$group`
  (mengelompokkan; `_id` adalah kunci kelompok), `$sort`, `$limit`, `$project`
  (membentuk field), `$lookup` (mengambil dari koleksi lain), `$unwind` (memecah
  array menjadi satu dokumen per elemen). Urutan tahap mengubah hasil dan biaya.
  `$match` sedini mungkin mengurangi dokumen yang diproses, dan `$match` di awal
  dapat memakai index.
- **Analogi:** Ban berjalan di dapur: cuci, potong, masak, sajikan. Analogi
  berhenti di sini: database boleh menata ulang sebagian tahap selama hasilnya
  sama.
- **Contoh konkret:** Laptop aktif per merek: saring, kelompokkan, urutkan.
- **Salah kaprah umum:** (1) "Urutan tahap tidak penting." `$limit` sebelum
  `$sort` memberi jawaban lain. (2) "Ambil semua data ke aplikasi, lalu hitung di
  sana." Data berpindah jauh lebih banyak. (3) "`$lookup` sama murahnya dengan
  embed." Ia mencari di koleksi lain untuk setiap dokumen masukan.
- **Pendalaman:** [S] `$unwind` membuang dokumen yang array-nya kosong, kecuali
  memakai `preserveNullAndEmptyArrays`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Laporan meminta total nilai pesanan berstatus `lunas` per kota,
  lalu hanya kota dengan total di atas batas. Susun urutan tahapnya.
- **Pertanyaan varian:** Diminta: untuk tiap kota, rata-rata dari total belanja
  per pelanggan. Berapa tahap `$group` yang Anda perlukan, dan apa kuncinya?
- **Kriteria tuntas:** `$match` status, `$group` kota dengan `$sum`, `$match`
  total (setelah group, karena total baru ada di sana), lalu `$sort` bila perlu.
  Varian: dua; pertama per pelanggan (bersama kotanya) dengan `$sum`, lalu per
  kota dengan `$avg`.
- **Jawaban keliru yang lazim:** Menyaring total sebelum `$group`.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pipeline di bawah diakhiri `$sort` pada
  `_id` dan `$limit: 3`. Merek mana yang muncul?
- **Perintah:**
  ```
  mq --eval 'JSON.stringify(db.produk.aggregate([{$match: {kategori: "laptop", aktif: true}}, {$group: {_id: "$merek", jumlah: {$sum: 1}, termurah: {$min: "$harga"}}}, {$sort: {_id: 1}}, {$limit: 3}]).toArray())'
  ```
- **Hasil diharapkan:**
  `[{"_id":"Arunika","jumlah":2500,"termurah":19000},{"_id":"Bentala","jumlah":2500,"termurah":14000},{"_id":"Cakra","jumlah":2500,"termurah":19000}]`
- **Gerbang 2:** `"$merek"` dengan tanda `$` berarti "nilai field merek".
  `{$sum: 1}` menghitung satu untuk tiap dokumen.
