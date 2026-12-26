# Debrief

## Jelaskan balik
1. Di mana validasi bentuk tinggal, di mana aturan bisnis, dan apa peran constraint database?
2. Kenapa satu advice lebih baik daripada `try-catch` per controller?
3. Untuk `400`, `422`, `409`, `500`: apa yang sebaiknya dilakukan klien?
4. Perubahan API mana yang aman, mana yang mematahkan?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Sistem klaim reimbursement karyawan: `POST /klaim` berisi nominal, tanggal
  kuitansi, kategori, dan nomor kuitansi opsional. Satu kuitansi hanya boleh diklaim sekali, ada
  plafon bulanan per karyawan, dan klaim yang sudah disetujui tidak bisa diubah. Bagian keuangan
  juga memasukkan klaim lewat berkas. Draf rekanmu: semua dicek dengan `if` di controller, setiap
  kegagalan dijawab `200` dengan `ok:false` plus `e.toString()`. Rilis berikutnya nomor kuitansi
  mau diwajibkan, padahal aplikasi lama masih dipakai." Rancang ulang: apa diperiksa di mana,
  status tiap kegagalan, bentuk body error, apa yang dijaga database, dan cara mewajibkan nomor.
- **Kriteria tuntas:** (1) Bentuk (nominal positif dan wajib, tanggal tidak di masa depan,
  kategori dikenal) di DTO dengan `@Valid`; plafon, klaim ganda, dan status di service dalam
  transaksi dengan kunci atau constraint (3-07). (2) Status beralasan dan konsisten: `400` bentuk,
  `409`/`422` aturan atau keadaan, `404` tidak ada, `500` generik ber-id. (3) Problem Details
  dengan `errors` per field, tanpa isi internal; rincian di log. (4) Jalur berkas memakai aturan
  yang sama; constraint unik dan `CHECK` sebagai jaring terakhir. (5) Nomor tidak langsung wajib
  di kontrak lama: versi baru atau tunggu klien lama pindah. TODO(mentor): bobot tiap poin dan
  batas "cukup".
