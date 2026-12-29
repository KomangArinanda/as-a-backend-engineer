# K1. Biaya koneksi dan ide pool [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Menelepon untuk tiap satu kalimat: menekan nomor, menunggu
  diangkat, menyebut nama, baru bicara satu kalimat, lalu tutup.
- **Inti:** Membuka koneksi ke database butuh beberapa langkah dan mahal
  dibanding query kecil. Pool membuka koneksi sekali, lalu meminjamkannya.
- **Istilah:** *koneksi* (sambungan terbuka ke database), *pool* (kumpulan
  koneksi siap pakai), *HikariCP* (pustaka pool bawaan Spring Boot).
- **Analogi:** Troli di toko swalayan: diambil, dipakai, dikembalikan. Analogi
  berhenti di sini: troli tidak pernah rusak diam-diam, koneksi bisa putus.
- **Mekanisme:**
  1. Membuka koneksi: sambungan jaringan, pemeriksaan password, dan database
     membuat satu proses khusus untuk koneksi itu.
  2. Pool membuka sejumlah koneksi di awal.
  3. `getConnection()` meminjam; `close()` mengembalikan, bukan memutus.
  4. Koneksi diganti berkala (`max-lifetime`, bawaan 30 menit).
- **Contoh konkret:** program `BiayaKoneksi.java` di hands-on.
- **Salah kaprah umum:** "`close()` pada koneksi dari pool memutus sambungan."
  "Pool membuat tiap query berjalan lebih cepat."
- **Rangkuman:** buka sekali; pinjam dan kembalikan; `close` berarti kembalikan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sesudah memakai pool, seorang rekan berharap laporan yang query-nya berjalan 30 detik ikut menjadi cepat. Apa yang Anda katakan, dan mengapa?
- **Pertanyaan varian:** Sebuah skrip berjalan sekali semalam dan hanya menjalankan satu query. Seberapa berguna pool di sana?
- **Kriteria tuntas:** Pool hanya menghemat biaya membuka koneksi; lama query tetap, karena database mengerjakan hal yang sama. Varian: hampir tidak berguna, koneksi hanya dibuka sekali.
- **Jawaban keliru yang lazim:** "Lebih cepat, karena pool mempercepat database."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Menurut Anda, berapa kali lebih lambat membuka koneksi baru tiap query dibanding memakai ulang satu koneksi?
- **Perintah:**
  ```
  java -cp "$(cat cp.txt)" BiayaKoneksi.java
  ```
- **Hasil diharapkan:** Dua baris. Di mesin uji kurang lebih `53.6 ms` untuk koneksi baru dan `0.7 ms` untuk koneksi yang dipakai ulang. Angka Anda bisa berbeda.
- **Gerbang 2:** Selisihnya adalah biaya membuka koneksi, bukan biaya query, sebab query-nya sama.
