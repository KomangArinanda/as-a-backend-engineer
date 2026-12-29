# K1. Fixed window, sliding window, token bucket [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Satu orang mengambil minuman gratis puluhan kali, dan orang
  lain tidak kebagian.
- **Inti:** Tiap pengguna diberi jatah permintaan per waktu. Yang melebihi jatah
  ditolak sementara. Ini disebut rate limiting.
- **Istilah:** *request* (satu permintaan), *rate limit* (batas jumlah request
  per waktu), *429* (kode jawaban "terlalu banyak request"), *burst* (lonjakan
  banyak request sekaligus).
- **Analogi:** Kupon makan. Analogi berhenti di sini: kupon berupa kertas,
  sedangkan jatah di aplikasi dihitung ulang dari waktu.
- **Mekanisme:**
  1. *Fixed window*: waktu dipotong menjadi jendela, misalnya per menit. Tiap
     jendela punya penghitung sendiri yang mulai dari nol.
  2. *Sliding window*: hitung request yang diterima dalam 60 detik terakhir,
     dihitung mundur dari sekarang. Bentuk log menyimpan waktu tiap request.
     Bentuk penghitung memperkirakan dari dua jendela.
  3. *Token bucket*: ember berisi token. Tiap request mengambil satu. Token
     bertambah dengan laju tetap sampai kapasitas penuh.
- **Contoh:** kapasitas 10, satu token tiap 10 detik: boleh 10 sekaligus,
  sesudahnya rata-rata 6 per menit.
- **Salah kaprah:** "Batas 10 per menit berarti tidak pernah lebih dari 10 dalam
  60 detik." Tidak benar untuk fixed window. "Token bucket menjalankan timer."
  Tidak perlu: isi dihitung saat request datang.
- **Rangkuman:** fixed window paling sederhana; sliding window lebih rata; token
  bucket mengizinkan burst yang terbatas.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Token bucket berkapasitas 5, satu token tiap 2 detik. User diam
  satu menit, lalu mengirim 8 request sekaligus, kemudian satu request tiap detik
  selama 4 detik. Berapa yang diterima?
- **Pertanyaan varian:** Batas 3 per menit. Request datang pukul 10:00:50, :55,
  :58, 10:01:02, dan :05. Berapa yang diterima fixed window (jendela mulai tiap
  :00), dan berapa sliding window log yang hanya mencatat request diterima?
- **Kriteria tuntas:** 7 (5 dari burst, lalu pada detik ke-2 dan ke-4). Varian:
  fixed window 5, sliding window 3.
- **Jawaban keliru yang lazim:** "Diam satu menit berarti punya 30 token."

## Hands-on
- **Persiapan penjelasan:** `INCR` menambah satu pada angka di Redis. `EXPIRE`
  memberi umur, sesudah itu key hilang. Fungsi `hit` adalah fixed window: paling
  banyak 3 request per jendela 10 detik yang mulai dari request pertama.
- **Prediksi (pertanyaan ke mentee):** Sesudah 5 request berturut-turut, lalu
  menunggu 11 detik, apa jawaban request ke-6?
- **Perintah:**
  ```
  hit() { local n; n=$(rc INCR "latihan:$1"); [ "$n" = 1 ] && rc EXPIRE "latihan:$1" 10 >/dev/null; if [ "$n" -le 3 ]; then echo "$n lolos"; else echo "$n ditolak"; fi; }
  rc DEL latihan:andi
  for i in 1 2 3 4 5; do hit andi; done
  sleep 11
  hit andi
  rc DEL latihan:andi
  ```
- **Hasil diharapkan:** `0` atau `1` dari `DEL`, lalu `1 lolos`, `2 lolos`,
  `3 lolos`, `4 ditolak`, `5 ditolak`, dan sesudah menunggu `1 lolos`.
- **Gerbang 2:** Key hilang saat umurnya habis, sehingga penghitung mulai dari
  nol. Penolakan tidak perlu dicabut oleh siapa pun.
