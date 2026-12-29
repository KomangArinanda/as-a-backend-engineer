# Break-it (studi kasus)

Tidak ada server yang dirusak. "Sabotase" di sini sudah terjadi di dalam cerita:
mentor menampilkan bahan, mentee mendiagnosis. Tampilkan hanya bagian
**Sabotase** dan **Gejala** dulu. Semua keluaran adalah **ilustrasi**.

## Skenario 1: Penyaring gudang selalu kosong
- **Prasyarat:** review hasil lolos.
- **Sabotase (cerita):** Index `produk` dibuat dengan mapping untuk `nama` dan
  `merek`. Sebulan kemudian aplikasi mulai mengirim field baru `gudang`.
- **Gejala:** Staf memilih gudang `GD-BDG-02` dan daftar kosong. Tidak ada
  error. Potongan mapping:
  ```json
  { "nama":   { "type": "text" },
    "merek":  { "type": "keyword" },
    "gudang": { "type": "text",
                "fields": { "keyword": { "type": "keyword", "ignore_above": 256 } } } }
  ```
  Query dan jawabannya:
  ```json
  { "query": { "bool": { "filter": [ { "term": { "gudang": "GD-BDG-02" } } ] } } }
  { "hits": { "total": { "value": 0 } } }
  ```
  Satu dokumen yang pasti ada:
  ```json
  { "_id": "31", "_source": { "nama": "Kompor Lipat", "gudang": "GD-BDG-02" } }
  ```
- **Petunjuk 1 (penuntun):** Term apa yang tercatat di daftar untuk `gudang`?
- **Petunjuk 2 (arah):** Bandingkan tipe `gudang` dengan `merek`, lalu ingat apa
  yang dilakukan `term` terhadap kata yang dicari. Siapa yang memilih tipe itu?
- **Akar masalah:** Field tidak didaftarkan, sehingga dynamic mapping memberinya
  `text` dengan sub-field `.keyword`. Analyzer memecah nilainya menjadi potongan
  huruf kecil (kurang lebih `gd`, `bdg`, `02`), sedangkan `term` mencari
  `GD-BDG-02` utuh.
- **Perbaikan benar:** Segera: saring `gudang.keyword`. Tetap: index baru dengan
  `gudang` bertipe `keyword`, reindex, pindahkan aplikasi ke index baru; atur
  `"dynamic": "strict"` supaya field tak terdaftar ditolak. Mengganti `term`
  dengan `match` bukan perbaikan: `GD-BDG-01` bisa ikut lolos karena berbagi
  potongan.
- **Pemulihan lab:** tidak ada yang perlu dipulihkan.
- **Pertanyaan pencegahan:** "Bagaimana tim tahu ada field baru sebelum
  pengguna yang menemukannya?"

## Skenario 2: Harga lama dan produk hantu
- **Prasyarat:** skenario 1 selesai.
- **Sabotase (cerita):** Aplikasi menyimpan perubahan ke database, lalu memanggil
  Elasticsearch. Bila panggilan gagal, error dicatat lalu diabaikan supaya
  pengguna tidak melihat halaman gagal.
- **Gejala:** Pencarian menampilkan Lentera seharga 90000, halaman produk
  120000. Matras yang sudah dihapus masih muncul; diklik, halaman tidak
  ditemukan.
  ```
  database : id=17 Lentera harga=120000 ; id=23 (tidak ada)
  index    : _id=17 harga=90000         ; _id=23 Matras ada
  log      : 10:02:11 WARN update index gagal id=17: timeout (diabaikan)
             10:05:40 WARN hapus index gagal id=23: 503 (diabaikan)
  ```
- **Petunjuk 1 (penuntun):** Menurut log, langkah mana yang berhasil dan mana
  yang tidak?
- **Petunjuk 2 (arah):** Setelah baris log itu, siapa yang akan mencoba lagi?
- **Akar masalah:** Dual-write tanpa jaminan: database sudah commit, kiriman ke
  index gagal, dan tidak ada yang mengulang.
- **Perbaikan benar:** Outbox di transaksi yang sama, worker yang mengulang
  (termasuk perintah hapus), `_id` tetap dan versi eksternal. Data yang sudah
  berbeda diperbaiki dengan menyalin ulang dari database **dan** membuang
  dokumen yang tidak ada di database (cara aman: bangun index baru). Refresh
  tidak menolong: kiriman tidak pernah sampai.
- **Pemulihan lab:** tidak ada yang perlu dipulihkan.
- **Pertanyaan pencegahan:** "Angka apa yang dipantau agar selisih diketahui?"
