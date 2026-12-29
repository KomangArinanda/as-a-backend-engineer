# K3. Port dan Environment [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Container punya jaringan sendiri, sehingga port di dalamnya tidak otomatis terbuka di komputer Anda. `-p alamat:port_komputer:port_container` menghubungkan keduanya. `-e NAMA=nilai` memberi environment variable kepada process di container.
- **Mekanisme:** Docker meneruskan sambungan yang tiba di port komputer ke port container. `EXPOSE` di Dockerfile hanya keterangan, tidak membuka apa pun. Environment variable shell Anda tidak ikut masuk ke container kecuali disebut lewat `-e`. Nilai dibaca saat container dibuat.
- **Analogi:** Nomor kamar di dalam gedung kos dan nomor loket di gerbang depan yang meneruskan tamu. Analogi berhenti di sini: loket ini hanya dibuat saat container dibuat.
- **Contoh konkret:** `-p 127.0.0.1:8619:80` berarti port 8619 komputer diteruskan ke port 80 container.
- **Salah kaprah umum:** (1) "`EXPOSE` sudah cukup." (2) "`export` di terminal otomatis terbaca di container."
- **Pendalaman:** [S] Image yang sama dipakai di banyak tempat dengan pengaturan berbeda lewat environment variable.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda ingin dua container dari image yang sama jalan bersamaan. Rekan menulis `-p 127.0.0.1:8610:8080` untuk keduanya. Apa yang terjadi, dan bagaimana memperbaikinya tanpa mengubah aplikasi?
- **Pertanyaan varian:** Sebuah container dijalankan dengan `-e PORT=9000` pada aplikasi yang membaca `PORT`, tetapi `-p`-nya tetap `...:8080`. Apa gejalanya dan mengapa?
- **Kriteria tuntas:** Container kedua gagal dinyalakan karena port komputer sudah dipakai; ganti angka sisi komputer (mis. `8614:8080`), sisi container tetap. Varian: aplikasi mendengarkan di 9000, sedangkan Docker meneruskan ke 8080 yang kosong, sehingga request gagal; samakan sisi container menjadi 9000.
- **Jawaban keliru yang lazim:** "Ganti angka sisi container."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `docker run --rm nginx:alpine printenv NAMA` tanpa `-e` mencetak apa?
- **Perintah:**
  ```
  docker run --rm nginx:alpine printenv NAMA
  docker run --rm -e NAMA=Rina nginx:alpine printenv NAMA
  docker run -d --rm --name coba-web -p 127.0.0.1:8619:80 nginx:alpine timeout 40 nginx -g 'daemon off;'
  sleep 3
  curl http://127.0.0.1:8619/
  docker port coba-web
  ```
- **Hasil diharapkan:** baris pertama tidak mencetak apa pun; baris kedua `Rina`; `curl` menampilkan HTML berjudul `Welcome to nginx!`; `docker port` mencetak `80/tcp -> 127.0.0.1:8619`. Container berhenti dan terhapus sendiri sesudah sekitar 40 detik (`timeout 40` dan `--rm`).
- **Gerbang 2:** Mentee menunjuk angka mana yang milik komputer dan mana milik container.
