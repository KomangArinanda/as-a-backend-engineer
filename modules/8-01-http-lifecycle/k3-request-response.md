# K3. Anatomi request dan response [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Di warung, jawaban singkat pelayan ("siap", "tidak ada", "dapur bermasalah") dipakai
  orang lain untuk bertindak. Jawaban singkat yang salah membuat tindakan salah.
- **Inti:** HTTP menyusun pesan dengan bentuk baku; response diawali status code yang juga dibaca program lain.
- **Istilah baru:** bertahap. (a) method, header, body; (b) status code, path, API; (c) idempotent;
  (d) upstream, log.
- **Mekanisme:** Request: method, path, header, body. Response: status code, header, body. Kode 2xx
  berhasil, 3xx perlu langkah lain, 4xx masalah pada request, 5xx pada server atau perantara. GET, PUT,
  DELETE idempotent; POST tidak dijamin. `502`: perantara tidak mendapat jawaban sah; `504`: terlalu lama.
- **Analogi:** Surat permohonan dan balasan berstempel. Batasnya: stempel HTTP dibaca mesin yang bertindak
  otomatis.
- **Salah kaprah umum:** (1) "Tulisan error di body sudah cukup." Program membaca angkanya. (2) "`504`
  berarti tindakan batal." Perantara hanya berhenti menunggu.
- **Pendalaman:** [S] Header `Accept` dan kode `415`. [B] Problem Details (RFC 9457).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi pesan makanan otomatis mengirim ulang pesanan bila tidak ada jawaban. Saat
  sinyal buruk, sebagian orang mendapat dua pesanan, padahal server tidak mencatat error. Mengapa bisa
  terjadi, dan apa usul Anda?
- **Pertanyaan varian:** Aplikasi yang sama juga mengulang "ganti alamat antar menjadi X" (`PUT`). Apakah
  akibatnya sama? Mengapa?
- **Kriteria tuntas:** Request sampai dan diproses, tetapi jawabannya tidak sampai, lalu `POST` diulang;
  `POST` tidak idempotent. Usul yang masuk akal: periksa dulu apakah pesanan sudah ada, atau beri tiap
  pesanan nomor unik yang dikenali server, atau minta pengguna memastikan. Varian: tidak sama; menetapkan
  nilai yang sama dua kali tidak mengubah keadaan akhir.

## Hands-on
- **Arti perintah:** `curl -i` menampilkan status, header, body; `-I` meminta header saja. `-o /dev/null`
  membuang body; `-w '%{http_code}'` mencetak status; `-X` memilih method. `sleep 2` menunggu 2 detik.
  `docker compose logs app --tail 1` menampilkan baris terakhir catatan aplikasi. `/salah-alamat` adalah
  alamat latihan yang sengaja diteruskan ke tujuan kosong. `/api/lambat?ms=3000` bekerja 3 detik.
- **Prediksi (pertanyaan ke mentee):** Dengan tabel kode yang baru dibaca, status apa untuk produk nomor
  99, method `DELETE` pada produk, dan harga berisi `abc`?
- **Perintah:**
  ```
  cd ~/labs/track8/8-01
  k -i https://toko.lab/api/produk/1; echo
  klien curl -sI http://toko.lab/api/produk/1
  k -o /dev/null -w '%{http_code}\n' https://toko.lab/api/produk/99
  k -i -X DELETE https://toko.lab/api/produk/1; echo
  k -o /dev/null -w '%{http_code}\n' -X PUT 'https://toko.lab/api/produk/1/harga?nilai=abc'
  k -o /dev/null -w '%{http_code}\n' https://toko.lab/salah-alamat
  k -o /dev/null -w '%{http_code} %{time_total}\n' 'https://toko.lab/api/lambat?ms=3000'
  sleep 2; docker compose logs app --no-log-prefix --tail 1
  ```
- **Hasil diharapkan:** `200` dengan `content-type: application/json`; `301` dengan `Location: https://...`;
  `404`; `405` dengan `allow: GET`; `400`; `502`; `504` kurang lebih 2 detik; catatan aplikasi untuk
  request terakhir menulis `status=200` sekitar 3000 ms.
- **Gerbang 2:** Minta mentee menjelaskan mengapa client melihat `504` padahal catatan aplikasi `200`.
