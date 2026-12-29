# K2. Readiness: kapan aplikasi boleh menerima tamu [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Aplikasi sudah menyala, tetapi belum siap bekerja. Tamu yang datang terlalu cepat kecewa.
- **Inti:** *Readiness* menjawab "apakah instance ini sanggup melayani sekarang?". *Liveness* menjawab "apakah
  proses ini masih waras, atau harus dinyalakan ulang?".
- **Istilah:** *health endpoint* (alamat untuk menanyakan kondisi aplikasi), *Actuator* (bagian Spring yang
  menyediakannya), *warmup* (pekerjaan awal sebelum siap).
- **Analogi:** Warung yang lampunya sudah menyala (hidup) tetapi nasinya belum matang (belum siap). Analogi
  berhenti di sini: program harus menyatakan kesiapannya lewat alamat yang bisa ditanya mesin.
- **Mekanisme:**
  1. Proses menyala, lalu memuat konfigurasi dan membuka port.
  2. Pekerjaan awal (`ApplicationRunner`) masih berjalan: liveness `200`, readiness `503`.
  3. Sesudah selesai, readiness menjadi `200`.
  4. Skrip deploy menunggu readiness sebelum mengirim tamu ke instance itu.
  5. Nginx versi gratis tidak bertanya sendiri ke readiness; skripnya yang bertanya.
- **Salah kaprah umum:** "Port sudah terbuka berarti siap." "Cukup `sleep 10`."
- **Rangkuman:** hidup belum tentu siap; tunggu readiness; jangan menebak dengan jeda tetap.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Halaman berita memakai layanan "artikel terkait" yang opsional. Layanan itu mati. Seorang
  rekan memasukkan pemeriksaannya ke readiness semua instance. Apa yang terjadi pada situs, dan apa saran Anda?
- **Pertanyaan varian:** Readiness instance baru menjawab `200`, tetapi setiap pesanan ke instance itu gagal
  karena pengaturan alamat pembayaran salah. Mengapa readiness tidak mencegahnya, dan apa tambahannya?
- **Kriteria tuntas:** semua instance menjadi tidak siap sehingga seluruh situs tidak dilayani walau artikel masih
  bisa dibaca; dependency opsional tidak masuk readiness. Varian: readiness hanya melaporkan hal yang
  diperiksanya; tambahkan uji request nyata (uji asap) sesudah deploy sebelum melanjutkan.
- **Jawaban keliru yang lazim:** "Makin banyak yang diperiksa makin aman."

## Hands-on
- **Persiapan penjelasan:** `--app.pemanasan=15s` memperlama warmup agar terlihat.
- **Prediksi** (tanyakan): Selama warmup, apa yang dijawab liveness, readiness, dan halaman produk?
- **Perintah:**
  ```
  mati
  mulai 59020 rilis/toko-v1.jar --app.pemanasan=15s
  for i in $(seq 30); do
    L=$(kode localhost:59020/actuator/health/liveness); R=$(kode localhost:59020/actuator/health/readiness)
    echo "live=$L ready=$R produk=$(kode localhost:59020/api/produk/1)"
    [ $R = 200 ] && break; sleep 2
  done
  curl -s localhost:59020/actuator/health/readiness; echo
  hentikan 59020
  ```
- **Hasil diharapkan:** beberapa baris `000 000 000` (port belum terbuka), lalu `live=200 ready=503 produk=503`,
  lalu `live=200 ready=200 produk=200`, dan `{"status":"UP"}`. Jumlah baris bisa berbeda.
- **Gerbang 2:** Ada jeda ketika proses sudah hidup tetapi belum boleh diberi tamu.
