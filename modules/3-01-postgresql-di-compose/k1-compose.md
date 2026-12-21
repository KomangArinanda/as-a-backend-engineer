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
- **Pertanyaan:** Rekan menulis `ports: ["5432:5432"]` dan password literal
  `POSTGRES_PASSWORD: admin123` di `compose.yaml`, lalu push ke git. Apa dua
  risikonya di VPS, dan apa perbaikan untuk masing-masing?
- **Pertanyaan varian:** Aplikasi di container lain (satu Compose) perlu
  menghubungi database. Apakah ia butuh port yang dipublikasikan ke host?
- **Kriteria tuntas:** Risiko 1: port terbuka ke semua alamat, database bisa
  dijangkau dari internet. Perbaikan: ikat ke `127.0.0.1`. Risiko 2: password
  masuk riwayat git dan bisa dibaca siapa pun yang punya repo. Perbaikan: ambil
  dari `.env` (di-`.gitignore`), commit hanya `.env.example`. Varian: tidak.
  Container dalam jaringan Compose yang sama memanggil `db:5432` langsung.
  `ports` hanya untuk akses dari luar jaringan itu.
- **Jawaban keliru yang lazim:** "Ganti password-nya saja yang lebih panjang."
  "Firewall VPS pasti menutup port itu."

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
