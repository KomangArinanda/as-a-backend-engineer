# Break-it

Hanya pada container buatan latihan ini. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan
tugas mandiri sudah lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` atau
`aset/latihan-*.dat` sebelum ia mendiagnosis.

## Skenario 1: "Daftar tamunya kosong lagi"
- **Prasyarat:** tugas mandiri selesai; port 8612 kosong.
- **Sabotase (perintah):**
  ```
  sh <path-repo>/modules/docker-dasar/aset/rusak.sh 1
  cd ~/labs/docker-dasar/breakit/1
  docker compose up -d --build
  sleep 5
  curl -X POST -d "tamu satu" http://127.0.0.1:8612/catat
  curl http://127.0.0.1:8612/catatan
  docker compose up -d --force-recreate
  sleep 5
  curl http://127.0.0.1:8612/catatan
  ```
  Ceritakan: "Semalam panitia memasang ulang aplikasinya. Pagi ini daftar tamunya kosong."
- **Gejala:** sebelum dipasang ulang tampil `tamu satu`, sesudahnya `(belum ada catatan)`.
- **Petunjuk 1 (penuntun):** Di mana aplikasi menulis catatan, dan apa yang terjadi pada tempat itu ketika container diganti?
- **Petunjuk 2 (arah):** Bandingkan `compose.yaml` ini dengan punya Anda, dan lihat `docker inspect <nama-container> --format '{{json .Mounts}}'`.
- **Akar masalah:** `/data` tidak dipasangi volume, sehingga catatan ada di lapisan container yang dibuang saat container diganti (`Mounts` berisi `[]`).
- **Perbaikan benar:** tambahkan pada `compose.yaml`:
  ```
      volumes:
        - catatan:/data
  volumes:
    catatan:
  ```
  (`volumes:` pertama menjorok di bawah service `app`, yang kedua di tepi kiri), lalu `up -d`,
  kirim catatan baru, `up -d --force-recreate`, dan catatan tetap ada. Catatan yang sudah hilang tidak
  kembali. **Bukan perbaikan:** melarang panitia memasang ulang.
- **Pemulihan lab:**
  ```
  docker compose down -v
  sh <path-repo>/modules/docker-dasar/aset/rusak.sh pulih
  ```
  Jalankan `down` dari folder skenario, sebelum `pulih`. TODO(verify): `down` tidak dijalankan.
- **Pertanyaan pencegahan:** "Sebelum memasang ulang, bagaimana Anda memastikan data akan selamat?"

## Skenario 2: "Katanya jalan, tetapi tidak bisa dibuka"
- **Prasyarat:** skenario 1 sudah dipulihkan; port 8613 kosong.
- **Sabotase (perintah):**
  ```
  sh <path-repo>/modules/docker-dasar/aset/rusak.sh 2
  cd ~/labs/docker-dasar/breakit/2
  docker compose up -d --build
  sleep 5
  docker compose ps
  curl http://127.0.0.1:8613/
  ```
  Ceritakan: "Statusnya `Up`, port-nya terpasang, tetapi panitia tidak bisa membukanya."
- **Gejala:** `curl: (56) Recv failure: Connection reset by peer` (bisa juga `Empty reply from server`), padahal status `Up`.
- **Petunjuk 1 (penuntun):** Apakah aplikasinya hidup? Coba bertanya dari dalam: `docker compose exec app curl http://localhost:8080/`.
- **Petunjuk 2 (arah):** Baca baris pertama `docker compose logs app` dan bandingkan dengan log container tugas Anda, kata demi kata.
- **Akar masalah:** `Dockerfile` memberi `ALAMAT=localhost`, sehingga aplikasi hanya menerima sambungan dari dalam container itu sendiri. Sambungan yang diteruskan Docker datang dari luar, lewat jaringan container.
- **Perbaikan benar:** hapus baris `ENV ALAMAT=localhost` (atau isi `0.0.0.0`), lalu `docker compose up -d --build`; `curl` menjawab `Halo dari Buku Tamu`. **Bukan perbaikan:** mengganti nomor port.
- **Pemulihan lab:**
  ```
  docker compose down
  sh <path-repo>/modules/docker-dasar/aset/rusak.sh pulih
  ```
  TODO(verify): `down` tidak dijalankan.
- **Pertanyaan pencegahan:** "Status `Up` membuktikan apa, dan apa yang tidak dibuktikannya?"

`pulih` hanya mengganti nama folder `breakit` menjadi `breakit-selesai-<angka>`. Container dan volume
skenario dihapus oleh `docker compose down` di atas.
