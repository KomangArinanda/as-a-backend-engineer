# K3. Load test dan persentil [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Gladi resik: bagaimana tahu panggung kuat sebelum acara?
- **Inti:** Load test mengirim beban yang diatur dan mengukur hasilnya. Latency
  dibaca dengan persentil, bukan hanya rata-rata.
- **Istilah:** *load test* (uji beban), *persentil* p99 (99 dari 100 request
  selesai dalam waktu itu atau kurang), *warm-up* (pemanasan sebelum mengukur).
- **Analogi:** Nilai ujian satu kelas. Analogi berhenti di sini: satu pengguna
  mengirim banyak request, sehingga ia lebih mungkin kena yang lambat.
- **Mekanisme:**
  1. Tentukan target dan batas aman, hanya terhadap sistem milik sendiri.
  2. Lakukan warm-up, lalu ukur.
  3. Urutkan lama tiap request; ambil posisi ke-99% untuk p99.
  4. Catat juga gagal, throughput, dan CPU generator.
- **Contoh konkret:** Dari 200 lama terurut, p99 adalah nilai ke-198.
- **Salah kaprah umum:** "Rata-rata rendah berarti semua pengguna puas." "Sekali
  jalan sudah cukup."
- **Rangkuman:** warm-up; baca p50, p95, p99; periksa gagal dan generator.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua server melayani request yang sama banyak. p99 server A 100 milidetik, p99 server B 900 milidetik. Rekan Anda melaporkan "p99 gabungan 500 milidetik". Apakah laporan itu benar? Jelaskan.
- **Pertanyaan varian:** Hasil uji: p99 40 milidetik, tetapi 30% request gagal. Rekan Anda menyebut layanannya sangat cepat. Apa pendapat Anda?
- **Kriteria tuntas:** Tidak benar: persentil adalah posisi pada daftar terurut, jadi gabungan harus dihitung dari semua data kedua server, tidak boleh dirata-rata. Varian: request gagal sering dijawab cepat karena tidak dikerjakan; pisahkan latency sukses dan gagal, dan cari penyebab gagal dulu.
- **Jawaban keliru yang lazim:** "Benar, karena jumlah request-nya sama, tinggal dirata-rata."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Hanya satu request berlangsung pada satu waktu, dan query butuh 0,05 detik. Berapa throughput tertinggi yang mungkin?
- **Perintah:**
  ```
  nyala
  java -Xmx128m Beban.java serentak=1 detik=5 > /dev/null
  java -Xmx128m Beban.java serentak=1 detik=10
  mati
  ```
- **Hasil diharapkan:** Kurang lebih `throughput=18`, `rata_rata=55ms`, `p99` di bawah 100 milidetik, `gagal=0`. Batas teorinya 1 / 0,05 = 20.
- **Gerbang 2:** Satu pengguna tidak pernah membuat antrean; ia tidak bisa menunjukkan kapasitas.
