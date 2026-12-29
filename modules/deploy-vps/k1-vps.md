# K1. Apa itu VPS [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** VPS (Virtual Private Server) adalah komputer virtual sewaan yang menyala terus di pusat data, punya alamat IP publik, dan Anda kendalikan sepenuhnya lewat jaringan.
- **Mekanisme:** satu mesin fisik dibagi oleh software virtualisasi menjadi beberapa mesin virtual, masing-masing mendapat jatah CPU, memori, disk, dan sistem operasi sendiri.
- **Analogi:** menyewa kamar kos. Gedungnya milik orang lain dan dibagi, kamarnya Anda atur sendiri. Analogi berhenti berlaku pada privasi: pemilik mesin fisik tetap menguasai perangkatnya.
- **Contoh konkret:** server sewaan dengan 1 vCPU, 1 GB memori, sistem Linux, satu IP publik.
- **Salah kaprah umum:** "VPS sama dengan hosting biasa"; "kalau laptop dimatikan, VPS ikut mati"; "penyedia yang mengamankan isinya".
- **Pendalaman:** [S] memori habis membuat proses dihentikan paksa. [B] snapshot dan backup.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** VPS Anda punya memori 1 GB. Aplikasi biasanya memakai 600 MB dan database 500 MB. Apa yang Anda perkirakan terjadi, dan pilihan apa yang Anda punya?
- **Pertanyaan varian:** disk VPS terisi penuh. Bagian mana dari aplikasi yang ikut bermasalah, dan apa yang Anda periksa lebih dulu?
- **Kriteria tuntas:** menyebut kebutuhan melebihi jatah sehingga proses bisa dihentikan atau mesin sangat lambat, dan minimal dua pilihan (mengecilkan batas/pemakaian, menaikkan paket, memisahkan database) beserta cara memeriksa (`free -m`, `df -h`).
- **Jawaban keliru yang lazim:** "cloud menambah memori sendiri".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** container `vps` dibatasi 0,25 CPU di `compose.yaml`. Berapa angka yang akan dilaporkan `nproc` di dalamnya?
- **Perintah:**
  ```
  cd ~/labs/deploy-vps/vps
  docker compose exec vps sh -c 'hostname; whoami; head -n 2 /etc/os-release; nproc; df -h /; ip -br addr'
  ```
- **Hasil diharapkan:** hostname `vps`, user `root`, sistem Ubuntu, `nproc` menampilkan jumlah CPU mesin Anda (bukan 0,25), disk, dan alamat privat di `eth0`. Angka berbeda tiap komputer.
- **Gerbang 2:** batas CPU membatasi waktu pakai, bukan menyembunyikan core. VPS tiruan ini container, bukan mesin virtual sungguhan: cukup untuk melatih perintah, tidak untuk boot dan systemd.
