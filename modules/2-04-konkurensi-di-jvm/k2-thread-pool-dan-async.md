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
- **Urutan saat tugas masuk:** thread di bawah core dibuat dulu, lalu tugas
  masuk antrean, lalu (kalau antrean penuh) thread ditambah sampai max, baru
  kebijakan penolakan. `supplyAsync` tanpa executor memakai `commonPool`, yang
  ukurannya mengikuti jumlah CPU. Jangan menaruh panggilan I/O di sana.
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
- **Pertanyaan:** `ThreadPoolExecutor` dengan core 2, max 8, dan
  `ArrayBlockingQueue` berkapasitas 100. Lima puluh tugas yang lama selesainya
  masuk sekaligus. Berapa thread yang bekerja dan berapa tugas yang antre? Tugas
  keberapa yang membuat thread ketiga lahir, dan kenapa?
- **Pertanyaan varian:** Pool 4 thread tetap, antrean berbatas 1000,
  `AbortPolicy`. Tiap tugas menunggu 0,25 detik, dan tugas masuk 40 per detik.
  Apa yang terjadi pada antrean setelah 10 detik, lalu setelah satu menit? Apa
  yang kamu ubah?
- **Kriteria tuntas:** 2 thread bekerja, 48 antre. Antrean diisi dulu sampai
  penuh (100), jadi thread ketiga baru dibuat saat tugas ke-103. Varian:
  kapasitas pool hanya 4 / 0,25 = 16 tugas per detik, jadi antrean tumbuh
  sekitar 24 per detik (kurang lebih 240 setelah 10 detik), penuh sekitar detik
  ke-40, lalu tugas ditolak dan yang antre menunggu sekitar satu menit.
  Perbaikan: thread minimal sekitar 40 x 0,25 = 10 plus cadangan, antrean lebih
  pendek, dan timeout.
- **Jawaban keliru yang lazim:** "Langsung 8 thread karena max 8." "Tambah
  antrean supaya tidak ada yang ditolak."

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
