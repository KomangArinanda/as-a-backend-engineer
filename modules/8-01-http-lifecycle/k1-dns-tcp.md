# K1. DNS dan TCP [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Sebelum mengirim apa pun, klien mengubah nama menjadi IP (DNS), lalu membuka koneksi ke IP dan port itu (TCP).
- **Mekanisme:** Resolver menjawab dari cache selama TTL belum habis; jika habis, ia bertanya ke server DNS yang berwenang. TCP membuka koneksi dengan tiga paket (SYN, SYN-ACK, ACK), memakan satu round trip (RTT), lalu menjamin byte tiba utuh dan berurutan dengan mengirim ulang paket yang hilang.
- **Analogi:** DNS seperti buku telepon yang Anda salin ke catatan sendiri sampai tanggal tertentu. TCP seperti memastikan lawan bicara sudah mengangkat telepon sebelum berbicara.
- **Salah kaprah umum:** (1) "Kalau DNS diubah, semua klien langsung pindah." Jawaban lama bertahan sampai TTL habis. (2) "Connection refused sama dengan timeout." Yang pertama berarti ada balasan penolakan; yang kedua tidak ada balasan.
- **Pendalaman:** [S] Resolusi rekursif dan record CNAME. [B] HTTP/3 memakai QUIC di atas UDP, bukan TCP.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah layanan memanggil nama yang mempunyai tiga record A. Sebagian panggilan sukses, sebagian `Connection refused`. Apa dugaan Anda, dan bagaimana membuktikannya?
- **Pertanyaan varian:** Bagaimana bila yang muncul campuran sukses dan timeout?
- **Kriteria tuntas:** Menduga satu alamat tidak mempunyai pendengar di port itu, lalu menguji tiap alamat satu per satu (misalnya `curl --resolve`) dengan nama tetap sama; perbaikan di aplikasi itu atau di record DNS (ingat TTL). Varian: satu alamat tidak membalas sama sekali (mesin mati, firewall), bukan sekadar port tertutup.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila `curl` dipaksa memakai alamat `10.255.255.1` untuk `toko.lab` lewat `--resolve`, di lapisan mana ia gagal?
- **Perintah:**
  ```
  cd ~/labs/track8/8-01
  klien cat /etc/resolv.conf
  klien dig +noall +answer toko.lab
  klien curl -sS --connect-timeout 2 https://toko.lab:8443/api/produk/1; echo "exit $?"
  klien curl -sS --connect-timeout 2 http://10.255.255.1/; echo "exit $?"
  klien curl -sS https://tidak-ada.lab; echo "exit $?"
  klien curl -sS --connect-timeout 2 --resolve toko.lab:443:10.255.255.1 https://toko.lab/api/produk/1; echo "exit $?"
  ```
- **Hasil diharapkan:** `nameserver 127.0.0.11`; satu record `A` dengan angka TTL; `exit 7` segera (refused); `exit 28` sesudah kurang lebih 2 detik; `exit 6` (nama tidak ditemukan). `10.255.255.1` dipilih karena biasanya tidak membalas; di jaringan tertentu hasilnya bisa `7`. Perintah terakhir: `exit 28`, gagal di TCP walaupun namanya benar.
- **Gerbang 2:** Minta mentee menjelaskan tiga kode keluar itu sebagai tiga lapisan yang berbeda.
