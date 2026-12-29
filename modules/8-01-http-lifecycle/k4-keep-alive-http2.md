# K4. Keep-alive dan HTTP/2 [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Sepuluh pertanyaan lewat sepuluh kali menelepon membayar basa-basi pembuka sepuluh kali.
- **Inti:** Koneksi dipakai ulang (keep-alive), dan HTTP/2 menjalankan banyak request sekaligus di satu koneksi.
- **Istilah baru:** bertahap. (a) keep-alive, RTT (ulang); (b) HTTP/1.1, paralel; (c) HTTP/2, stream;
  (d) idle timeout.
- **Mekanisme:** Request pertama membayar pencarian alamat, TCP, dan TLS; request berikutnya langsung
  dikirim. HTTP/1.1 mengerjakan satu request per koneksi pada satu waktu. HTTP/2 memberi nomor stream,
  memotong pesan, dan menyelipkannya bergantian. Server menutup koneksi yang terlalu lama diam.
- **Analogi:** Tidak menutup telepon di antara pertanyaan; HTTP/2 seperti pertanyaan bernomor tanpa
  menunggu. Batasnya: komputer mudah memilah jawaban berselang-seling, manusia tidak.
- **Salah kaprah umum:** (1) "HTTP/2 membuat server lebih cepat bekerja." Waktu kerja tetap.
  (2) "Koneksi yang dipakai ulang tidak pernah ditutup." Server menutup yang terlalu lama diam.
- **Pendalaman:** [S] Antrean di tingkat TCP. [B] HTTP/3.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah program chat membuka satu koneksi, lalu diam 10 menit. Server menutup koneksi yang
  diam lebih dari 1 menit. Apa yang bisa dialami pada pesan berikutnya, dan apa yang sebaiknya dilakukan
  program?
- **Pertanyaan varian:** Pesan berikutnya adalah "transfer uang", dan koneksi putus tepat saat dikirim.
  Bolehkah program langsung mengirim ulang?
- **Kriteria tuntas:** Koneksi sudah ditutup sehingga pengiriman bisa gagal; program membuka koneksi baru
  (membayar pembukaan lagi), atau menutup sendiri sebelum batas server. Varian: tidak otomatis; bila tidak
  tahu apakah sudah diproses, periksa dulu (K3, `POST` tidak idempotent).

## Hands-on
- **Arti perintah:** `beban` mengirim 10 request dan menghitung koneksi baru. `for ... do ... done`
  mengulang blok untuk dua versi HTTP. `-Z` mengirim sekaligus. `[1-6]` membuat enam request.
  `%{num_connects}` koneksi baru, `%{time_total}` lama request. `conn=` nomor koneksi di catatan Nginx,
  `ke=` urutan request di koneksi itu.
- **Prediksi (pertanyaan ke mentee):** Untuk enam request 300 ms yang dikirim sekaligus, seberapa jauh
  selisih waktu HTTP/1.1 dan HTTP/2? Mengapa?
- **Perintah:**
  ```
  cd ~/labs/track8/8-01
  jarak 50ms; beban; dekat
  for v in --http1.1 --http2; do
    echo "== $v"
    k $v -Z -o /dev/null -w '%{num_connects} %{time_total}\n' 'https://toko.lab/api/lambat?ms=300&n=[1-6]'
    docker compose logs web --no-log-prefix --tail 6
  done
  ```
- **Hasil diharapkan:** `koneksi-baru=1` untuk 10 request; dengan `--http1.1` kolom `conn=` berisi enam
  nomor berbeda, dengan `--http2` satu nomor yang sama dengan `ke=1` sampai `ke=6` (urutan baris bisa
  acak). Selisih waktunya kecil (masing-masing kurang lebih 0.3 sampai 0.4 detik): HTTP/1.1 juga sekaligus,
  tetapi dengan enam koneksi.
- **Gerbang 2:** Minta mentee membaca `conn=` dan `ke=` dan menyimpulkan mana yang dipakai ulang.
