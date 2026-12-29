# K1. Load balancer L4 dan L7 [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Load balancer membagi traffic ke beberapa instance. L4 membagi koneksi TCP tanpa membaca isinya; L7 membaca HTTP dan membagi per request.
- **Mekanisme:** L4 memilih instance satu kali saat koneksi dibuka, lalu meneruskan byte dua arah. L7 mengakhiri koneksi klien, mem-parsing request, memilih instance untuk tiap request, lalu memakai koneksi lain ke instance. Karena itu L7 bisa mengarahkan per path, menambah header, dan mengulang request; L4 lebih murah dan bisa meneruskan protokol apa pun.
- **Analogi:** L4 seperti petugas yang mengarahkan mobil ke loket dan tidak peduli isinya. L7 seperti resepsionis yang membaca keperluan tiap orang.
- **Salah kaprah umum:** (1) "L4 membagi request secara merata." Ia membagi koneksi; satu koneksi keep-alive membawa banyak request ke satu instance. (2) "L7 selalu lebih baik." Ia memakai CPU lebih banyak dan harus membaca isi, termasuk mendekripsi TLS.
- **Pendalaman:** [S] PROXY protocol untuk meneruskan alamat klien lewat L4. [B] TLS passthrough dan SNI routing.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Klien Anda memakai connection pool berumur panjang ke load balancer L4 yang tidak boleh diganti. Apa yang dapat diubah supaya instance yang baru ditambahkan ikut mendapat traffic?
- **Pertanyaan varian:** Bagaimana bila solusinya adalah menutup koneksi sesudah setiap request?
- **Kriteria tuntas:** Membatasi umur atau jumlah request per koneksi di klien atau server, sehingga koneksi dibuka ulang dan L4 memilih lagi (ditambah sedikit acak agar tidak serentak). Varian: merata, tetapi setiap request membayar ulang handshake TCP dan TLS (modul 8-01).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Enam request lewat satu koneksi keep-alive: berapa instance yang menjawab pada port L7, dan berapa pada port L4?
- **Perintah:**
  ```
  cd ~/labs/track8/8-02
  cat nginx/nginx.conf nginx/conf.d/toko.conf nginx/stream.d/l4.conf
  cat > nginx/conf.d/upstream.conf <<'EOF'
  upstream aplikasi {
      server app1:8080;
      server app2:8080;
  }
  EOF
  muat
  x "$G/api/produk/[1-6]"
  x 'http://127.0.0.1:58824/api/produk/[1-6]'
  for i in 1 2 3 4 5 6; do x http://127.0.0.1:58824/api/produk/1; done | sort | uniq -c
  curl -s $G/api/info; echo
  curl -s http://127.0.0.1:58824/api/info; echo
  ```
- **Hasil diharapkan:** Port L7: `app1` dan `app2` bergantian. Port L4: enam kali instance yang sama. Enam koneksi terpisah ke L4: kurang lebih 3 dan 3. `/api/info` lewat L7 menampilkan `X-Request-Id` berisi nilai; lewat L4 `null`.
- **Gerbang 2:** Minta mentee menjelaskan mengapa jumlah koneksi dan jumlah request bisa terbagi berbeda.
