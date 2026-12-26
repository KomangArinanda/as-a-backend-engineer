# K1. Container dan Compose untuk database [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kamu tidak memasang PostgreSQL di laptop. Kamu menjalankan **image**
  (paket siap pakai) sebagai **container** (proses terisolasi). **Compose**
  mencatat cara menjalankannya di satu berkas, `compose.yaml`, jadi laptop mana
  pun cukup mengetik `docker compose up -d` dan hasilnya sama. Berkas itu bisa
  masuk git. Isinya bisa dibaca orang lain.
- **Mekanisme:** `compose.yaml` punya daftar **service**. Satu service di sini:
  `db`. Bagian pentingnya:
  `image` (apa yang dijalankan), `environment` (konfigurasi awal: user, password,
  nama database), `ports` (pintu dari laptop ke container), `healthcheck`
  (perintah yang dijalankan berkala untuk tahu database sudah siap).
  Nilai rahasia tidak ditulis di berkas. Compose membacanya dari `.env` lewat
  `${NAMA}`. Bentuk `${NAMA:?pesan}` membuat Compose berhenti dengan pesan kalau
  nilainya kosong, jadi kamu tidak menjalankan database tanpa password.
  Port ditulis `127.0.0.1:55432:5432`: hanya laptop sendiri yang bisa
  mengetuk. Tanpa `127.0.0.1`, Docker membukanya ke semua alamat. Di VPS itu
  berarti database terbuka ke internet, dan aturan firewall biasa bisa
  terlewati karena Docker menulis aturannya sendiri. `pg_isready` adalah alat
  bawaan PostgreSQL yang menjawab "sudah menerima koneksi atau belum".
  Perintah harian: `up -d` (jalankan di latar belakang), `up -d --wait` (tunggu
  sampai healthy), `ps`, `logs`, `down`.
  `depends_on` bentuk daftar hanya mengatur urutan menyalakan. Supaya service
  lain menunggu database siap: `depends_on: {db: {condition:
  service_healthy}}`. Saat volume masih kosong, image menyiapkan data dengan
  server sementara yang hanya mendengar di socket lokal, jadi healthcheck
  sebaiknya `pg_isready -h 127.0.0.1`.
- **Analogi:** Compose seperti resep tertulis di dapur. Siapa pun yang punya
  resep dan bahan yang sama bisa memasak hidangan yang sama. Analogi ini
  berhenti di satu titik: resep tidak menyimpan hasil masakan. Data basis data
  butuh tempat sendiri (K2).
- **Salah kaprah umum:** (1) "Container itu mesin virtual kecil." Container
  berbagi kernel dengan host dan hanya satu proses utama. (2) "Port `5432:5432`
  sama saja dengan `127.0.0.1:5432:5432`." Beda: yang pertama membuka ke semua
  alamat. (3) "Container `Up` berarti database siap." `Up` hanya berarti proses
  hidup. `healthy` baru berarti `pg_isready` menjawab ya.
- **Pendalaman:** [S] `depends_on` dengan `condition: service_healthy` untuk
  aplikasi yang menunggu database. [B] Satu project Compose punya jaringan
  sendiri, jadi service lain memanggil database dengan nama `db`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `compose.yaml` sebuah project berisi
  `"127.0.0.1:6000:5432"` pada service `db`. Aplikasi GUI di laptop menyambung
  ke port berapa? Service `api` di project yang sama memakai host dan port apa?
  Kenapa berbeda?
- **Pertanyaan varian:** Dua project berbeda di satu laptop sama-sama menulis
  `"127.0.0.1:${DB_PORT:-55432}:5432"`. `up` di project kedua gagal. Kenapa,
  padahal tiap container punya port 5432 sendiri, dan apa yang kamu ubah tanpa
  menyentuh berkas yang ada di git?
- **Kriteria tuntas:** GUI ke `127.0.0.1` port 6000. `api` ke host `db` port
  5432: ia lewat jaringan internal Compose, langsung ke port di dalam
  container, tidak lewat pemetaan laptop. Varian: port di sisi laptop hanya
  bisa dipakai satu pihak (55432 bentrok), sedangkan 5432 di dalam tiap
  container terpisah. Isi `DB_PORT` lain di `.env` project kedua.
- **Jawaban keliru yang lazim:** "`api` pakai `localhost:6000`." "Ganti 5432 di
  sisi container."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sebelum `docker compose up`, apa yang
  terjadi kalau `.env` belum ada? Setelah `up -d`, apakah status langsung
  `healthy`? Di alamat mana port database terlihat di `docker compose ps`?
- **Perintah:**
  ```
  mkdir -p ~/labs/db-latihan/sql && cd ~/labs/db-latihan
  cat > .env.example <<'EOF'
  # salin ke .env lalu isi. PG_TAG: lihat "Versi referensi" di README.MD
  PG_TAG=
  POSTGRES_PASSWORD=
  DB_PORT=55432
  EOF
  cat > compose.yaml <<'EOF'
  services:
    db:
      image: postgres:${PG_TAG:?isi PG_TAG di .env}
      environment:
        POSTGRES_USER: idp
        POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:?isi POSTGRES_PASSWORD di .env}
        POSTGRES_DB: idplab
      ports:
        - "127.0.0.1:${DB_PORT:-55432}:5432"
      volumes:
        - dbdata:/var/lib/postgresql
        - ./sql:/sql:ro
      healthcheck:
        test: ["CMD-SHELL", "pg_isready -U idp -d idplab"]
        interval: 5s
        timeout: 3s
        retries: 10

  volumes:
    dbdata:
  EOF
  docker compose config -q
  ```
  Perintah terakhir memeriksa isi tanpa menjalankan apa pun. Kamu akan melihat
  error karena `.env` belum ada. Lanjut:
  ```
  cp .env.example .env
  # buka .env: isi PG_TAG dari README.MD dan POSTGRES_PASSWORD dengan kata sandi lab
  docker compose config -q && echo konfigurasi-ok
  docker compose up -d
  docker compose ps
  sleep 10 && docker compose ps
  docker compose logs db | tail -3
  docker compose down
  ```
- **Hasil diharapkan:** `config -q` pertama (belum ada `.env`) gagal dengan
  `required variable PG_TAG is missing a value: isi PG_TAG di .env`. Kalau
  `PG_TAG` sudah diisi tetapi password masih kosong, pesannya berganti ke
  `POSTGRES_PASSWORD`. Setelah dua-duanya diisi: `konfigurasi-ok`. `ps` pertama
  bisa menunjukkan `health: starting`, yang kedua `Up ... (healthy)` dengan
  PORTS `127.0.0.1:55432->5432/tcp`. Log berakhir dengan `database system is
  ready to accept connections`. `down` menghapus container dan jaringan, bukan
  data (K2).
- **Gerbang 2:** Kalau mentee menjawab bahwa `Up` berarti siap: minta ia
  membandingkan kolom STATUS di dua `ps` dan menjelaskan bedanya.
