# K2. Hukum Little [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Berapa orang yang berada di dalam kantin pada satu saat?
- **Inti:** Rata-rata jumlah yang sedang dikerjakan (L) = laju selesai (λ) x lama
  tiap pekerjaan di dalam sistem (W). Berlaku selama sistemnya stabil.
- **Istilah:** *throughput* (selesai per detik), *latency* (lama satu request),
  *concurrency* (banyak request yang sedang berlangsung).
- **Analogi:** Pengunjung kantin. Analogi berhenti di sini: hukum ini tidak
  memberi tahu penyebab antrean, hanya hubungan antar angka.
- **Mekanisme:**
  1. Pilih batas sistem (seluruh aplikasi, atau hanya database).
  2. Samakan satuan: detik.
  3. Kalikan, lalu bandingkan dengan jatah (misalnya ukuran pool).
- **Contoh konkret:** 100 per detik x 0,3 detik = 30 request sedang berlangsung.
- **Salah kaprah umum:** "Latency naik pasti karena query melambat." "Satuan
  milidetik boleh langsung dikalikan."
- **Rangkuman:** L = λ x W; pilih batas yang jelas; selisih antar batas adalah waktu menunggu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah layanan memakai 200 thread, satu thread per request. Biasanya 30 request per detik dan tiap request selesai 0,2 detik. Hari ini layanan lain yang dipanggilnya melambat sehingga tiap request memakan 10 detik, sedangkan request tetap datang 30 per detik. Apa yang terjadi?
- **Pertanyaan varian:** Generator beban menjaga 50 request berlangsung terus-menerus dan rata-rata latency 250 milidetik. Berapa throughput-nya, dan apa yang terjadi pada angka itu bila latency menjadi dua kali lipat?
- **Kriteria tuntas:** Biasanya 6 thread sibuk; sekarang butuh 300, melewati 200, sehingga request menumpuk menunggu thread dan akhirnya gagal. Varian: 200 per detik; menjadi 100 per detik.
- **Jawaban keliru yang lazim:** "Tidak apa-apa, karena jumlah request per detik tidak berubah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Aplikasi dijalankan dengan pool 2 dan tiap query memegang koneksi sekitar 0,05 detik. Generator menjaga 10 request berlangsung. Berapa throughput dan rata-rata latency yang Anda perkirakan?
- **Perintah:**
  ```
  export POOL=2; nyala
  java -Xmx128m Beban.java serentak=10 detik=5 > /dev/null
  java -Xmx128m Beban.java serentak=10 detik=10
  unset POOL; mati
  ```
  Baris Beban pertama hanya pemanasan.
- **Hasil diharapkan:** Kurang lebih `throughput=38`, `rata_rata=260ms`, `antrean_puncak=8`. Periksa: 38 x 0,26 = sekitar 10.
- **Gerbang 2:** 10 berlangsung = 2 memegang koneksi + 8 menunggu.
