# K6. Transaksi [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Penulisan pada **satu dokumen** selalu atomik. **Transaksi** dipakai
  bila beberapa dokumen harus berubah bersama atau tidak sama sekali.
- **Mekanisme:** Buka **session**, mulai transaksi, lakukan operasi lewat session
  itu, lalu `commit` atau `abort`. Perubahan yang belum di-commit tidak terlihat
  dari luar. Operasi yang tidak memakai session berjalan di luar transaksi dan
  tidak ikut dibatalkan. Bila dua transaksi mengubah dokumen yang sama, salah
  satu mendapat `WriteConflict` berlabel `TransientTransactionError` dan boleh
  dicoba ulang seluruhnya. Batas umur transaksi bawaan pada lab ini 60 detik.
  Transaksi memerlukan replica set. TODO(verify): penolakan pada server tunggal.
- **Analogi:** Keranjang belanja yang baru dibayar di kasir: batal berarti semua
  barang kembali ke rak. Analogi berhenti di sini: barang di keranjang terlihat
  orang lain, perubahan dalam transaksi tidak.
- **Contoh konkret:** Mengurangi stok dan membuat pesanan.
- **Salah kaprah umum:** (1) "MongoDB tidak punya transaksi." (2) "Semua perlu
  transaksi." Bila data dibaca bersama, embed dalam satu dokumen sering cukup.
  (3) Di Spring, "`@Transactional` otomatis bekerja." Tanpa bean
  `MongoTransactionManager`, anotasi itu tidak membuat transaksi dan tidak
  memberi error.
- **Pendalaman:** [B] Transaksi lebih mahal daripada penulisan tunggal; jaga
  tetap singkat.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Memindahkan poin dari dompet A ke dompet B (dua dokumen).
  Perlukah transaksi? Bagaimana bila keduanya field pada satu dokumen keluarga?
- **Pertanyaan varian:** Transaksi gagal dengan `TransientTransactionError`. Apa
  yang diulang: operasi terakhir atau seluruh transaksi?
- **Kriteria tuntas:** Dua dokumen perlu transaksi agar tidak ada poin hilang atau
  muncul; satu dokumen cukup satu `updateOne` atomik. Varian: seluruh transaksi,
  karena perubahan sebelumnya sudah dibatalkan.
- **Jawaban keliru yang lazim:** "Ulangi operasi yang error saja."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Stok dikurangi di dalam transaksi yang
  belum di-commit. Berapa sisa stok yang dibaca dari dalam, dan dari luar?
- **Perintah:**
  ```
  mq --eval 'const l = db.getSiblingDB("latihan"); l.dropDatabase();
  l.stok.insertOne({_id: "kaos", sisa: 5});
  const s = db.getMongo().startSession(); const d = s.getDatabase("latihan");
  s.startTransaction();
  d.stok.updateOne({_id: "kaos"}, {$inc: {sisa: -1}});
  d.pesanan.insertOne({barang: "kaos"});
  print("di dalam: " + d.stok.findOne().sisa + ", di luar: " + l.stok.findOne().sisa);
  s.abortTransaction();
  print("sesudah abort: " + l.stok.findOne().sisa + ", pesanan: " + l.pesanan.countDocuments())'
  ```
- **Hasil diharapkan:** `di dalam: 4, di luar: 5`, lalu
  `sesudah abort: 5, pesanan: 0`.
- **Gerbang 2:** `d` adalah database yang terikat session; `l` tidak, sehingga
  `l` membaca keadaan di luar transaksi.
