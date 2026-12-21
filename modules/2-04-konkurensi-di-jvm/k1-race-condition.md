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
- **Pertanyaan:** Method `beli()` berisi `if (stok > 0) { stok--; }`. Di tes
  satu thread semuanya benar. Di production dengan 20 request bersamaan, stok
  akhir kadang -3. Jelaskan langkah demi langkah kenapa itu bisa terjadi.
- **Pertanyaan varian:** Kamu mengganti `HashMap` jadi `ConcurrentHashMap`,
  tetapi kodenya `int n = map.get("a"); map.put("a", n + 1);`. Apakah
  sekarang aman? Kenapa, dan bagaimana kamu memperbaikinya?
- **Kriteria tuntas:** Cek dan ubah bukan satu langkah atomik. Dua thread
  sama-sama lolos cek `stok > 0` sebelum salah satunya mengurangi, lalu
  keduanya mengurangi. Varian: tidak aman. Tiap panggilan atomik, tapi
  gabungan baca lalu tulis tidak. Perbaikan: `map.merge("a", 1, Integer::sum)`
  atau `compute`, atau `AtomicInteger` sebagai nilai.
- **Jawaban keliru yang lazim:** "Pakai `volatile` di `stok`." "Itu langka,
  abaikan saja."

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
  1000000. `int` biasa dan `HashMap` lebih kecil (kurang lebih 97-99% dari
  seharusnya) dan angkanya berbeda tiap dijalankan. Bisa sedikit berbeda per
  mesin. Di mesin dengan 1 CPU efeknya bisa lebih kecil. TODO(verify): ulang di VPS 1-2 CPU.
- **Gerbang 2:** Kalau mentee memprediksi `HashMap` benar karena "Java menjaga
  map": tunjukkan angkanya. Peringatkan juga bahwa `HashMap` dengan penulis
  paralel bisa lebih buruk dari sekadar hasil kurang. Jangan dipakai bersama
  untuk menulis. Tanya: "Kalau hasil kadang pas 1.000.000 di `int`, apakah
  berarti kodenya benar?" (Tidak, hanya kebetulan.)
