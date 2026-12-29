# K2. TLS [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** TLS mengenkripsi koneksi dan memastikan server adalah pemilik nama yang Anda tuju.
- **Mekanisme:** Sesudah TCP, klien dan server melakukan handshake: menyepakati versi dan cipher, server mengirim sertifikat, klien memeriksa penanda tangan yang dipercaya, masa berlaku, dan nama (SAN), lalu keduanya membentuk kunci sesi. TLS 1.3 memerlukan satu RTT, TLS 1.2 umumnya dua. ALPN dalam handshake yang sama memilih HTTP/2 atau HTTP/1.1.
- **Analogi:** Seperti memeriksa kartu identitas (ditandatangani instansi yang Anda percaya, atas nama yang benar, belum kedaluwarsa) sebelum menyerahkan berkas dalam amplop tersegel.
- **Salah kaprah umum:** (1) "HTTPS berarti servernya tepercaya atau aman." TLS hanya melindungi jalur dan identitas nama. (2) "`curl -k` hanya mematikan peringatan." Ia mematikan pemeriksaan identitas.
- **Pendalaman:** [S] Chain dengan intermediate CA dan SNI. [B] mTLS dan 0-RTT.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi di belakang Nginx yang melakukan TLS termination membuat link absolut yang diawali `http://`. Mengapa, dan bagaimana memperbaikinya dengan aman?
- **Pertanyaan varian:** Aplikasi yang sama mencatat IP semua pengguna sebagai satu alamat yang sama. Mengapa?
- **Kriteria tuntas:** Aplikasi hanya melihat koneksi HTTP dari proxy; proxy harus meneruskan informasi asli (misalnya `X-Forwarded-Proto`) dan aplikasi hanya mempercayainya dari proxy tersebut. Varian: IP koneksi adalah IP proxy; teruskan `X-Forwarded-For` dengan syarat kepercayaan yang sama.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa yang terjadi bila server dipanggil dengan alamat IP, bukan namanya, padahal `--cacert` diberikan?
- **Perintah:**
  ```
  cd ~/labs/track8/8-01
  openssl x509 -in certs/toko.crt -noout -subject -enddate -ext subjectAltName
  klien curl -sS https://toko.lab/api/produk/1; echo "exit $?"
  k -sS --connect-to lain.lab:443:toko.lab:443 https://lain.lab/api/produk/1; echo "exit $?"
  k -v -o /dev/null https://toko.lab/api/produk/1 2>&1 | grep -E 'TLSv|ALPN|subjectAltName|verify'
  jarak 50ms; fase https://toko.lab/api/produk/1; fase --tls-max 1.2 https://toko.lab/api/produk/1; dekat
  IP=$(klien dig +short toko.lab); k -sS "https://$IP/api/produk/1"; echo "exit $?"
  ```
- **Hasil diharapkan:** sertifikat `CN=toko.lab` dengan SAN `DNS:toko.lab`; dua kali `exit 60` (penanda tangan tidak dikenal, lalu nama tidak cocok); `ALPN: server accepted h2` dan `TLSv1.3`. Dengan jarak 50ms, baris `tls` kurang lebih 0.10 (TLS 1.3) dan 0.15 (TLS 1.2), sedangkan `tcp` tetap kurang lebih 0.05. Perintah terakhir: `exit 60`, karena alamat IP tidak ada di SAN.
- **Gerbang 2:** Minta mentee menghitung berapa RTT yang dipakai sebelum request terkirim.
