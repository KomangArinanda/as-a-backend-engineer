# K2. TLS [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Surat berisi PIN dititipkan dari tangan ke tangan. Siapa pun bisa membacanya, atau
  berpura-pura menjadi penerimanya.
- **Inti:** TLS mengacak (enkripsi) pesan di perjalanan dan memastikan server memegang nama yang dituju.
- **Istilah baru:** bertahap. (a) TLS, enkripsi; (b) sertifikat, CA, SAN; (c) handshake; (d) reverse proxy.
- **Mekanisme:** Sesudah koneksi TCP, handshake: client menyebut nama tujuan, server mengirim sertifikat
  dan bukti memegang kunci pasangannya, client memeriksa penerbit, masa berlaku (menurut jamnya), dan
  nama (SAN), lalu keduanya membentuk kunci untuk koneksi itu. TLS 1.3 menambah satu RTT, TLS 1.2
  umumnya dua.
- **Analogi:** Memeriksa kartu mahasiswa (penerbit, masa berlaku, nama). Batasnya: server juga harus
  membuktikan memegang kunci, bukan sekadar menunjukkan kartu.
- **Salah kaprah umum:** (1) "`curl -k` hanya mematikan peringatan." Ia mematikan pemeriksaan identitas.
  (2) "Ada gembok berarti situs pasti aman." Hanya jalur dan nama yang dijamin.
- **Pendalaman:** [S] CA perantara dan SNI. [B] mTLS.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Senin pagi semua pengguna mendapat error sertifikat saat membuka sebuah situs. Tidak ada
  yang mengubah apa pun sejak Jumat. Apa dugaan Anda, dan bagaimana memeriksanya?
- **Pertanyaan varian:** Hanya satu laptop yang mendapat error, sedangkan perangkat lain normal. Apa yang
  Anda periksa di laptop itu?
- **Kriteria tuntas:** Menduga masa berlaku habis selama akhir pekan dan membaca tanggalnya (misalnya
  `openssl x509 -noout -enddate`, atau rincian sertifikat di browser). Varian: jam dan tanggal laptop, atau
  daftar CA yang dipercayai laptop itu.

## Hands-on
- **Arti perintah:** `openssl x509 -in ... -noout ...` membaca isi sertifikat. `--cacert` (sudah ada di
  fungsi `k`) memberi tahu `curl` sertifikat mana yang dipercaya. `--connect-to` menyambung ke server lain
  tanpa mengubah nama yang diperiksa. `grep -E` menyaring baris yang mengandung salah satu kata.
  `fase` mencetak lama tiap tahap. `--tls-max 1.2` memaksa versi lama. `IP=$(...)` menyimpan hasil perintah.
- **Prediksi (pertanyaan ke mentee):** Apa yang terjadi bila server dipanggil dengan alamat IP, bukan
  namanya, padahal `--cacert` diberikan?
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
- **Hasil diharapkan:** sertifikat `CN=toko.lab` dengan SAN `DNS:toko.lab`; dua kali `exit 60` (penerbit
  tidak dikenal, lalu nama tidak cocok); `ALPN: server accepted h2` dan `TLSv1.3`. Dengan jarak 50ms, baris
  `tls` kurang lebih 0.10 (TLS 1.3) dan 0.15 (TLS 1.2), sedangkan `tcp` tetap kurang lebih 0.05. Perintah
  terakhir: `exit 60`, karena alamat IP tidak ada di SAN.
- **Gerbang 2:** Minta mentee menghitung berapa RTT yang dipakai sebelum request terkirim.
