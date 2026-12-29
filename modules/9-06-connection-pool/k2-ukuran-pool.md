# K2. Ukuran pool dan hukum Little [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Berapa loket yang perlu dibuka agar antrean tidak memanjang?
- **Inti:** Rata-rata koneksi yang sibuk sama dengan jumlah request per detik
  dikali lama tiap request memegang koneksi. Pool yang lebih besar hanya
  membantu selama database masih punya tenaga menganggur.
- **Istilah:** *throughput* (request selesai per detik), *hukum Little*
  (sibuk = laju kedatangan x lama dipegang), *p95* (95 dari 100 request selesai
  dalam waktu ini atau kurang).
- **Analogi:** Loket bank. Analogi berhenti di sini: menambah loket tidak
  menambah CPU database; semua koneksi berbagi mesin yang sama.
- **Mekanisme:**
  1. Ukur laju dan lama pinjam, lalu kalikan.
  2. Beri sedikit ruang untuk lonjakan.
  3. Uji beberapa ukuran dan baca `active` dan `pending`.
- **Contoh konkret:** 100 request per detik x 0,05 detik = 5 koneksi sibuk.
- **Salah kaprah umum:** "Pool makin besar makin cepat." "Ukuran pool mengikuti
  jumlah pengguna."
- **Rangkuman:** hitung; uji; berhenti membesarkan saat throughput tidak naik.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah layanan menerima 200 request per detik, masing-masing memegang koneksi 20 milidetik, pool berukuran 10. Besok sebuah perubahan membuat tiap request memegang koneksi 500 milidetik. Apa yang terjadi?
- **Pertanyaan varian:** Database dipindahkan ke kota lain, sehingga tiap query bertambah 20 milidetik hanya untuk perjalanan. Laju request tetap. Apa pengaruhnya pada jumlah koneksi yang sibuk dan pada keputusan ukuran pool?
- **Kriteria tuntas:** Dari 4 koneksi sibuk menjadi 100; pool 10 hanya sanggup sekitar 20 per detik, antrean tumbuh, request terkena timeout. Varian: koneksi sibuk bertambah karena dipegang lebih lama; CPU database tidak ikut bertambah berat, sehingga pool sedikit lebih besar masuk akal selama di bawah batas; mengurangi jumlah perjalanan juga membantu.
- **Jawaban keliru yang lazim:** "Pool 10 cukup, karena request-nya tetap 200 per detik."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Query `/api/produk` memegang koneksi sekitar 0,05 detik. Dengan pool 2, kira-kira berapa request per detik paling banyak?
- **Perintah:**
  ```
  export POOL=2; nyala
  python3 beban.py /api/produk 200 20
  unset POOL; mati
  ```
- **Hasil diharapkan:** Kurang lebih `request_per_detik=37`, `koneksi_aktif_puncak=2`, `antrean_puncak` sekitar 18. Batas teorinya 2 / 0,05 = 40.
- **Gerbang 2:** Pool penuh dan sisanya mengantre; hasilnya dekat dengan hitungan hukum Little.
