# K3. Index dan explain [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Index** adalah daftar terurut berisi nilai field beserta penunjuk
  ke dokumennya. Tanpa index yang cocok, MongoDB memeriksa dokumen satu per satu
  (**collection scan**, `COLLSCAN`). `explain` memperlihatkan cara query
  dijalankan.
- **Mekanisme:** Dengan index, database melompat ke nilai yang dicari
  (`IXSCAN`), lalu mengambil dokumennya (`FETCH`). Bandingkan tiga angka:
  `nReturned` (dikembalikan), `totalKeysExamined` (entri index yang dibaca), dan
  `totalDocsExamined` (dokumen yang dibaca). Makin dekat ke `nReturned`, makin
  sedikit kerja terbuang. Pada compound index, urutan field menentukan hasil:
  umumnya field yang dicari sama persis dulu, lalu field pengurutan, lalu
  rentang. Bila urutan index tidak membantu pengurutan, muncul tahap `SORT`.
- **Analogi:** Index seperti daftar kata di belakang buku. Analogi berhenti di
  sini: daftar di buku tidak berubah, sedangkan index harus diperbarui pada
  setiap penulisan dan memakan memori.
- **Contoh konkret:** Query `{merek: "Nusa", stok: 0}` pada 100.000 produk.
- **Salah kaprah umum:** (1) "Ada index, berarti cepat." Lihat berapa dokumen
  yang diperiksa. (2) "Index sebanyak mungkin." Setiap index memperlambat
  penulisan. (3) "Waktu di satu percobaan sudah cukup." Waktu naik turun; lihat
  juga jumlah dokumen yang diperiksa.
- **Pendalaman:** [S] Index pada array (multikey) membuat satu entri per elemen.
  Partial index hanya memuat dokumen yang memenuhi syarat. **Unique index**
  menolak nilai (atau gabungan nilai) yang sudah ada.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Query mencari `kota` sama persis, `umur` dalam rentang, dan
  diurutkan menurut `daftar_pada`. Urutan field compound index apa yang Anda
  coba pertama, dan bagaimana membuktikannya?
- **Pertanyaan varian:** `explain` menunjukkan `IXSCAN`, 50.000 kunci, 50.000
  dokumen diperiksa, dan 50.000 dikembalikan. Index sudah tepat, tetapi halaman
  tetap berat. Mengapa, dan apa yang Anda ubah?
- **Kriteria tuntas:** `{kota: 1, daftar_pada: 1, umur: 1}` (sama persis,
  urut, rentang) lalu dibuktikan dengan `explain`: tidak ada `SORT` dan dokumen
  diperiksa mendekati yang dikembalikan. Varian: hasilnya memang terlalu banyak
  untuk satu halaman; batasi dan bagi per halaman, ambil hanya field perlu.
- **Jawaban keliru yang lazim:** "Buat index untuk tiap field."

## Hands-on
Perlu data lab (100.000 produk) dan fungsi `ringkas` dari `alat.js`.
- **Prediksi (pertanyaan ke mentee):** Setelah index pada `merek` dibuat, berapa
  kira-kira dokumen yang diperiksa untuk `{merek: "Nusa", stok: 0}`: jumlah yang
  dikembalikan, semua produk bermerek Nusa, atau semua produk?
- **Perintah:**
  ```
  mq --eval 'ringkas(db.produk.find({merek: "Nusa", stok: 0}))'
  mq --eval 'db.produk.createIndex({merek: 1})'
  mq --eval 'ringkas(db.produk.find({merek: "Nusa", stok: 0}))'
  mq --eval 'db.produk.dropIndex("merek_1").ok'
  ```
- **Hasil diharapkan:** pertama `COLLSCAN | dikembalikan=500 kunci=0
  dokumen=100000`; kedua `merek_1`; ketiga `FETCH > IXSCAN | dikembalikan=500
  kunci=12500 dokumen=12500`. Angka `ms` berbeda antar mesin. Perintah terakhir (menjawab `1`)
  menghapus index agar data lab kembali seperti semula.
- **Gerbang 2:** `createIndex({merek: 1})` menyusun index menaik pada `merek`.
  Syarat `stok` diperiksa sesudah dokumen diambil.
