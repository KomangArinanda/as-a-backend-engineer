# K5. Cache stampede [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Pengumuman nilai hilang dari mading, lalu seratus mahasiswa
  serentak bertanya ke bagian akademik.
- **Inti:** Jangan biarkan semua salinan habis bersamaan, dan untuk satu
  salinan cukup satu orang yang mengambil ulang.
- **Istilah:** *request* (satu permintaan ke aplikasi), *stampede* (banyak
  request miss serentak lalu menyerbu database), *hot key* (key yang sangat
  sering dibaca), *jitter* (tambahan acak pada TTL), *lock* (tanda "sedang saya
  kerjakan").
- **Analogi:** Seluruh antrean menuju satu loket. Analogi berhenti di sini:
  request yang menunggu tetap memakai sumber daya server.
- **Mekanisme:**
  1. Key habis.
  2. Sebelum ada yang mengisinya lagi, request lain juga miss.
  3. Semuanya bertanya ke database.
  4. Database melambat, sehingga jeda kosong makin panjang.
- **Obat untuk banyak key:** jitter, agar waktu habis tersebar.
- **Obat untuk satu key ramai:** `SET lock:k token NX PX <ms>`. `NX`: hanya bila
  belum ada. `PX`: umur dalam milidetik. `token`: tanda pemilik. Yang gagal
  menunggu sebentar lalu membaca cache lagi, dengan batas percobaan. Lepaskan
  lock hanya bila token masih milik sendiri, memakai skrip kecil (bahasa Lua)
  yang dijalankan utuh oleh Redis.
- **Cara lain:** perbarui sebelum habis, atau berikan data lama sambil memuat
  yang baru.
- **Salah kaprah:** "TTL lebih panjang menghilangkan stampede." "Lock tanpa umur
  lebih aman."
- **Rangkuman:** jitter untuk banyak key; lock untuk satu key; lock selalu
  berumur.
- **Pendalaman:** [S] Early refresh probabilistik. [B] Lock ini tidak menjamin
  eksklusif bila pemegangnya terhenti lebih lama daripada umur lock.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Lock sudah dipasang. Pemegang lock gagal mengambil data dari
  database, lalu melepas lock tanpa mengisi cache. Apa yang dilakukan request
  yang menunggu? Apa risikonya bila database sedang rusak?
- **Pertanyaan varian:** 1.000 key disimpan serentak dengan TTL 600 detik
  ditambah acak 0 sampai 2 detik. Apakah masalah lonjakan selesai? Jelaskan
  dengan perkiraan angka.
- **Kriteria tuntas:** Penunggu lain mengambil lock dan mencoba, satu per satu,
  sampai batas tunggu; pengguna menunggu lama lalu tetap gagal, sehingga perlu
  batas dan jawaban gagal yang cepat. Varian: belum; sekitar 500 key habis tiap
  detik, sebaran harus jauh lebih lebar.
- **Jawaban keliru yang lazim:** "Tambah saja komputernya."

## Hands-on
- **Persiapan penjelasan:** baris `seq ... awk` membuat 2.200 perintah `SET`:
  1.100 key "sama" berumur 10 detik, 1.100 key "acak" berumur 10 sampai 20
  detik. `wc -l` menghitung baris, di sini jumlah key yang tersisa.
- **Prediksi (pertanyaan ke mentee):** Setelah 15 detik, berapa kira-kira sisa
  tiap kelompok?
- **Perintah, bagian 1 (jitter):**
  ```
  rc FLUSHDB
  seq 1 1100 | awk '{print "SET latihan:sama:" $1 " x EX 10"; print "SET latihan:acak:" $1 " x EX " 10 + ($1 % 11)}' | docker compose exec -T redis redis-cli --pipe
  sleep 15
  rc --scan --pattern 'latihan:sama:*' | wc -l
  rc --scan --pattern 'latihan:acak:*' | wc -l
  ```
- **Perintah, bagian 2 (lock):**
  ```
  rc SET latihan:lock:7 pemilik-A NX PX 5000
  rc SET latihan:lock:7 pemilik-B NX PX 5000
  rc GET latihan:lock:7
  sleep 6
  rc SET latihan:lock:7 pemilik-B NX PX 5000
  rc FLUSHDB
  ```
- **Hasil diharapkan:** `replies: 2200`; sisa `0` dan `500`. `SET` pertama `OK`,
  kedua kosong (ditolak), `GET` `pemilik-A`, dan setelah 6 detik `OK`.
- **Gerbang 2:** Jitter dan lock menjawab dua masalah yang berbeda.
