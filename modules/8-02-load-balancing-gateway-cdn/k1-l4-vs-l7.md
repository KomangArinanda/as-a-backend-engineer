# K1. Load balancer L4 dan L7 [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Kantin punya dua loket, tetapi semua orang masuk lewat satu pintu. Harus ada yang mengarahkan tiap orang ke loket.
- **Inti:** Pengarah itu disebut load balancer. L4 memilih loket sekali untuk setiap sambungan. L7 membaca tiap pesanan dan memilih lagi untuk setiap pesanan.
- **Istilah baru** (ajarkan bertahap, paling banyak tiga per pesan): server, request, response; instance, port, load balancer; koneksi, L4, L7.
- **Mekanisme:** (1) Klien membuka koneksi ke load balancer. (2) L4 langsung memilih instance, lalu meneruskan data apa adanya, karena ia tidak membaca isinya. (3) L7 membaca request dahulu, karena itu ia bisa memilih menurut isi dan memilih ulang untuk request berikutnya.
- **Analogi:** L4 seperti petugas yang menunjuk loket saat Anda masuk, lalu Anda tetap di sana. L7 seperti petugas yang membaca setiap kertas pesanan Anda. Analogi berhenti di sini: komputer mengirim ribuan "pesanan" per detik.
- **Salah kaprah umum:** (1) "L4 membagi request secara merata." Ia membagi koneksi. (2) "L7 selalu lebih baik." Ia bekerja lebih berat karena harus membaca isi.
- **Pendalaman:** [S] PROXY protocol. [B] TLS passthrough.

## Cek pemahaman (gerbang 1)
Ajukan sesudah penjelasan. Jangan bacakan kriteria tuntas.
- **Pertanyaan:** Lewat load balancer L4 dengan dua instance, klien A memakai 1 koneksi untuk 100 request. Sepuluh klien lain masing-masing membuka 1 koneksi untuk 1 request. Koneksi dibagi bergiliran. Mungkinkah satu instance menerima jauh lebih banyak request, padahal jumlah koneksinya hampir sama? Tunjukkan hitungannya.
- **Pertanyaan varian:** Bagaimana hasilnya bila load balancer diganti L7?
- **Kriteria tuntas:** Koneksi terbagi 6 dan 5. Instance yang mendapat koneksi A menerima sekitar 105 request, yang lain 5 (tergantung urutan datang). Alasan: L4 memilih per koneksi. Varian: tiap request dipilih sendiri, sehingga sekitar 55 dan 55.

## Hands-on
- **Sebelum mulai:** `curl` mengirim request dari terminal. `x` (fungsi bantu di `index.md`) menampilkan hanya nama instance yang menjawab. Terminal dan fungsi bantu harus sudah disiapkan.
- **Prediksi (pertanyaan ke mentee):** Enam request dikirim lewat satu koneksi. Berapa instance yang menjawab lewat port `58823` (L7), dan berapa lewat `58824` (L4)?
- **Perintah 1, lihat konfigurasi.** `cat` menampilkan isi berkas. Tunjukkan blok `http` (L7) dan `stream` (L4).
  ```
  cd ~/labs/track8/8-02
  cat nginx/nginx.conf nginx/conf.d/toko.conf nginx/stream.d/l4.conf
  ```
- **Perintah 2, daftarkan dua instance.** `cat > berkas <<'EOF'` menulis semua baris sampai `EOF` ke berkas. `muat` menyuruh Nginx membaca ulang.
  ```
  cat > nginx/conf.d/upstream.conf <<'EOF'
  upstream aplikasi {
      server app1:8080;
      server app2:8080;
  }
  EOF
  muat
  ```
- **Perintah 3, enam request lewat satu koneksi.** `[1-6]` membuat `curl` mengirim enam request berturut-turut pada koneksi yang sama.
  ```
  x "$G/api/produk/[1-6]"
  x 'http://127.0.0.1:58824/api/produk/[1-6]'
  ```
- **Perintah 4, enam koneksi terpisah ke L4.** Setiap `curl` baru membuka koneksi baru.
  ```
  for i in 1 2 3 4 5 6; do x http://127.0.0.1:58824/api/produk/1; done | sort | uniq -c
  ```
- **Perintah 5, lihat catatan tambahan pada request.** `/api/info` membalas header yang diterima aplikasi.
  ```
  curl -s $G/api/info; echo
  curl -s http://127.0.0.1:58824/api/info; echo
  ```
- **Hasil diharapkan:** L7: `app1` dan `app2` bergantian. L4: enam kali instance yang sama. Enam koneksi terpisah: kurang lebih 3 dan 3. `X-Request-Id` berisi nilai lewat L7 dan `null` (kosong) lewat L4.
- **Gerbang 2:** Minta mentee menjelaskan mengapa jumlah koneksi dan jumlah request bisa terbagi berbeda.
