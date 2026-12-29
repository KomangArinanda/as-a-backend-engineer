# K1. DNS dan TCP [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Anda hanya tahu nama orang yang dituju. Anda bertanya ruangnya, berjalan ke sana,
  mengetuk, baru menyerahkan berkas. Tiap langkah bisa gagal sendiri-sendiri.
- **Inti:** Sebelum request dikirim, client mencari alamat dari sebuah nama, lalu membuat sambungan ke
  alamat itu.
- **Istilah baru:** bertahap. (a) client, server, request dan response; (b) IP address, port, DNS;
  (c) resolver, TTL; (d) paket, koneksi, RTT; (e) timeout.
- **Mekanisme:** (1) Client bertanya kepada resolver, karena jaringan mengantar ke nomor, bukan nama.
  (2) Resolver menjawab dari simpanannya selama TTL belum habis; bila habis ia bertanya ke server DNS
  pemegang catatan. (3) TCP membuka koneksi dengan tiga pesan (SYN, SYN-ACK, ACK), kira-kira satu RTT,
  lalu memberi nomor pada data dan mengirim ulang yang hilang.
- **Analogi:** IP seperti alamat gedung, port seperti nomor loket, DNS seperti bagian informasi.
  Batasnya: DNS bukan satu petugas, melainkan banyak komputer yang saling bertanya.
- **Salah kaprah umum:** (1) "Catatan DNS diubah, semua client langsung pindah." Salinan lama dipakai
  sampai TTL habis. (2) "Ditolak sama dengan timeout." Ditolak berarti ada balasan; timeout berarti sunyi.
- **Pendalaman:** [S] Catatan CNAME. [B] HTTP/3 memakai QUIC, bukan TCP.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pukul 10.00 Anda memindahkan server ke alamat baru dan mengganti catatan DNS; TTL-nya
  satu jam. Pukul 10.15 teman Anda masih tersambung ke alamat lama, sedangkan orang yang baru pertama
  kali membuka mendapat alamat baru. Mengapa berbeda, dan apa akibatnya bila server lama langsung dimatikan?
- **Pertanyaan varian:** Bila Anda tahu rencana pindah seminggu sebelumnya, apa yang bisa diatur lebih dulu?
- **Kriteria tuntas:** Menyebut resolver teman masih menyimpan jawaban lama sampai TTL habis, sedangkan
  yang belum menyimpan bertanya lagi; mematikan server lama membuat pemegang salinan lama gagal. Varian:
  memperkecil TTL jauh hari, paling tidak selama TTL lama sebelum pindah.

## Hands-on
- **Arti perintah:** `klien` menjalankan perintah di container latihan. `cat` menampilkan isi berkas
  (di sini: pengaturan resolver). `dig` bertanya ke DNS. `curl` mengirim request; `-sS` menyembunyikan
  hiasan tetapi tetap menampilkan error; `--connect-timeout 2` menunggu sambungan paling lama 2 detik.
  `echo "exit $?"` mencetak nomor hasil perintah sebelumnya. `--resolve nama:port:IP` memaksa `curl`
  memakai IP tertentu untuk nama itu tanpa bertanya ke DNS.
- **Prediksi (pertanyaan ke mentee):** Bila `curl` dipaksa memakai alamat yang tidak pernah membalas
  (`10.255.255.1`) untuk nama `toko.lab`, apa yang akan terjadi dan di tahap mana?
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
- **Hasil diharapkan:** `nameserver 127.0.0.11`; satu catatan `A` dengan angka TTL; `exit 7` segera
  (ditolak); `exit 28` sesudah kurang lebih 2 detik; `exit 6` (nama tidak ditemukan). `10.255.255.1`
  biasanya tidak membalas; di jaringan tertentu hasilnya bisa `7`. Perintah terakhir: `exit 28`, gagal
  saat menyambung walaupun namanya benar.
- **Gerbang 2:** Minta mentee menghubungkan tiap nomor hasil dengan tahap yang gagal.
