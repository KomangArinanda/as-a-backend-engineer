# K3. Lock dengan SET NX dan TTL [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Dua petugas piket sama-sama mengisi dispenser karena tidak tahu
  yang lain sudah mengerjakannya.
- **Inti:** Sebelum bekerja, pasang tanda di tempat yang dilihat semua. Yang
  gagal memasang tanda tidak mengerjakan. Tanda itu disebut lock.
- **Istilah:** *instance* (satu salinan aplikasi), *job* (pekerjaan yang bukan
  jawaban langsung atas request pengguna), *lock* (tanda "sedang dikerjakan"),
  *TTL* (umur key).
- **Analogi:** Kunci kamar mandi bersama. Analogi berhenti di sini: lock di Redis
  terbuka sendiri saat umurnya habis, walaupun pemakainya masih di dalam.
- **Mekanisme:**
  1. `SET nama pemilik NX PX umur`. `NX`: hanya bila key belum ada. `PX`: umur
     dalam milidetik. Keduanya dalam satu perintah.
  2. Jawaban `OK` berarti lock didapat.
  3. Selesai bekerja, hapus key hanya bila isinya masih nama pemilik sendiri,
     dengan script Lua.
  4. Bila pemilik mati, TTL membuang lock.
- **Contoh:** dua instance, satu key `lock:rekap`; yang kedua melewati job.
- **Salah kaprah:** "Cukup `SETNX`, umurnya menyusul." "Melepas lock cukup dengan
  `DEL`." Bisa menghapus lock milik orang lain.
- **Rangkuman:** pasang dengan `NX` dan `PX`; beri nama pemilik; lepas hanya
  milik sendiri.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tiga instance menjadwalkan job yang sama tiap menit, tetapi jam
  mereka selisih beberapa detik. Job selesai dalam 1 detik dan lock langsung
  dilepas. Berapa kali job dikerjakan dalam satu menit?
- **Pertanyaan varian:** Dua job yang berbeda memakai nama key yang sama,
  `lock:job`. Apa akibatnya?
- **Kriteria tuntas:** Sampai 3 kali: lock hanya mencegah jalan bersamaan, bukan
  pengulangan sesudahnya. Perlu tanda "periode ini sudah dikerjakan". Varian:
  keduanya saling menghalangi, sehingga salah satu bisa terlewat.
- **Jawaban keliru yang lazim:** "Sekali, karena ada lock."

## Hands-on
- **Persiapan penjelasan:** `a` dan `b` adalah dua pemilik. Jawaban gagal dari
  `SET ... NX` tampil sebagai baris kosong.
- **Prediksi (pertanyaan ke mentee):** Sesudah `a` memasang lock berumur 5 detik
  dan Anda menunggu 6 detik tanpa melepasnya, apa jawaban untuk `b`?
- **Perintah:**
  ```
  rc SET latihan:lock a NX PX 5000
  rc SET latihan:lock b NX PX 5000
  rc GET latihan:lock
  sleep 6
  rc SET latihan:lock b NX PX 5000
  rc DEL latihan:lock
  ```
- **Hasil diharapkan:** `OK`, baris kosong, `a`, lalu `OK`, dan `1`.
- **Gerbang 2:** `a` tidak pernah melepas, tetapi umur key habis. Itu yang
  mencegah lock tertahan selamanya.
