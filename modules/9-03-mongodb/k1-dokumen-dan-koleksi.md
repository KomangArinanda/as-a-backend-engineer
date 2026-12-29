# K1. Dokumen dan koleksi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** MongoDB menyimpan data sebagai **dokumen**, yaitu kumpulan pasangan
  nama dan nilai seperti isi formulir. Dokumen yang sejenis dikumpulkan dalam
  **koleksi**. Dokumen dalam satu koleksi boleh memiliki field yang berbeda.
  Setiap dokumen memiliki `_id` yang unik di koleksinya.
- **Mekanisme:** Dokumen disimpan sebagai BSON, bentuk biner yang mirip JSON
  tetapi membedakan tipe (angka bulat, desimal, teks, tanggal). Nilai boleh
  berupa dokumen lain atau array. Field di dalamnya ditunjuk dengan titik,
  misalnya `atribut.ram_gb`. Bila Anda tidak memberi `_id`, MongoDB membuat
  `ObjectId`. Secara bawaan bentuk dokumen tidak diperiksa; aturan bisa
  dipasang dengan **schema validator** (`$jsonSchema`).
- **Analogi:** Koleksi seperti map berisi formulir. Formulir laptop memiliki isian
  RAM, formulir kaos memiliki isian ukuran. Analogi berhenti di sini: map kertas
  tidak bisa mencari isian tertentu di ribuan formulir dengan cepat.
- **Contoh konkret:** Katalog toko: semua produk punya `nama`, `harga`, `stok`,
  tetapi isi `atribut` berbeda menurut kategori.
- **Salah kaprah umum:** (1) "Tanpa skema berarti tidak perlu dirancang." Skema
  tetap ada di kode yang membaca data. (2) "Field yang salah ketik akan
  menghasilkan error." Query hanya tidak menemukan apa pun. (3) "Angka dan teks
  angka sama saja." Tipe ikut dibandingkan.
- **Pendalaman:** [S] `ObjectId` memuat waktu pembuatan, sehingga urutannya
  kira-kira mengikuti waktu. Jangan mengandalkannya sebagai jam yang tepat.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua tim menulis ke koleksi yang sama: satu memakai field
  `harga`, yang lain `price`. Apa yang terjadi saat daftar produk diurutkan
  menaik menurut `harga`, dan bagaimana mencegahnya?
- **Pertanyaan varian:** Aplikasi versi lama menyimpan `telepon` sebagai satu
  teks, versi baru sebagai array. Apa yang harus dilakukan kode pembaca?
- **Kriteria tuntas:** Tidak ada error; dokumen tanpa `harga` dianggap kosong
  dan muncul paling depan pada urutan menaik. Dicegah dengan satu nama yang
  disepakati, validator yang mewajibkan `harga`, dan migrasi data lama. Varian:
  kode membaca dua bentuk selama masa peralihan, atau data lama dimigrasikan.
- **Jawaban keliru yang lazim:** "Database akan menolak dokumen dengan field
  yang berbeda."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Hanya satu barang yang punya field `promo`.
  Berapa barang yang cocok dengan syarat `promo` tidak sama dengan `true`?
- **Perintah:**
  ```
  mq --eval 'const l = db.getSiblingDB("latihan"); l.dropDatabase();
  l.barang.insertOne({_id: 1, nama: "Laptop A", atribut: {ram_gb: 16}});
  l.barang.insertOne({_id: 2, nama: "Kaos B", atribut: {ukuran: "M"}, promo: true});
  print(l.barang.countDocuments({"atribut.ram_gb": {$gte: 8}}));
  print(l.barang.countDocuments({promo: {$ne: true}}));
  try { l.barang.insertOne({_id: 1, nama: "dobel"}) } catch (e) { print(e.code) }'
  ```
- **Hasil diharapkan:** `1`, lalu `1` (Laptop A yang tanpa field `promo` ikut
  cocok), lalu `11000` (kode untuk
  `_id` yang sudah dipakai).
- **Gerbang 2:** `insertOne` menyimpan satu dokumen. Titik pada
  `atribut.ram_gb` masuk ke dokumen di dalam dokumen.
