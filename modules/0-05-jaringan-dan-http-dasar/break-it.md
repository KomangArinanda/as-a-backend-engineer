# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis.

**Sebelum tiap skenario:** hentikan semua server Anda dengan `Ctrl`+`C`.

## Skenario 1: "Server tidak mau menyala"
- **Prasyarat:** tugas mandiri selesai dan sudah di-review.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-05
  sh <path-repo>/modules/0-05-jaringan-dan-http-dasar/aset/rusak.sh 1
  cd tugas
  java ServerKampus
  ```
  Ceritakan: "Kemarin server ini jalan. Hari ini coba nyalakan."
- **Gejala:** `Exception in thread "main" java.net.BindException: Address already in use`, diikuti
  banyak baris `at ...`.
- **Petunjuk 1 (penuntun):** Baca baris pertama saja. "Address" mana yang sudah dipakai?
- **Petunjuk 2 (arah):** Panggil port itu dengan `curl`. Siapa yang menjawab? Lalu cari program yang
  mendengar: `ss -tlnp | grep 58105` (macOS: `lsof -nP -iTCP:58105 -sTCP:LISTEN`). Cari angka PID, lalu
  lihat programnya: `ps -p <PID> -o pid,user,args`.
- **Akar masalah:** server lain (masih hidup di latar belakang, tanpa jendela terminal) sudah mendengar
  di `127.0.0.1:58105`. Satu alamat dan port hanya untuk satu program.
- **Perbaikan benar:** pastikan program itu milik Anda dan memang server latihan lama, hentikan hanya PID
  itu, lalu nyalakan lagi:
  ```
  kill <PID>
  java ServerKampus
  ```
  `kill <PID>` meminta satu program bernomor itu untuk berhenti. Memakai port lain
  (`java ServerKampus 58106`) sah sebagai jalan sementara bila mentee menjelaskan bahwa client harus ikut
  memakai port baru. **Bukan perbaikan:** menyalakan ulang komputer, atau mematikan semua program Java.
- **Pemulihan lab:** hentikan server Anda dengan `Ctrl`+`C`, lalu:
  ```
  cd ~/labs/dasar/0-05
  sh <path-repo>/modules/0-05-jaringan-dan-http-dasar/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Bagaimana Anda tahu sebuah port kosong sebelum menyalakan server?"

## Skenario 2: "Di komputer saya jalan"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-05
  sh <path-repo>/modules/0-05-jaringan-dan-http-dasar/aset/rusak.sh 2
  curl http://127.0.0.1:58105/
  ```
  Cari IP address komputer di jaringan: Linux dan WSL2 `hostname -I` (ambil yang pertama); macOS
  `ipconfig getifaddr en0` (TODO(verify)). Lalu:
  ```
  curl http://<IP-komputer>:58105/
  ```
  Ceritakan: "Teman diberi alamat dengan IP itu, tetapi tidak bisa membukanya." Panggilan dari komputer
  sendiri ke IP itu menirukan teman, tanpa perlu komputer kedua.
- **Gejala:** `127.0.0.1` menjawab; lewat IP komputer muncul `curl: (7) Failed to connect`
  (dengan `-v`: `Connection refused`).
- **Petunjuk 1 (penuntun):** Server hidup atau tidak? Apa bedanya kedua perintah?
- **Petunjuk 2 (arah):** Lihat alamat yang didengarkan: `ss -tln | grep 58105` (macOS: `lsof` seperti
  di atas). Alamat apa yang tertulis?
- **Akar masalah:** server hanya mendengar di `127.0.0.1` (loopback), sehingga sambungan ke IP jaringan
  ditolak. Alamat yang dipakai saat menyalakan server menentukan dari mana ia bisa dihubungi.
- **Perbaikan benar:** jelaskan bahwa server harus diminta mendengar di alamat jaringan, dan putuskan
  apakah memang perlu. Untuk latihan, membiarkannya di `127.0.0.1` adalah keputusan yang benar.
  Membuka ke jaringan berarti siapa pun yang dapat menjangkau komputer itu dapat memanggilnya.
  Hanya di laptop pada jaringan rumah yang dipercaya, mentee **boleh** mencoba: pulihkan lab, lalu di
  folder `tugas` jalankan `java ServerKampus 58105 0.0.0.0` (`0.0.0.0` berarti semua alamat IPv4
  komputer ini), coba lagi, lalu segera `Ctrl`+`C`. **Jangan lakukan di VPS**, dan jangan mengubah
  firewall. TODO(verify): langkah `0.0.0.0` tidak dijalankan saat modul ditulis.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-05
  sh <path-repo>/modules/0-05-jaringan-dan-http-dasar/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Sebelum memberikan alamat kepada orang lain, apa yang Anda periksa?"

`pulih` hanya mematikan server latihan buatan skrip ini, lalu mengganti nama folder `breakit` menjadi
`breakit-selesai-<angka>`. Tidak ada yang dihapus.
