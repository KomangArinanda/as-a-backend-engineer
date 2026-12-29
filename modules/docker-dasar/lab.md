# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/docker-dasar/tugas`.

## Hasil akhir
Buku tamu digital yang berjalan dari image buatan Anda, lalu berjalan bersama database lewat Compose,
dan catatannya tetap ada sesudah container diganti.

## Persiapan
Ganti `<path-repo>` dengan path repo.
```
mkdir -p ~/labs/docker-dasar/tugas
cd ~/labs/docker-dasar/tugas
cp <path-repo>/modules/docker-dasar/aset/App.java .
cp <path-repo>/modules/docker-dasar/aset/Dockerfile.kerangka Dockerfile
cp <path-repo>/modules/docker-dasar/aset/compose.kerangka.yaml compose.yaml
```
`App.java` sudah lengkap; Anda tidak perlu mengubahnya. Yang perlu Anda tahu:

| Alamat | Fungsi |
|---|---|
| `GET /` | menyapa, memakai environment variable `NAMA_APP` |
| `POST /catat` | menyimpan satu catatan |
| `GET /catatan` | menampilkan semua catatan |

Ia mendengarkan di port 8080. Tanpa `REDIS_HOST`, catatan ditulis ke `/data/catatan.txt`; dengan
`REDIS_HOST`, catatan disimpan di Redis pada alamat itu.

## Bagian A: image dan container
1. Isi tiga bagian `____` di `Dockerfile`.
2. Bangun image bernama `buku-tamu:1`.
3. Jalankan container bernama `buku-tamu` di background, dengan batas memori 256 MB, port
   `127.0.0.1:8610` ke port aplikasi, dan `NAMA_APP` berisi nama Anda.
4. Panggil ketiga alamat di atas dengan `curl`. Contoh mengirim catatan:
   `curl -X POST -d "halo pertama" http://127.0.0.1:8610/catat`
5. Lihat keluaran aplikasi dengan `docker logs buku-tamu`.

## Bagian B: Compose dan database
1. Isi empat bagian `____` di `compose.yaml`: port aplikasi, alamat database, dan nama volume
   (dua tempat, harus sama).
2. Nyalakan dengan `docker compose up -d --build`, lalu kirim dua catatan ke port 8611.
3. Ganti kedua container dengan yang baru: `docker compose up -d --force-recreate`.
   Buktikan catatan masih ada.
4. Buat `catatan.md`: jelaskan apa yang tersimpan di image, apa yang diberikan saat run, dan di mana
   catatan disimpan.

## Petunjuk khusus modul
- Build gagal `"/____": not found`: "Berkas apa yang harus masuk ke image?"
- Container langsung berhenti: "Apa kata `docker logs buku-tamu`?"
- `port is already allocated`: "Siapa yang sedang memakai port itu? Lihat `docker ps`."
- `name "/buku-tamu" is already in use`: "Apa yang tampil di `docker ps -a`?"
- `curl` gagal tepat sesudah start: "Sudahkah baris `mendengarkan di` muncul di log?"

## Beres-beres (sesudah Debrief)
Hanya menghapus milik Anda dari modul ini.
```
docker rm -f buku-tamu
docker compose down
```
`docker compose down -v` juga menghapus volume beserta semua catatan.
TODO(verify): perintah penghapusan di bagian ini tidak dijalankan saat modul ditulis.
