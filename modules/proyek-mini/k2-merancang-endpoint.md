# K2. Merancang endpoint [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Endpoint adalah pasangan metode HTTP dan path. Path menyebut benda, metode menyebut tindakan, status menyebut hasil. Tulis daftarnya sebelum menulis kode.
- **Mekanisme:** `GET` hanya membaca, `POST` membuat (`201` dan `Location`), `PUT` mengganti, `DELETE` menghapus (`204`). Gagal: `400` input salah, `404` tidak ada, `409` bertabrakan dengan keadaan data. Tindakan yang bukan CRUD murni ditulis sebagai sub-path dengan metode yang mengubah, misalnya `PUT /api/peminjaman/{id}/kembali`.
- **Analogi:** Loket: nama loket adalah path, jenis urusan adalah metode. Berhenti di sini: browser dan alat lain boleh mengulang `GET` kapan saja, sehingga `GET` tidak boleh mengubah data.
- **Contoh konkret:** `GET /api/anggota/1/perpanjang` yang dibuka tiga kali menambah perpanjangan tiga kali.
- **Salah kaprah umum:** (1) "Selalu `200`, hasilnya ditulis di body." (2) "`GET` paling mudah dicoba, jadi pakai untuk mengubah."
- **Pendalaman:** [S] idempotent: `PUT` diulang menghasilkan keadaan yang sama (4-06).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Seorang anggota ingin mengganti nomor HP-nya, dan nomor baru itu bisa saja sudah dipakai anggota lain. Rancang metode, path, status sukses, dan tiga status gagal.
- **Pertanyaan varian:** Rekan mengusulkan `GET /api/hapusKomentar?id=5`. Sebutkan dua hal yang Anda ubah dan alasannya.
- **Kriteria tuntas:** `PUT` pada path anggota itu (atau sub-path nomor HP), `200`; `400` format salah, `404` anggota tidak ada, `409` nomor sudah dipakai. Varian: metode `DELETE`, path `/api/komentar/5`.
- **Jawaban keliru yang lazim:** "`POST /api/gantiNomor` dan selalu `200`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Status apa yang keluar bila Anda meminta buku nomor 999, dan bila meminta `DELETE` yang belum dibuat?
- **Perintah:**
  ```
  api /api/buku/1
  api /api/buku/999
  api /api/buku/1 -X DELETE
  api /api/buku -i -H "$J" -d '{"judul":"Contoh","penulis":"Saya","stok":1}'
  ```
- **Hasil diharapkan:** `200`; `404` dengan `detail` `Buku 999 tidak ditemukan`; `405` sebelum tahap 2 (sesudahnya `204` atau `409`); `201` dengan header `Location`.
- **Gerbang 2:** Mentee membaca status dan menjelaskan artinya dengan kalimat sendiri.
