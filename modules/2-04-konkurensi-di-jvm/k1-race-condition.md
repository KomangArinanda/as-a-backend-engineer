# K1. Race condition dan operasi atomik [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Satu proses JVM menjalankan banyak thread, dan semuanya berbagi
  heap. Kalau dua thread membaca lalu mengubah data yang sama tanpa aturan,
  hasilnya bergantung pada siapa yang kebetulan lebih cepat. Itu **race
  condition**. Bahayanya: kode berjalan benar di tes satu thread, lalu
  merusak data di production tanpa error apa pun.
- **Mekanisme:** `x++` terlihat satu langkah, padahal tiga: baca, tambah,
  tulis. Dua thread bisa membaca nilai yang sama, lalu sama-sama menulis
  nilai+1, sehingga satu pembaruan hilang (**lost update**). Pola cek lalu
  ubah (`if (stok > 0) stok--`) rusak dengan cara yang sama: antara cek dan ubah,
  thread lain menyelinap masuk. Perbaikan: buat langkah itu **atomik**. Pilihan
  umum: `AtomicInteger` untuk satu angka, `ConcurrentHashMap.merge`/`compute`
  untuk map, dan `synchronized` (atau `Lock`) untuk blok yang menyentuh beberapa
  data sekaligus. `HashMap` biasa tidak aman dipakai banyak thread yang menulis.
- **Kunci dan invarian:** `synchronized` memakai kunci milik sebuah objek.
  Hanya thread yang meminta kunci yang sama yang saling menunggu. Method biasa
  mengunci `this`, method `static` mengunci class. Dua angka yang atomik
  sendiri-sendiri belum tentu cocok satu sama lain: kalau ada aturan yang
  melibatkan keduanya (invarian), penulis dan pembaca harus memakai kunci yang sama.
- **Analogi:** dua kasir menjual tiket terakhir. Keduanya melihat "sisa 1",
  keduanya menjual, dan stok jadi -1. Atomik berarti hanya satu kasir yang
  boleh melihat dan menjual dalam satu gerakan.
- **Contoh konkret:** 100 thread masing-masing menambah counter 10.000 kali.
  Seharusnya 1.000.000. Dengan `int` biasa hasilnya jauh lebih kecil dan
  berubah tiap dijalankan. Dengan `AtomicInteger` selalu 1.000.000.
- **Salah kaprah umum:** (1) "Kalau tes lulus, aman." Race condition jarang
  muncul di tes satu thread. (2) "`volatile` membuat `x++` aman." `volatile`
  hanya menjamin thread lain melihat nilai terbaru, bukan menggabungkan baca
  dan tulis jadi satu langkah. (3) "`ConcurrentHashMap` membuat semua kode aman."
  Hanya tiap operasinya yang atomik. `if (!map.containsKey(k)) map.put(k, v)`
  tetap bisa rusak. Pakai `putIfAbsent` atau `computeIfAbsent`.
- **Pendalaman:** [S] visibility dan *happens-before* (kenapa thread bisa tidak
  melihat perubahan thread lain). [S] race di level database butuh lock atau
  constraint DB (Track 4). [B] `LongAdder` untuk counter dengan kontensi tinggi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `class Hitung { static int total; synchronized void tambah()
  { total++; } }`. Tiap request memanggil `new Hitung().tambah()`. Sudah ada
  `synchronized`, tetapi `total` kadang kurang. Jelaskan langkah demi langkah
  kenapa, lalu perbaiki.
- **Pertanyaan varian:** `AtomicInteger n` menghitung pengunjung. Hadiah untuk
  pengunjung ke-100. Kode A: `if (n.incrementAndGet() == 100) kirim();`.
  Kode B: `n.incrementAndGet(); if (n.get() == 100) kirim();`. Mana yang aman,
  dan apa yang bisa terjadi pada yang lain?
- **Kriteria tuntas:** Tiap request mengunci objek barunya sendiri, jadi tidak
  ada yang saling menunggu, padahal `total` milik class. Dua thread membaca
  nilai yang sama dan satu pembaruan hilang. Perbaikan: `static synchronized`,
  satu objek kunci bersama, atau `AtomicInteger`. Varian: A aman karena tiap
  thread mendapat hasil penambahannya sendiri, tepat satu yang mendapat 100.
  B tidak: di antara tambah dan baca, thread lain bisa menambah, sehingga hadiah
  terkirim dua kali atau tidak sama sekali.
- **Jawaban keliru yang lazim:** "Sudah `synchronized`, pasti aman."
  "Pakai `volatile` di `total`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 100 thread, masing-masing menambah 10.000
  kali ke empat penghitung: `int` biasa, `AtomicInteger`, `HashMap`
  (`put(get+1)`), dan `ConcurrentHashMap.merge`. Mana yang menghasilkan
  1.000.000 persis? Berapa kali kamu harus menjalankannya sebelum hasil `int`
  biasa berubah-ubah?
- **Perintah:** Simpan `Race.java` (satu `ExecutorService` dengan 100 thread,
  `CountDownLatch` untuk menunggu selesai, lalu cetak keempat hasil), lalu:
  ```
  cd ~/labs/jvm-lab
  java Race.java
  java Race.java
  ```
- **Hasil diharapkan:** `AtomicInteger` dan `ConcurrentHashMap.merge` selalu
  1000000. `int` biasa dan `HashMap` lebih kecil (di satu mesin 10 core: `int` sekitar 99,4-99,7%, `HashMap` sekitar 95-98% dari
  seharusnya) dan angkanya berbeda tiap dijalankan. Bisa sedikit berbeda per
  mesin. Di mesin dengan 1 CPU efeknya bisa lebih kecil. TODO(verify): ulang di VPS 1-2 CPU.
- **Gerbang 2:** Kalau mentee memprediksi `HashMap` benar karena "Java menjaga
  map": tunjukkan angkanya. Peringatkan juga bahwa `HashMap` dengan penulis
  paralel bisa lebih buruk dari sekadar hasil kurang. Jangan dipakai bersama
  untuk menulis. Tanya: "Kalau hasil kadang pas 1.000.000 di `int`, apakah
  berarti kodenya benar?" (Tidak, hanya kebetulan.)
