# K3. Virtual thread: banyak tugas I/O tanpa banyak thread OS [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Platform thread** (thread biasa) dipetakan 1:1 ke thread sistem
  operasi: mahal dan jumlahnya terbatas. **Virtual thread** dikelola JVM dan
  murah dibuat, jadi satu tugas boleh punya satu virtual thread tanpa pool.
  Saat virtual thread menunggu I/O (tidur, jaringan, database lewat driver
  yang mendukung), JVM memarkirnya dan memakai **carrier thread**-nya untuk
  tugas lain. Cocok untuk banyak tugas yang kebanyakan menunggu.
- **Mekanisme:** Sejumlah kecil carrier thread (kira-kira sejumlah core)
  menjalankan banyak virtual thread bergantian. Virtual thread yang menunggu
  dilepas dari carrier, lalu dilanjutkan di carrier mana pun saat siap. Dua
  batas penting: (1) **pinning**: pada versi referensi, virtual thread yang
  menunggu di dalam blok `synchronized` menahan carrier-nya, jadi carrier
  tidak bisa dipakai tugas lain. Pakai `ReentrantLock` untuk bagian yang
  menunggu lama. (2) Virtual thread tidak menambah kapasitas resource hilir:
  pool koneksi database tetap berukuran sama.
- **Analogi:** kasir dengan banyak pelanggan yang sedang memilih barang.
  Kasir tidak menunggu satu pelanggan, ia melayani yang siap. Analogi ini
  berhenti di satu hal: kalau pelanggan menahan kasir di loket (pinning),
  kasir tidak bisa pindah.
- **Contoh konkret:** 10.000 tugas yang masing-masing tidur 200 ms. Dengan pool
  200 thread selesai kira-kira 10 detik. Dengan virtual thread selesai
  kurang dari 1 detik, karena semuanya menunggu bersamaan.
- **Salah kaprah umum:** (1) "Virtual thread membuat tiap tugas lebih cepat."
  Ia hanya membuat lebih banyak tugas bisa menunggu bersamaan. (2) "Tidak perlu
  batas konkurensi lagi." Database dan service luar tetap punya batas, jadi
  pakai semaphore atau pool koneksi. (3) "Cocok untuk semua pekerjaan." Pekerjaan
  CPU-bound tidak untung: jumlah core tetap batasnya.
- **Pendalaman:** [S] ukur pinning dengan `-Djdk.tracePinnedThreads=full`.
  [B] structured concurrency. TODO(verify): perilaku pinning pada versi
  referensi di `README.MD`, karena berubah antar versi JDK.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim mengganti pool 200 thread dengan satu virtual thread per
  request. Throughput di tes naik drastis, tetapi database mulai mengembalikan
  error `connection timeout`. Kenapa itu terjadi dan apa yang harus kamu ubah?
- **Pertanyaan varian:** Kamu memakai virtual thread untuk menghitung hash
  password (CPU berat). Apakah ada untungnya? Kenapa?
- **Kriteria tuntas:** Virtual thread menghilangkan batas thread, jadi ribuan
  request sekaligus menyerbu database yang pool koneksinya kecil. Perbaikan:
  batasi konkurensi ke database (semaphore atau pool koneksi), bukan menaikkan
  batas thread. Varian: tidak untung. Pekerjaan CPU-bound dibatasi jumlah
  core, tidak ada waktu menunggu yang bisa dimanfaatkan.
- **Jawaban keliru yang lazim:** "Naikkan ukuran pool database jadi 10.000."
  "Virtual thread selalu lebih cepat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 10.000 tugas yang masing-masing tidur
  200 ms. Berapa lama dengan pool 200 thread, dan berapa lama dengan virtual
  thread? Lalu: kalau tiap tugas tidur di dalam `synchronized`, apakah virtual
  thread tetap secepat itu?
- **Perintah:** Simpan `VT.java`: fungsi `uji(ExecutorService)` yang mengirim
  10.000 tugas (`Thread.sleep(Duration.ofMillis(200))`), menunggu selesai
  lewat `try (ex) {...}`, dan mengembalikan waktunya. Panggil dengan
  `Executors.newFixedThreadPool(200)` lalu `Executors.newVirtualThreadPerTaskExecutor()`.
  Simpan juga `Pin.java`: 10 tugas, tiap tugas tidur 500 ms, sekali di dalam
  `synchronized (objekSendiri)`, sekali di dalam `ReentrantLock` sendiri.
  ```
  cd ~/labs/jvm-lab
  java VT.java
  java -Djdk.virtualThreadScheduler.parallelism=2 -Djdk.virtualThreadScheduler.maxPoolSize=2 Pin.java
  ```
- **Hasil diharapkan:** `VT`: pool kira-kira 10.000 ms, virtual thread
  beberapa ratus ms. `Pin` dengan carrier dibatasi dua: `synchronized` kira-kira
  2.500 ms (pinning, 2 tugas sekaligus), `ReentrantLock` kira-kira 500 ms.
  Angka bisa berbeda per mesin. TODO(verify): ulang di VPS.
- **Gerbang 2:** Kalau mentee memprediksi `synchronized` sama cepat: tunjukkan
  angkanya, lalu tanya "Dengan carrier hanya dua, berapa tugas yang bisa
  menunggu bersamaan?" Tekankan bahwa batas carrier dibatasi hanya untuk
  mendemonstrasikan pinning. Di default, pada mesin banyak core, efeknya lebih kecil.
