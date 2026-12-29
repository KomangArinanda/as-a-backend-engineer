# K3. Timeout dan leak detection [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Antre tanpa batas waktu membuat orang berdiri seharian.
- **Inti:** Setiap tahap menunggu harus punya batas. Koneksi yang dipinjam tetapi
  tidak dikembalikan disebut leak; leak detection mencatat siapa peminjamnya.
- **Istilah:** *timeout* (batas lama menunggu), *leak* (pinjaman yang tidak
  kembali), *stack trace* (daftar urutan method yang sedang dijalankan).
- **Analogi:** Perpustakaan dengan batas pinjam. Analogi berhenti di sini:
  peringatan HikariCP tidak mengambil kembali koneksinya.
- **Mekanisme:**
  1. `connection-timeout`: lama menunggu pinjaman (bawaan 30 detik, minimum
     250 ms).
  2. `statement_timeout` di PostgreSQL: lama satu query boleh berjalan.
  3. `leak-detection-threshold`: bawaan 0 (mati), minimum 2000 ms.
  4. `try-with-resources` memanggil `close()` walaupun terjadi error.
- **Contoh konkret:** pesan `Connection is not available, request timed out
  after ... (total=.., active=.., idle=.., waiting=..)`.
- **Salah kaprah umum:** "Menaikkan timeout memperbaiki pool yang habis."
  "Peringatan leak pasti berarti leak."
- **Rangkuman:** beri batas; baca angka di pesan error; selalu kembalikan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi memakai `connection-timeout` bawaan, sedangkan program di depannya menyerah sesudah 5 detik. Pool sedang penuh. Apa yang dialami pengguna dan apa yang masih terjadi di aplikasi?
- **Pertanyaan varian:** Sebuah method meminjam koneksi dan lupa mengembalikannya hanya ketika terjadi error yang muncul kira-kira sekali sehari, pool 10. Kapan gejalanya terasa, dan mengapa restart seolah memperbaikinya?
- **Kriteria tuntas:** Pengguna melihat gagal pada detik ke-5, tetapi request tetap menunggu sampai 30 detik dan bisa mengerjakan hal yang tidak lagi ditunggu; batas tunggu pool harus lebih pendek. Varian: sesudah sekitar 10 kejadian; restart membuka koneksi baru, sebabnya tetap ada.
- **Jawaban keliru yang lazim:** "Request berhenti otomatis ketika pengguna menyerah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pool berisi 2, batas tunggu 300 milidetik, 60 request datang 20 sekaligus. Apa yang terjadi pada sebagian request?
- **Perintah:**
  ```
  export POOL=2 SPRING_DATASOURCE_HIKARI_CONNECTIONTIMEOUT=300; nyala
  python3 beban.py /api/produk 60 20
  grep -m1 -o 'Connection is not available.*' a.log
  unset POOL SPRING_DATASOURCE_HIKARI_CONNECTIONTIMEOUT; mati
  pm -c "SET statement_timeout = '1s'" -c "SELECT pg_sleep(3)"
  ```
- **Hasil diharapkan:** Sebagian `gagal` dengan status `500` (di mesin uji 27 dari 60), lalu baris berisi `total=2, active=2, idle=0` dan `waiting` di atas 0. Perintah terakhir menampilkan `canceling statement due to statement timeout`.
- **Gerbang 2:** Timeout pertama membatasi antre di pool, yang kedua membatasi query di database.
