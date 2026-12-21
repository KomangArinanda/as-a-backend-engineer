# K2. Thread pool, antrean, dan async yang terukur [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Thread itu mahal dan jumlahnya terbatas. Service tidak membuat
  thread baru per pekerjaan (`new Thread()`), tetapi memakai **thread pool**:
  sejumlah thread tetap yang mengambil pekerjaan dari **antrean**. Ukuran pool
  dan ukuran antrean adalah keputusan desain, karena menentukan apa yang
  terjadi saat beban melonjak: antre, ditolak, atau macet.
- **Mekanisme:** `ThreadPoolExecutor` punya jumlah thread (core dan max),
  antrean (`ArrayBlockingQueue` berbatas, atau `LinkedBlockingQueue` yang
  bisa tanpa batas), dan kebijakan saat penuh (`AbortPolicy` melempar
  `RejectedExecutionException`, `CallerRunsPolicy` memaksa pemanggil bekerja
  sendiri sehingga laju masuk melambat). Antrean tanpa batas tampak aman,
  tetapi menyembunyikan masalah: antrean membengkak sampai memori habis.
  Untuk pekerjaan yang menunggu I/O, hitung ukuran pool dengan
  **Hukum Little**: `thread ≈ laju request × waktu tunggu per request`.
  `CompletableFuture` menjalankan beberapa panggilan paralel di pool itu dan
  menggabungkan hasilnya. Selalu beri **timeout** dan **fallback**, supaya satu
  service lambat tidak menahan semuanya.
- **Analogi:** loket bank dengan 2 petugas dan 2 kursi tunggu. Orang ketiga
  dan keempat duduk, kelima ditolak dengan sopan. Tanpa batas kursi, antrean
  memenuhi jalan sampai bank tutup.
- **Contoh konkret:** halaman dashboard memanggil tiga service (profil,
  order, saldo) sekaligus. Satu service 5 detik lambat. Dengan timeout 1
  detik dan fallback, halaman tetap muncul dengan data seadanya.
- **Salah kaprah umum:** (1) "Makin banyak thread makin cepat." Lewat titik
  tertentu, thread malah rebutan CPU dan memori. (2) "Antrean tanpa batas
  itu aman." Ia hanya memindahkan masalah ke memori. (3) "Task induk boleh
  menunggu task anak di pool yang sama." Kalau semua thread dipakai induk,
  anak tidak pernah dapat giliran: **deadlock** (macet selamanya).
- **Pendalaman:** [S] **virtual thread**: thread ringan yang murah dibuat,
  cocok untuk banyak pekerjaan yang menunggu I/O. Tetap butuh batas
  konkurensi ke resource hilir (DB, service lain). Hati-hati *pinning*.
  TODO(verify): ukur sendiri di VPS, jangan mengutip angka orang lain.
  [B] `ForkJoinPool` dan parallel stream untuk kerja CPU-bound.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Endpoint dashboard memanggil tiga service lewat pool 2
  thread dengan antrean `LinkedBlockingQueue` tanpa batas. Satu service
  luar tiba-tiba lambat 30 detik. Apa yang terjadi pada endpoint lain yang
  memakai pool yang sama, dan apa yang terjadi pada memori seiring waktu?
- **Pertanyaan varian:** Pool 2 thread. Task A menjalankan `pool.submit(B).get()`.
  Dua task A masuk bersamaan. Kenapa tidak ada yang selesai?
- **Kriteria tuntas:** Dua thread habis menunggu service lambat, request lain
  menumpuk di antrean tanpa batas: latensi naik dan memori ikut membengkak.
  Perbaikan: antrean berbatas, kebijakan penolakan, timeout, pool terpisah
  per service (bulkhead). Varian: kedua thread dipegang task A yang menunggu B,
  B menunggu thread bebas yang tidak ada. Deadlock. Perbaikan: jangan
  menunggu di pool yang sama, atau pisahkan pool.
- **Jawaban keliru yang lazim:** "Tambah jumlah thread jadi 500." "Antrean
  tanpa batas supaya tidak ada request yang ditolak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pool 2 thread, antrean berbatas 2, enam
  task masing-masing 500 ms diserahkan sekaligus. Task mana yang diterima, dan
  mana yang ditolak? Lalu: apa yang terjadi kalau `Macet.java` (dua task
  yang menunggu anak di pool yang sama) dijalankan?
- **Perintah:** Simpan `Pool.java` (`new ThreadPoolExecutor(2, 2, 0, SECONDS,
  new ArrayBlockingQueue<>(2))`, enam kali `execute`, tangkap
  `RejectedExecutionException`), `Macet.java` (pool 2 thread, dua task yang
  masing-masing `pool.submit(...).get()`, tunggu dengan `get(3, SECONDS)`), dan
  `Async.java` (tiga `CompletableFuture.supplyAsync` di pool 4 thread, yang
  ketiga tidur 5 detik dengan `.completeOnTimeout("fallback", 1, SECONDS)`):
  ```
  cd ~/labs/jvm-lab
  java Pool.java
  java Macet.java
  java Async.java
  ```
- **Hasil diharapkan:** `Pool`: task 1-4 diterima (2 berjalan, 2 antre), task 5
  dan 6 ditolak. `Macet`: tercetak pesan macet setelah 3 detik. `Async`: hasil
  ketiganya tercetak dengan "fallback" untuk yang lambat, total sekitar 1
  detik, bukan 5.
- **Gerbang 2:** Kalau mentee memprediksi semua task diterima: tanya ke mana
  task ke-5 harus pergi kalau thread dan antrean penuh. Untuk `Macet`: minta
  mentee menggambar siapa menunggu siapa. Untuk `Async`: tanya kenapa total
  waktu bukan jumlah ketiganya (paralel) dan kenapa bukan 5 detik (timeout).
