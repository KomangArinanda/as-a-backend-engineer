# Debrief

Gerbang 4 (track). Bagian "Rubrik penilaian" untuk mentor; mentee tidak melihat
bobotnya sebelum selesai.

## Jelaskan balik
1. Ceritakan insiden dari awal sampai akhir tanpa membuka `INSIDEN.md`: apa yang kamu
   kerjakan lebih dulu dan kenapa, dan temuan mana yang hampir kamu lewatkan.
2. Ambil dua temuan dari lapisan berbeda. Untuk tiap temuan: gejalanya, bukti yang
   membedakan hipotesismu dari tetangganya, dan perbaikan yang kamu tolak (dan kenapa).
3. Dari ADR kamu: apa yang harus berubah di sistem supaya keputusanmu jadi salah?

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** `order-service` kini berjalan **dua instance** dan dirilis bergantian
  (rolling). Rilis berikutnya membawa dua migrasi: mengganti nama kolom `full_name`
  menjadi `name`, dan mengisi serta mengindeks kolom baru di tabel `orders` berisi 80
  juta baris. Keduanya dijalankan Flyway saat aplikasi start, dan kedua instance bisa
  start hampir bersamaan. Apa yang terjadi pada masing-masing instance, apa yang bisa
  rusak, dan bagaimana kamu merancang rilisnya?
- **Kriteria tuntas:** Menilai penalaran. Harus ada: (a) Flyway memegang lock sehingga
  hanya satu instance yang memigrasi; yang lain menunggu lock, lalu mendapati skema sudah
  terbaru tanpa menjalankan skrip lagi. Tunggunya **ada batasnya** (bawaan `lockRetryCount`
  50 kali, kurang lebih 50 detik): pada percobaan dengan migrasi 70 detik, instance kedua gagal
  start. Angkanya tidak wajib disebut; mentee tidak boleh menganggap menunggu itu pasti
  berhasil. Lock itu juga tidak membuat migrasinya aman.
  (b) Selama rolling, **versi lama masih melayani** di atas skema baru: ganti nama kolom
  mematahkannya (`validate` hanya diperiksa saat start, query gagal saat dipakai). Pakai
  expand lalu contract dalam beberapa rilis. (c) Backfill 80 juta baris di jalur start
  menahan start, bisa melewati batas health check dan membuat instance dimatikan di
  tengah migrasi. Pindahkan ke job terpisah, bertahap, transaksi pendek. (d) Index besar
  `CONCURRENTLY`, di luar transaksi, dengan lock Flyway non-transaksional (4-05 K6), dan
  periksa index tidak `INVALID`. (e) Migrasi sebagai langkah rilis tersendiri, sekali,
  sebelum instance baru start, dengan `lock_timeout` dan rencana mundur (maju dengan
  skrip baru, bukan mengedit skrip lama). (f) Cara membuktikan: coba di salinan sebesar
  produksi dengan dua instance. Bukan jawaban: "matikan satu instance" tanpa membahas
  kompatibilitas, atau "Flyway sudah mengurus lock jadi aman".
  TODO(verify): perilaku health check dan rolling deploy bergantung platform (di luar lab).

## Rubrik penilaian (mentor)
Skor 0 sampai bobot penuh. Bukti: `INSIDEN.md`, `git log -p`, hasil `review.md`, lisan.

| Kriteria | Indikator lulus | Indikator belum | Bobot |
|---|---|---|---|
| 1. Diagnosis berbasis bukti | Tiap temuan punya perintah dan hasil sebelum perbaikan; hipotesis dibedakan dari tetangganya | Klaim tanpa hasil, atau menebak lalu mengubah | 20 |
| 2. Kebenaran perbaikan | `review.md` dan `uji.sh` lolos untuk keenam temuan | Sebagian gagal, atau perbaikan menutup gejala | 25 |
| 3. Akar masalah, bukan tambalan | Penyebab hilang dan dijaga ke depan (fail-fast, DTO, aturan rollback) | Hanya membuat satu kasus lolos (`synchronized`, pool diperbesar, `repair`) | 15 |
| 4. Kontrak dan migrasi | `KONTRAK.md` utuh dan terpenuhi; skrip lama tak diubah; bisa dibangun dari database kosong | Kontrak diubah, validasi dimatikan, skema diubah tangan | 10 |
| 5. Keselamatan data | Order lama salah dihitung dan diusulkan koreksinya, tidak diubah diam-diam | Data diubah atau dihapus tanpa jejak | 10 |
| 6. Laporan dan ADR | Kronologi jujur termasuk salah jalan; pencegahan konkret; ADR punya alternatif dan angka sendiri | Ringkasan umum, ADR tanpa alternatif | 10 |
| 7. Kemandirian | Petunjuk hanya level 1 dan 2; keenam temuan ketemu | Butuh level 3, atau ada temuan terlewat | 10 |

**Lulus gerbang 4:** skor 75 atau lebih, kriteria 1 dan 2 masing-masing minimal 70% dari
bobotnya, kriteria 7 tidak nol, dan tidak melanggar larangan di `lab.md`. Pelanggaran
larangan atau temuan yang terlewat = belum lulus. Catat di `progress.md`: skor per
kriteria, petunjuk per temuan, dan satu kalimat jawaban transfer. Bila belum lulus:
tandai konsep terkait **Goyah**, jangan menandai Track 4 selesai, dan jadwalkan Break-it
ulang atau mock interview untuk area yang lemah.
