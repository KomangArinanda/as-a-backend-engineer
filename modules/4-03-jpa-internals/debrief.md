# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa itu persistence context, kapan ia lahir dan mati, dan kenapa
   dua `find` untuk id yang sama bisa menghasilkan satu atau dua `SELECT`?
2. Bagaimana sebuah `UPDATE` bisa terjadi tanpa kamu memanggil `save`, dan di tiga saat
   mana flush terjadi? Kapan perubahan pada entity **tidak** ditulis, dan kenapa tanpa error?
3. Apa beda LAZY dan EAGER, apa itu proxy, dan kenapa mengganti semua relasi ke EAGER
   bukan perbaikan `LazyInitializationException`?
4. Siapa pemilik relasi dua arah, dan kenapa `@Data` pada entity berbahaya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Service pesanan dengan Spring Data JPA punya dua keluhan setelah rilis.
  Pertama, endpoint 'ubah alamat pengiriman' mengembalikan sukses, tetapi database tidak
  berubah. Metodenya memanggil `repo.findById`, mengubah field, dan sebuah rekan menambahkan
  `em.clear()` sesudah 'pembersihan memori'. Tidak ada error di log. Kedua, halaman daftar
  pesanan menjadi lambat sesudah data tumbuh, dan satu laporan melempar
  `LazyInitializationException` hanya di produksi, tidak di tes lokal." Jelaskan kemungkinan
  penyebab tiap masalah, bukti yang kamu kumpulkan (dengan perintah atau log, bukan tebakan),
  perbaikan yang benar, dan apa yang kamu ubah di tim supaya tidak terulang.
- **Kriteria tuntas:** (1) Perubahan hilang: entity detached atau transaksi tidak ada,
  atau `clear` sebelum flush, jadi dirty checking tidak melihatnya. Bukti: nyalakan log SQL,
  cari `update` yang tidak ada setelah `select`, cek isi database sesudah transaksi.
  Perbaikan: `@Transactional` di service, flush sebelum `clear` atau buang `clear`, atau
  `merge` untuk entity detached. (2) Lambat: N+1 (1 query induk, N query anak). Bukti:
  hitung baris `select` di log atau statistik Hibernate (`generate_statistics`),
  bandingkan dengan jumlah baris. Perbaikan: query yang membawa relasi yang dibutuhkan
  (`JOIN FETCH` atau `@EntityGraph`, 4-04), atau proyeksi. Bukan EAGER di semua relasi.
  (3) `LazyInitializationException`: koleksi LAZY dibaca di luar transaksi. "Hanya di
  produksi" bisa karena tes lokal memanggilnya di dalam transaksi tes, atau
  `open-in-view` menutupinya di satu jalur tetapi tidak di jalur lain (TODO(verify)).
  Perbaikan: batas transaksi di service, bukan di pemanggil. (4) Pencegahan tim: log SQL
  dan hitungan statement di tes, review untuk `clear`, `detach`, dan `@Data` di entity,
  aturan "tanpa EAGER" tanpa alasan tertulis, dan Flyway untuk skema (4-05).
  Bonus: menyebut cache level-2 dan bahayanya, serta `@Version` untuk perubahan bersamaan.
  TODO(mentor): menyebut batas modul ini dengan 4-04 (N+1) dan 4-08 (transaksi).
