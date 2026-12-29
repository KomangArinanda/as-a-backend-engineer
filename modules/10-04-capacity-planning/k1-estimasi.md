# K1. Estimasi QPS, penyimpanan, dan bandwidth [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Berapa porsi makanan yang harus disiapkan sebelum tamu datang?
- **Inti:** Estimasi adalah perkalian sederhana dari asumsi yang ditulis terang.
  Hasilnya cukup benar ordenya (puluhan, ratusan, ribuan), bukan tepat.
- **Istilah:** *QPS* (request per detik), *faktor puncak* (puncak dibagi
  rata-rata), *bandwidth* (banyak data yang dikirim per detik).
- **Analogi:** Menghitung konsumsi acara. Analogi berhenti di sini: data aplikasi
  tidak habis dimakan, ia menumpuk.
- **Mekanisme:**
  1. QPS rata-rata = pengguna harian x request per pengguna / 86.400.
  2. QPS puncak = rata-rata x faktor puncak.
  3. Bandwidth = QPS x ukuran satu jawaban.
  4. Penyimpanan = baris per hari x byte per baris x hari disimpan.
- **Contoh konkret:** 10.000 pengguna x 20 request = 200.000 sehari, sekitar 2,3
  per detik; dengan faktor puncak 5 sekitar 12 per detik.
- **Salah kaprah umum:** "Rata-rata sehari cukup untuk menentukan kapasitas."
  "Ukuran baris sama dengan jumlah ukuran kolomnya."
- **Rangkuman:** tulis asumsi; hitung puncak; ukur byte yang sebenarnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi absensi dipakai 3.000 mahasiswa, masing-masing satu request. Hampir semuanya absen dalam 10 menit sebelum kelas pukul 08.00. Rekan Anda membagi 3.000 dengan 86.400 dan menyimpulkan server paling kecil pasti cukup. Apa pendapat Anda? Sertakan angka.
- **Pertanyaan varian:** Tiap absen kini menyertakan foto 200 kilobyte yang disimpan, 3.000 absen per hari kuliah, 80 hari kuliah per semester. Berapa ruang yang dibutuhkan satu semester, dan apa yang belum masuk hitungan itu?
- **Kriteria tuntas:** Membagi dengan 600 detik, bukan 86.400: sekitar 5 request per detik (bila merata), kira-kira 144 kali lebih besar daripada 0,035. Varian: sekitar 48 GB; belum termasuk index, metadata, cadangan (backup), dan salinan.
- **Jawaban keliru yang lazim:** "3.000 / 86.400 sudah benar karena sehari ada 86.400 detik."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Satu jawaban `/api/produk/500` berisi nama, harga, dan deskripsi. Menurut Anda ukurannya berapa byte, dan bila 208 jawaban dikirim tiap detik, berapa kilobyte per detik?
- **Perintah:**
  ```
  nyala
  curl -s -o /dev/null -w 'badan=%{size_download} header=%{size_header}\n' localhost:59040/api/produk/500
  mati
  ```
- **Hasil diharapkan:** Kurang lebih `badan=258 header=107`. Jadi sekitar 54 KB per detik untuk badan jawaban saja, atau 76 KB per detik dengan header.
- **Gerbang 2:** Ukuran diukur, bukan ditebak; header ikut memakai bandwidth.
