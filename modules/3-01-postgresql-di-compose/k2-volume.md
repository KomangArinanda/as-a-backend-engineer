# K2. Data dan volume: kenapa data selamat saat container dihapus [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Container itu sementara. Kamu boleh menghapusnya kapan saja, dan
  Compose membuatnya lagi dari image. Data database tidak boleh ikut sementara.
  Karena itu data ditulis ke **named volume**: tempat penyimpanan yang diurus
  Docker, hidup terpisah dari container. `down` menghapus container, volume
  tetap. `down -v` menghapus keduanya, dan data hilang.
- **Mekanisme:** Baris `dbdata:/var/lib/postgresql` di `compose.yaml` berarti
  "pasang volume `dbdata` di folder itu di dalam container". PostgreSQL menulis
  semua tabel di sana. Sisi kiri berupa path (`./x:/...`) berarti bind mount:
  folder milik laptop, tidak diurus Docker. Nama volume sebenarnya diawali nama project (nama
  folder), mis. `db-latihan_dbdata`. Cek dengan `docker volume ls`. Image
  PostgreSQL menjalankan `initdb` **hanya kalau folder data masih kosong**.
  Pada saat itu ia membuat user, password, dan database dari variabel
  `POSTGRES_*`. Kalau folder sudah berisi data, variabel itu **diabaikan**.
  Jadi mengubah `POSTGRES_PASSWORD` di `.env` sesudah volume ada tidak mengganti
  password yang tersimpan di dalam data (kita buktikan di Break-it). Lokasi
  folder data di dalam container bisa berbeda antar versi image. Kalau volume
  dipasang di path yang salah, volume itu tetap kosong. Data ditulis ke tempat
  lain: pada image yang dicek, ke anonymous volume di `/var/lib/postgresql`
  yang tidak ikut ke container baru sesudah `down`; di image lain bisa ke
  lapisan container. Periksa dengan `docker inspect` (bagian Mounts). Cek dokumentasi image untuk versi
  yang tercatat di README.
  Cara memeriksa: `docker compose config --volumes` (yang diminta),
  `docker volume ls` (yang ada, semua project), `docker inspect` bagian Mounts.
- **Analogi:** Container seperti meja kerja di kantor pinjaman, volume seperti
  lemari arsip pribadimu. Meja dibersihkan tiap malam, arsip tetap. Analogi ini
  berhenti di satu titik: kalau lemari dibuang (`down -v`), tidak ada tempat
  sampah untuk memulihkannya.
- **Salah kaprah umum:** (1) "`docker compose down` menghapus data." Tidak,
  kecuali dengan `-v`. (2) "Ganti `POSTGRES_PASSWORD` lalu `up` pasti
  mengganti password." Hanya berlaku pada inisialisasi pertama. (3) "Volume itu
  backup." Volume bukan backup: kalau disk rusak atau kamu salah `down -v`, data
  hilang. Backup dibahas di modul lain.
- **Pendalaman:** [S] Bind mount (`./data:/var/...`) vs named volume: kenapa
  named volume lebih aman untuk database di macOS. [B] `docker volume inspect`
  dan lokasi fisik volume.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan mengganti nama folder project dari `toko` menjadi
  `toko-baru`, lalu `up`. Tabelnya tidak ada. Apakah datanya terhapus?
  Bagaimana kamu membuktikannya, dan bagaimana mendapatkannya kembali?
- **Pertanyaan varian:** Seorang rekan memakai `./pgdata:/var/lib/postgresql`,
  bukan named volume, lalu menjalankan `docker compose down -v`. Apa yang
  terjadi pada data database-nya, dan kenapa?
- **Kriteria tuntas:** Tidak terhapus. Nama volume diawali nama project (nama
  folder), jadi project baru membuat volume kosong baru. Bukti: `docker volume
  ls` menampilkan `toko_dbdata` dan `toko-baru_dbdata`. Kembali: kembalikan
  nama folder, atau jalankan dengan `-p toko`. Varian: data tetap ada di folder
  `./pgdata`, karena itu bind mount (folder milik laptop), sedangkan `-v`
  menghapus volume yang diurus Docker.
- **Jawaban keliru yang lazim:** "Datanya hilang, seed lagi." "`-v` menghapus
  semua yang tertulis di `volumes:`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kamu membuat satu tabel, lalu `down` dan
  `up`. Tabelnya ada atau hilang? Bagaimana setelah `down -v`? Dan di titik
  mana volume tampak di `docker volume ls`?
- **Perintah:** (di `~/labs/db-latihan`, `.env` sudah diisi dari K1)
  ```
  cd ~/labs/db-latihan
  docker compose up -d --wait
  docker compose exec db psql -U idp -d idplab -c "CREATE TABLE catatan (isi text)" -c "INSERT INTO catatan VALUES ('masih ada?')"
  docker compose down
  docker volume ls | grep dbdata
  docker compose up -d --wait
  docker compose exec db psql -U idp -d idplab -c "SELECT * FROM catatan"
  docker compose down -v
  docker volume ls | grep dbdata
  docker compose up -d --wait
  docker compose exec db psql -U idp -d idplab -c "SELECT * FROM catatan"
  ```
- **Hasil diharapkan:** Sesudah `down` biasa, `volume ls` masih menampilkan
  `local   <folder>_dbdata`. Query pertama menampilkan satu baris `masih ada?`.
  Sesudah `down -v`, `volume ls` kosong, dan query terakhir gagal dengan
  `ERROR:  relation "catatan" does not exist`. Itu bukan error aneh: database
  baru dibuat dari nol.
- **Gerbang 2:** Kalau mentee menjawab bahwa tabel hilang setelah `down`
  biasa: minta ia menjalankan `docker volume ls` sesudah `down` dan membaca
  hasilnya, lalu menjelaskan apa yang masih ada.
