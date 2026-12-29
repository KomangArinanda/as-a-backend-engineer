# K2. Operasi atomik dan script Lua [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Dua kasir melihat papan "sisa 1 porsi" pada saat yang sama, dan
  keduanya menjualnya.
- **Inti:** Langkah yang saling bergantung harus dikerjakan sebagai satu
  kesatuan yang tidak bisa disela.
- **Istilah:** *atomik* (dikerjakan seluruhnya tanpa disela), *race condition*
  (hasil bergantung pada siapa yang lebih dulu), *script Lua* (program kecil yang
  dijalankan di dalam Redis).
- **Analogi:** Bilik ATM yang hanya muat satu orang. Analogi berhenti di sini:
  bila orang di bilik lama, di Redis semua pengguna lain ikut menunggu, bukan
  hanya pemakai rekening yang sama.
- **Mekanisme:**
  1. Redis menjalankan perintah satu per satu. Satu perintah seperti `INCR`
     sudah atomik.
  2. Dua perintah terpisah tidak atomik: perintah pengguna lain bisa masuk di
     antaranya.
  3. `EVAL` mengirim script Lua. Redis menjalankannya sampai selesai sebelum
     melayani perintah lain.
  4. `KEYS` berisi nama key, `ARGV` berisi nilai lain.
- **Contoh:** `INCR` dan `EXPIRE` digabung dalam satu script, sehingga tidak ada
  penghitung tanpa umur.
- **Salah kaprah:** "Redis single-threaded, jadi aplikasi saya pasti aman." Hanya
  tiap perintah yang aman. "Script Lua boleh mengerjakan apa saja." Script yang
  lama menahan semua pengguna Redis.
- **Rangkuman:** satu perintah atomik; rangkaian perintah tidak; script Lua
  menjadikan rangkaian atomik.
- **Pendalaman:** [S] `MULTI`/`EXEC` juga menjalankan sekumpulan perintah tanpa
  disela, tetapi tidak bisa memutuskan berdasarkan hasil bacaan di tengahnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu script memeriksa dan mengurangi stok di Redis. Sesudahnya
  aplikasi mencatat pesanan di database. Apakah keseluruhannya atomik? Apa yang
  bisa terjadi?
- **Pertanyaan varian:** Script menulis satu key, lalu baris berikutnya error.
  Menurut Anda, apakah tulisan pertama dibatalkan? Cara membuktikannya?
- **Kriteria tuntas:** Tidak: atomik hanya di dalam Redis. Bila penulisan
  database gagal, stok sudah berkurang tanpa pesanan. Varian: tidak dibatalkan;
  dibuktikan dengan `GET` key itu sesudah error.
- **Jawaban keliru yang lazim:** "Atomik berarti bila gagal semuanya batal."

## Hands-on
- **Persiapan penjelasan:** `x` dan `y` meniru dua pengguna yang membaca angka
  yang sama. `SKRIP` menambah angka hanya bila masih di bawah 3.
- **Prediksi (pertanyaan ke mentee):** Script `SKRIP` dijalankan dua kali saat
  angkanya 2. Apa jawaban masing-masing?
- **Perintah:**
  ```
  rc SET latihan:hitung 0
  x=$(rc GET latihan:hitung); y=$(rc GET latihan:hitung)
  rc SET latihan:hitung $((x+1)); rc SET latihan:hitung $((y+1))
  rc GET latihan:hitung
  rc EVAL "return redis.call('INCR', KEYS[1])" 1 latihan:hitung
  SKRIP="if tonumber(redis.call('GET', KEYS[1])) < 3 then return redis.call('INCR', KEYS[1]) end return 0"
  rc EVAL "$SKRIP" 1 latihan:hitung
  rc EVAL "$SKRIP" 1 latihan:hitung
  rc DEL latihan:hitung
  ```
- **Hasil diharapkan:** `OK`, `OK`, `OK`, `1` (dua penambahan, satu hilang),
  lalu `2`, `3`, `0`, `1`.
- **Gerbang 2:** Angka `1` setelah dua penambahan menunjukkan satu perubahan
  tertimpa. Di dalam script, bacaan dan perubahan tidak bisa disela.
