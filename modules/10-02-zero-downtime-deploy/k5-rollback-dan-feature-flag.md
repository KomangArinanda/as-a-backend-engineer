# K5. Rollback dan feature flag [W, feature flag S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Versi baru sudah terpasang, ternyata salah. Pengguna terus terkena selama Anda mencari sebabnya.
- **Inti:** *Rollback* adalah memasang lagi versi sebelumnya. *Feature flag* adalah sakelar yang menyalakan atau
  mematikan satu fitur tanpa deploy.
- **Istilah:** *artifact* (hasil build yang disimpan, di sini berkas `jar`), *roll forward* (memperbaiki dengan
  versi yang lebih baru).
- **Analogi:** Rollback seperti kembali ke resep lama. Flag seperti mencoret satu menu di papan tanpa mengganti
  juru masak. Analogi berhenti di sini: makanan yang sudah terjual tidak bisa ditarik, begitu juga data.
- **Mekanisme:**
  1. Simpan `jar` tiap rilis, jangan ditimpa.
  2. Rollback memakai urutan rolling yang sama dengan deploy.
  3. Rollback hanya aman bila tabel masih cocok untuk versi lama (expand belum di-contract).
  4. Flyway pada versi lama tidak menghapus migrasi yang lebih baru; ia memberi peringatan lalu tetap jalan.
  5. Flag dibaca saat request berjalan, sehingga diubah tanpa restart.
  6. Flag yang sudah selesai dipakai dihapus dari kode agar tidak menumpuk.
- **Salah kaprah umum:** "Rollback mengembalikan data." "Flag menggantikan pengujian."
- **Rangkuman:** siapkan jalan pulang sebelum pergi; data tidak ikut mundur; flag memisahkan deploy dari rilis.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Versi baru mengirim email tagihan ganda ke pelanggan. Anda rollback. Apa yang pulih dan apa
  yang tidak?
- **Pertanyaan varian:** Anda ingin fitur baru hanya terlihat oleh sebagian kecil pengguna. Apakah satu nilai
  `true` atau `false` cukup? Apa yang perlu ditambahkan?
- **Kriteria tuntas:** perilaku kode pulih; email yang sudah terkirim dan data yang sudah tertulis tidak, sehingga
  perlu tindakan terpisah. Varian: tidak cukup; perlu aturan siapa yang kena (daftar pengguna atau persentase
  yang konsisten per pengguna) yang diperiksa kode saat request.
- **Jawaban keliru yang lazim:** "Rollback membereskan semuanya."

## Hands-on
- **Persiapan penjelasan:** Kode diskon 10 persen sudah ikut di versi 1, tetapi dimatikan oleh baris `diskon` di
  tabel `fitur`.
- **Prediksi** (tanyakan): Bila baris itu diubah menjadi `true`, apakah aplikasi harus dinyalakan ulang?
- **Perintah:**
  ```
  nyala
  curl -s localhost:59028/api/produk/1; echo
  pm -d toko -c "UPDATE fitur SET aktif = true WHERE nama = 'diskon'"
  curl -s localhost:59028/api/produk/1; echo
  pm -d toko -c "UPDATE fitur SET aktif = false WHERE nama = 'diskon'"
  mati
  ```
- **Hasil diharapkan:** jawaban pertama tanpa `hargaDiskon`, jawaban kedua memuat `"hargaDiskon":4500`, tanpa
  restart. Rollback dipraktikkan di tugas mandiri.
- **Gerbang 2:** Memasang kode dan memperlihatkan fitur bisa dilakukan pada waktu yang berbeda.
