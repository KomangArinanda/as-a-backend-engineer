# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/0-05/tugas`.

## Hasil akhir
Server Anda sendiri yang mempunyai halaman `/jadwal`, menyala di port `58105`, terpanggil lewat `curl`
dan browser.

## Persiapan
Matikan server yang masih hidup dari latihan konsep (`Ctrl`+`C`). Ganti `<path-repo>` dengan path repo.
```
mkdir -p ~/labs/dasar/0-05/tugas
cd ~/labs/dasar/0-05/tugas
cp <path-repo>/modules/0-05-jaringan-dan-http-dasar/aset/ServerKampus.java .
```

## Bagian A: jalankan dan panggil
1. Compile dengan `javac ServerKampus.java`, lalu di Terminal A jalankan `java ServerKampus`.
2. Di Terminal B: `curl -i http://127.0.0.1:58105/`. Tunjuk status code, `Content-Type`, dan isinya.
3. Buka `http://localhost:58105/info` di browser. Lihat Terminal A. Browser biasanya juga meminta
   `/favicon.ico` (ikon tab); server menjawab `404`, dan itu wajar.
   TODO(verify): langkah di browser tidak dijalankan saat modul ditulis.

**Bila memakai VPS:** browser di laptop tidak melihat `localhost` milik VPS. SSH adalah cara masuk ke
VPS dari laptop, dan dapat sekaligus membuat terowongan. Jalankan di laptop, biarkan terbuka, lalu buka
alamat yang sama di browser laptop:
```
ssh -L 58105:127.0.0.1:58105 <user>@<alamat-vps>
```
Artinya: permintaan ke port `58105` di laptop diteruskan lewat sambungan SSH ke port `58105` di VPS.
TODO(verify): terowongan SSH tidak dijalankan saat modul ditulis.

## Bagian B: ubah server
1. Buka `nano ServerKampus.java`. Di bagian bertanda `(1)`, tambahkan halaman `/jadwal` yang menampilkan
   satu jadwal Anda. Tirulah blok `/info`, dan letakkan **sebelum** baris `return null;`.
2. Sebelum mencoba, tentukan: apa yang harus Anda lakukan agar server memakai kode baru? Buktikan.
3. Periksa dengan `curl -i http://127.0.0.1:58105/jadwal` dan lewat browser.

## Bagian C: catatan
Buat `catatan.txt` berisi satu contoh perintah untuk masing-masing status code yang Anda dapatkan:
`200`, `404`, `405`, `500`.

Biarkan server menyala sampai review hasil selesai.

## Petunjuk khusus modul
- `curl: (7) Failed to connect`: "Apakah Terminal A masih menampilkan server yang menyala? Di port berapa?"
- `/jadwal` masih `404`: "Sudahkah di-compile ulang? Sudahkah server lama dimatikan lalu dinyalakan lagi?"
- `BindException`: "Adakah server Anda yang lain masih menyala di terminal lain?"
- Galat `javac` sesudah menambah blok: "Baris berapa yang disebut? Cocokkan kurung kurawal dengan blok `/info`."
