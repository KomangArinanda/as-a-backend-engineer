# K1. Tinjauan insiden [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Menangani insiden berarti bekerja dari janji ke bukti, baru ke perubahan: apa yang seharusnya
  terjadi, apa yang sebenarnya terjadi, mana yang paling merugikan, dan keputusan apa yang diambil.
- **Mekanisme:** (1) Ubah keluhan menjadi janji yang bisa diuji. (2) Tiru, lengkap dengan satu kontrol.
  (3) Persempit: amati di batas antarbagian. (4) Timbang akibatnya. (5) Ubah satu hal, ulangi bukti yang sama.
  (6) Tulis keputusan, termasuk yang sengaja belum diperbaiki.
- **Analogi:** Dokter jaga: bertanya keluhan, memeriksa, menangani yang mengancam lebih dulu, lalu mencatat.
  Analogi ini berhenti di satu titik: keadaan perangkat lunak biasanya bisa Anda tiru berulang kali.
- **Salah kaprah umum:** (1) "Sudah diubah, jadi sudah beres." Tanpa bukti ulang, belum. (2) "Keluhan paling
  nyaring adalah yang paling mendesak." (3) "Tidak ada error di log, jadi tidak ada masalah."
- **Pendalaman:** [S] Ubah tiap bukti menjadi pemeriksaan otomatis. [B] Tulis catatan insiden tanpa
  menyalahkan orang: garis waktu, sebab, dan pencegahan.

## Catatan halaman (untuk mentor)
`pages/k1-tinjauan-insiden.html` sengaja hanya mengajarkan cara kerja, dengan contoh di domain lain (pemesanan
ruang). Peta gejala ke sebab, alat per masalah, dan Hands-on tidak ada di halaman karena ini ujian. Jangan
menambahkannya sebagai petunjuk.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi absensi kelas. Dosen berkata, "Rekap minggu ini salah." Anda membuka kode dan
  menemukan satu baris yang menurut Anda mencurigakan. Apa yang Anda lakukan sebelum mengubah baris itu, dan
  mengapa?
- **Pertanyaan varian:** Sesudah perbaikan, rekap yang dikeluhkan dosen sekarang benar. Apa lagi yang Anda
  periksa sebelum mengatakan selesai, dan apa yang Anda tulis bila masih ada yang belum diperiksa?
- **Kriteria tuntas:** Menyatakan janji (rekap yang benar itu seperti apa) dengan contoh data; meniru kesalahan
  dan menyimpan keluarannya; memakai kontrol; baru mengubah satu hal. Varian: mengulang bukti dan kontrol yang
  sama, memeriksa kasus tetangga (misalnya minggu lain, mahasiswa tanpa hadir), lalu menulis batas buktinya,
  pemilik, dan cara mengetahui bila masalah muncul lagi.
- **Jawaban keliru yang lazim:** "Langsung ubah barisnya lalu lihat." "Minta dosen mencoba lagi."

## Hands-on
Membedakan alat uji yang salah dari temuan. Jalankan di folder proyek (`. $A/bantu.sh`).
- **Prediksi (pertanyaan ke mentee):** Anda memanggil alamat yang benar, lalu alamat dengan nomor port yang
  salah ketik. Apa beda keluaran keduanya, dan mana yang boleh disebut masalah layanan?
- **Perintah:**
  ```
  curl -s -m 2 -o /dev/null -w '%{http_code}\n' $G/api/katalog
  curl -s -m 2 localhost:58899; echo "exit=$?"
  ```
- **Hasil diharapkan:** `200`, lalu `exit=7` (tidak ada yang mendengarkan di port itu). Yang kedua kesalahan
  alat uji, bukan temuan. Karena itu kontrol dijalankan lebih dulu.
- **Gerbang 2:** Bila mentee menyebut yang kedua "layanan mati", tanyakan apakah request itu pernah sampai.
