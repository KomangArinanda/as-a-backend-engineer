# K5. Cache stampede [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Stampede (thundering herd) terjadi ketika banyak request mengalami
  miss pada waktu yang hampir sama dan semuanya menyerbu database. Dua
  pemicunya: satu key yang sangat ramai habis, atau banyak key habis bersamaan.
- **Mekanisme:** Selama pemuat pertama belum mengisi cache, request lain juga
  miss. Query yang lambat memperlebar jendela itu, dan beban tambahan membuat
  query makin lambat. Untuk banyak key: tambahkan jitter (acak) pada TTL agar
  waktu habisnya tersebar. Untuk satu key ramai: hanya satu pemuat (single
  flight) memakai lock `SET lock:k token NX PX <ms>`; yang lain menunggu
  sebentar lalu membaca cache lagi. Lock wajib punya umur, dan dilepas hanya
  bila token masih milik sendiri (skrip Lua). Cara lain: perbarui sebelum
  habis, atau sajikan data lama sambil memuat ulang.
- **Analogi:** Toko membuka pintu dan seluruh antrean menuju satu kasir.
  Jitter adalah jam buka yang berbeda-beda; lock adalah satu orang yang
  mengambil barang untuk semua. Analogi berhenti di sini: request yang
  menunggu tetap memakan thread.
- **Contoh konkret:** Seratus produk dipanaskan sekaligus setelah deploy dengan
  TTL sama, lalu semuanya habis pada detik yang hampir sama.
- **Salah kaprah umum:** (1) "TTL lebih panjang menghilangkan stampede." Hanya
  menunda. (2) "Lock saja cukup." Seribu key tetap menghasilkan seribu query
  serentak. (3) "Lock tanpa umur lebih aman." Pemegang yang mati menahan semua.
- **Pendalaman:** [S] Early refresh probabilistik. [B] Lock terdistribusi tidak
  menjamin eksklusif bila pemegangnya terhenti lebih lama daripada umur lock.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah produk dihapus, tetapi tautannya sedang viral. Lock per
  key sudah terpasang, id yang tidak ada dijawab `404` dan tidak disimpan.
  Mengapa database tetap menerima query terus, dan apa perbaikannya?
- **Pertanyaan varian:** Jitter sudah terpasang, tetapi lonjakan tetap terjadi
  sesaat setelah Redis dinyalakan ulang dalam keadaan kosong. Mengapa jitter
  tidak menolong, dan apa yang Anda lakukan?
- **Kriteria tuntas:** Lock hanya menghemat bila hasil pemuat disimpan; tanpa
  salinan, tiap penunggu akhirnya memuat lagi. Simpan penanda "tidak ada" dengan
  TTL pendek dan buang saat data dibuat. Varian: jitter mengatur waktu habis,
  bukan cache kosong; panaskan bertahap, batasi pemuat per key dan jumlah query
  serentak.
- **Jawaban keliru yang lazim:** "Perbesar connection pool."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 1100 key ber-TTL 10 detik dan 1100 key
  ber-TTL 10 sampai 20 detik. Setelah 15 detik, berapa sisa tiap kelompok?
- **Perintah:**
  ```
  rc FLUSHDB
  seq 1 1100 | awk '{print "SET latihan:sama:" $1 " x EX 10"; print "SET latihan:acak:" $1 " x EX " 10 + ($1 % 11)}' | docker compose exec -T redis redis-cli --pipe
  sleep 15
  rc --scan --pattern 'latihan:sama:*' | wc -l
  rc --scan --pattern 'latihan:acak:*' | wc -l
  rc SET latihan:lock:7 pemilik-A NX PX 5000
  rc SET latihan:lock:7 pemilik-B NX PX 5000
  rc GET latihan:lock:7
  sleep 6
  rc SET latihan:lock:7 pemilik-B NX PX 5000
  rc FLUSHDB
  ```
- **Hasil diharapkan:** `replies: 2200`; sisa `0` dan `500`. `SET` pertama `OK`,
  kedua kosong (ditolak), `GET` `pemilik-A`, dan setelah 6 detik `OK`.
- **Gerbang 2:** Jitter menyebarkan waktu habis banyak key. Lock membatasi
  pemuat untuk satu key. Keduanya menjawab masalah yang berbeda.
