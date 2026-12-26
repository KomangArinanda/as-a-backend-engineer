# K3. Garbage collection dan memory leak [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di Java kamu tidak membebaskan memori sendiri. **Garbage collector
  (GC)** membuang objek yang sudah tidak **terjangkau**. Sebuah objek terjangkau
  kalau ada jalur referensi dari **GC root** (variabel di stack thread yang
  hidup, field `static`, thread itu sendiri) sampai ke objek itu. **Memory leak**
  di Java artinya objek yang tidak kamu butuhkan lagi, tetapi masih terjangkau,
  jadi GC tidak boleh membuangnya.
- **Mekanisme:** GC menandai semua objek yang terjangkau dari root, lalu
  membuang sisanya. Karena itu GC tidak bisa menebak niatmu: `static Map` yang
  terus diisi dan tidak pernah dikosongkan tetap dianggap "dipakai". Penyebab
  leak yang paling sering di service: (1) `static` collection atau cache tanpa
  batas, (2) `ThreadLocal` yang tidak di-`remove()` di thread pool, karena thread
  hidup selamanya dan membawa isinya, (3) resource tidak ditutup (koneksi,
  stream), yang ditangani `try-with-resources`. Diagnosisnya: lihat kelas apa
  yang menumpuk di heap.
- **Analogi:** GC itu petugas kebersihan yang hanya membuang barang yang tidak
  ada di meja siapa pun. Kalau satu orang diam-diam menyimpan semua kertas di
  laci, petugas tidak akan menyentuhnya, sebanyak apa pun itu.
- **Contoh konkret:** `ThreadLocal` yang menyimpan user login dipasang di awal
  request dan tidak dibersihkan. Thread pool memakai ulang thread yang sama,
  jadi request berikutnya di thread itu bisa melihat user request sebelumnya.
  Ini bukan cuma leak memori, ini kebocoran data antar pengguna.
- **Salah kaprah umum:** (1) "Java punya GC, jadi tidak mungkin leak." Leak
  tetap mungkin, bentuknya referensi yang terlupa. (2) "Panggil `System.gc()`
  untuk membersihkan." Objek yang terjangkau tidak akan dibuang, berapa kali
  pun dipanggil. (3) "Memori naik berarti leak." Heap boleh naik sampai batas
  lalu turun saat GC jalan. Leak terlihat dari titik terendah yang terus naik.
- **Membaca log GC:** `34M->1M(60M)` berarti sebelum GC, sesudah GC, dan ukuran
  heap. Heap dibagi Young dan Old; `Pause Young` membersihkan bagian muda.
  Di histogram, `[B` sering teratas tetapi tidak menunjukkan pemiliknya; cari
  kelas buatan sendiri yang jumlahnya naik. Penahan leak tidak harus `static`:
  objek berumur panjang dengan daftar listener yang tidak pernah dilepas juga
  bisa.
- **Pendalaman:** [S] G1 dan ZGC: pause time dan throughput, dibaca dari log
  GC (`-Xlog:gc`). [S] heap dump dibuka di alat GUI (Eclipse MAT, VisualVM)
  untuk mencari objek penahan. [B] weak reference.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Objek A menunjuk B, B menunjuk A. Tidak ada lagi variabel atau
  field lain yang menunjuk keduanya. Apakah GC membuangnya? Kenapa?
- **Pertanyaan varian:** Sebuah cache dibatasi 10 kunci, tetapi service tetap
  `OutOfMemoryError`. Tiap nilai adalah daftar riwayat yang terus ditambah.
  Kenapa batasnya tidak menolong, dan bagaimana kamu membuktikannya?
- **Kriteria tuntas:** Dibuang, karena tidak terjangkau dari GC root; saling
  menunjuk tidak membuat objek terjangkau. Varian: yang dibatasi jumlah kunci,
  bukan ukuran isi; daftar di dalamnya tetap terjangkau dan tumbuh. Buktikan
  dengan histogram berulang atau heap dump, lalu batasi isi tiap nilai juga.
- **Jawaban keliru yang lazim:** "Tidak dibuang, karena masih ada yang
  menunjuk." "Cache berbatas pasti tidak leak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kamu menjalankan `Leak.java` (dari K2)
  dengan heap 256 MB dan melihat log GC. Setelah GC berjalan, apakah angka
  memori sesudah GC naik atau turun dibanding sebelumnya? Kelas apa yang
  paling banyak makan memori menurutmu?
- **Perintah:**
  ```
  cd ~/labs/jvm-lab
  java -Xmx256m -Xlog:gc:file=gc.log Leak.java > leak.out 2>&1 &
  sleep 3
  PID=$(pgrep -f "Leak.java" | head -1)
  jcmd $PID GC.class_histogram | head -8
  jcmd $PID GC.heap_info | head -4
  kill $PID
  head -6 gc.log
  ```
  Lalu tulis `Bocor.java`: `ExecutorService` dengan **satu** thread, `ThreadLocal<String>`
  yang diisi "admin" oleh request pertama dan tidak pernah di-`remove()`.
  Request kedua hanya membaca `ThreadLocal`. Cetak hasil keduanya.
- **Hasil diharapkan:** Baris pertama histogram adalah `[B` (array byte)
  dengan ukuran puluhan MB. `GC.heap_info` menunjukkan heap terpakai besar.
  Di `gc.log`, ukuran sesudah GC (angka setelah `->`) tidak turun jauh, karena
  objek masih terjangkau. `Bocor.java` mencetak `req-2 -> user=admin`: request
  kedua melihat data request pertama. TODO(verify): format baris gc.log di VPS.
- **Gerbang 2:** Kalau mentee memprediksi angka turun: ingatkan bahwa
  `KEEP` adalah field `static`, jadi sebuah GC root. Perbaikan `Bocor`: bungkus
  pemakaian dalam `try { ... } finally { USER.remove(); }`. Tanya: "Kenapa
  `finally`, bukan sesudah `return`?" (Supaya tetap jalan saat terjadi exception.)
