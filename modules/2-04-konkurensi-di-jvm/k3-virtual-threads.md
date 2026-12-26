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
- **Jangan dipool, awasi cache per thread:** virtual thread dipakai sekali.
  Pool berisi virtual thread tetap membatasi konkurensi sebesar ukuran pool.
  `ThreadLocal` yang dipakai sebagai cache dibuat ulang untuk tiap tugas,
  sehingga memori bisa membengkak. Data yang hanya dibaca cukup satu salinan
  bersama.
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
- **Pertanyaan:** Tim menulis `Executors.newFixedThreadPool(200,
  Thread.ofVirtual().factory())` supaya "memakai virtual thread". Sepuluh ribu
  tugas yang masing-masing menunggu 200 ms tetap selesai sekitar 10 detik.
  Kenapa? Apa yang kamu ubah, dan bagaimana kalau database hanya punya 20 koneksi?
- **Pertanyaan varian:** Tiap request butuh 50 ms CPU murni dan 200 ms menunggu,
  di mesin 2 core. Kira-kira berapa request per detik paling banyak, dan apakah
  virtual thread bisa menaikkannya?
- **Kriteria tuntas:** Ukuran pool tetap membatasi 200 tugas sekaligus, apa pun
  jenis threadnya: 10.000 / 200 x 200 ms = 10 detik. Perbaikan:
  `newVirtualThreadPerTaskExecutor()`, lalu batasi akses database dengan
  semaphore atau pool koneksi (20), bukan dengan ukuran pool thread. Varian:
  2 core / 0,05 detik = sekitar 40 request per detik. Virtual thread tidak
  menaikkannya, karena batasnya CPU.
- **Jawaban keliru yang lazim:** "Naikkan pool jadi 10.000." "Virtual thread
  selalu lebih cepat."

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
