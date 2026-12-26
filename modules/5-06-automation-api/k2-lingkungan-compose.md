# K2. Menyiapkan lingkungan: Dockerfile, Compose, healthcheck, `--wait`, `.env` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Lingkungan tes adalah **satu berkas Compose** yang menaikkan tiga hal: service kita
  (dibangun dari Dockerfile), PostgreSQL, dan WireMock sebagai gateway palsu. Tes baru boleh jalan
  setelah ketiganya **sehat**. Satu perintah menaikkan semuanya, satu perintah membuangnya.
- **Mekanisme:** (1) **Dockerfile**: mulai dari image runtime Java, salin jar, jalankan sebagai
  user biasa, buka port. Jar dibangun di luar dengan `./mvnw package` (alternatif: build bertahap
  di dalam Dockerfile, lebih mandiri tetapi lebih lambat). (2) **Compose**: tiap service punya
  `healthcheck` (perintah yang keluar `0` bila sehat). `depends_on` dengan
  `condition: service_healthy` membuat app baru start setelah database dan gateway sehat, jadi
  tidak ada "app naik sebelum database siap". (3) **`up -d --wait`**: menunggu semua service
  sehat, lalu kembali. Kode keluarnya bukan nol bila ada yang gagal, sehingga skrip dan pipeline
  bisa berhenti di situ. Tanpa `--wait`, `up -d` kembali sebelum app siap dan tes pertama gagal
  acak. (4) **Nama service adalah hostname**: app memanggil `db:5432` dan `gateway:8080`, bukan
  `localhost`. Port yang dibuka ke laptop hanya untuk tes, diikat ke `127.0.0.1`. (5) **`.env`**:
  Compose membaca berkas ini otomatis untuk mengisi `${VAR}`. Isinya port, tag image, dan
  password. Jangan di-commit. Variabel app diteruskan lewat blok `environment`, dan Spring
  membacanya lewat relaxed binding (`PAYMENT_TIMEOUT_MS` untuk `payment.timeout-ms`).
- **Image dan container:** `COPY` memakai jar yang ada saat image dibangun, dan environment
  ditetapkan saat container dibuat. `up` tanpa `--build` memakai image lama walau jar sudah baru.
- **Analogi:** Daftar periksa sebelum lepas landas: tiap sistem melapor "siap", dan pesawat
  baru bergerak setelah semuanya melapor. Analogi ini berhenti di satu titik: laporan "siap"
  hanya sebaik pertanyaan yang diajukan healthcheck. Kalau healthcheck hanya mengecek port
  terbuka, bukan kesehatan aplikasi, laporannya bisa bohong.
- **Contoh konkret:** Compose di bawah menaikkan tiga service. `up -d --wait` selesai dalam
  kurang lebih setengah menit pertama (build image), dan `docker compose ps` menunjukkan
  tiga baris `healthy`. `exec app printenv` memperlihatkan variabel yang benar-benar diterima
  container, tempat pertama yang dilihat kalau konfigurasi dicurigai.
- **Salah kaprah umum:** (1) "`depends_on` saja cukup." Tanpa `condition: service_healthy`, ia
  hanya menunggu container **dimulai**, bukan siap. (2) "Port terbuka berarti aplikasi siap."
  Database membuka port beberapa detik sebelum bisa melayani query. (3) "Compose bisa memakai
  `localhost` untuk memanggil container lain." Di dalam container, `localhost` adalah container
  itu sendiri.
- **Pendalaman:** [S] Build bertahap (multi-stage) di Dockerfile. [S] Menyalakan service
  tertentu saja (`up db gateway`). [B] `docker compose watch`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu mengubah `PAYMENT_MAX_PERCOBAAN` di `.env`, lalu menjalankan
  `docker compose restart app`. `exec app printenv` masih menunjukkan nilai lama. Kenapa, dan apa
  yang benar?
- **Pertanyaan varian:** Dari laptop, `curl http://127.0.0.1:58560` berhasil. Container lain di
  Compose yang sama memanggil `http://app:58560` dan ditolak. Jelaskan, dan sebut alamat yang benar.
- **Kriteria tuntas:** Environment ditetapkan saat container **dibuat**. `restart` menjalankan ulang
  container yang sama, jadi nilai lama tetap. Pakai `up -d --wait` (dengan proyek yang sama), yang
  membuat ulang container yang konfigurasinya berubah, lalu periksa dengan `printenv`. Varian:
  `58560` hanya pintu di laptop. Di jaringan Compose, pakai nama service dan port container:
  `http://app:8080`.
- **Jawaban keliru yang lazim:** "Tambah `ports` lagi" atau "tunggu lebih lama".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Service mana yang naik paling akhir, dan apa yang
  terjadi bila gateway tidak sehat?
- **Perintah:** Tulis tiga berkas di folder `toko`. Dockerfile:
  ```
  cd ~/labs/spring/5-06/toko
  cat > Dockerfile <<'EOF'
  ARG JAVA_VERSION
  FROM eclipse-temurin:${JAVA_VERSION}-jre
  WORKDIR /app
  COPY target/toko-*.jar app.jar
  USER 1000
  EXPOSE 8080
  ENTRYPOINT ["java", "-jar", "/app/app.jar"]
  EOF
  ```
  `compose.yaml`:
  ```
  cat > compose.yaml <<'EOF'
  services:
    db:
      image: postgres:${PG_TAG}
      environment:
        POSTGRES_DB: toko
        POSTGRES_USER: toko
        POSTGRES_PASSWORD: ${DB_PASSWORD}
      ports:
        - "127.0.0.1:${DB_PORT}:5432"
      volumes:
        - dbdata:/var/lib/postgresql
      healthcheck:
        test: ["CMD-SHELL", "pg_isready -U toko -d toko"]
        interval: 3s
        timeout: 3s
        retries: 20

    gateway:
      image: wiremock/wiremock:${WIREMOCK_TAG}
      ports:
        - "127.0.0.1:${WM_PORT}:8080"
      volumes:
        - ./wiremock/mappings:/home/wiremock/mappings:ro
      healthcheck:
        test: ["CMD-SHELL", "curl -sf http://localhost:8080/__admin/mappings > /dev/null"]
        interval: 3s
        timeout: 3s
        retries: 20

    app:
      build:
        context: .
        args:
          JAVA_VERSION: ${JAVA_VERSION}
      image: idp-lab-5-06-toko
      environment:
        DB_URL: jdbc:postgresql://db:5432/toko
        DB_USER: toko
        DB_PASSWORD: ${DB_PASSWORD}
        PAYMENT_URL: http://gateway:8080
        PAYMENT_TIMEOUT_MS: ${PAYMENT_TIMEOUT_MS}
        PAYMENT_MAX_PERCOBAAN: ${PAYMENT_MAX_PERCOBAAN}
      ports:
        - "127.0.0.1:${APP_PORT}:8080"
      depends_on:
        db:
          condition: service_healthy
        gateway:
          condition: service_healthy
      healthcheck:
        test: ["CMD-SHELL", "curl -sf http://localhost:8080/actuator/health > /dev/null"]
        interval: 3s
        timeout: 3s
        retries: 30

  volumes:
    dbdata:
  EOF
  ```
  `.env` (variabel `PG_TAG`, `JAVA_VERSION`, dan `WIREMOCK_TAG` diambil dari terminalmu, karena
  heredoc ini tanpa tanda kutip, dan password acak dibuat sekali di sini):
  ```
  cat > .env <<EOF
  PG_TAG=$PG_TAG
  WIREMOCK_TAG=$WIREMOCK_TAG
  JAVA_VERSION=$JAVA_VERSION
  DB_PASSWORD=$(openssl rand -hex 8)
  APP_PORT=58560
  DB_PORT=56456
  WM_PORT=56457
  PAYMENT_TIMEOUT_MS=500
  PAYMENT_MAX_PERCOBAAN=2
  EOF
  echo ".env" >> .gitignore
  ```
  Naikkan, periksa, dan lihat apa yang diterima container:
  ```
  docker compose -p idp-lab-5-06 config --quiet && echo "config ok"
  docker compose -p idp-lab-5-06 up -d --build --wait > up.log 2>&1; echo "kode keluar: $?"
  docker compose -p idp-lab-5-06 ps --format '{{.Service}} {{.Health}}' | sort
  curl -s http://127.0.0.1:58560/actuator/health; echo
  docker compose -p idp-lab-5-06 exec app printenv | grep -E '^PAYMENT'
  ```
- **Hasil diharapkan:** `config ok`, `kode keluar: 0` (build pertama bisa beberapa menit), tiga
  baris `app healthy`, `db healthy`, `gateway healthy`,
  `{"groups":["liveness","readiness"],"status":"UP"}`, dan tiga baris `PAYMENT_...` dengan
  nilai dari `.env`. Biarkan Compose menyala untuk konsep berikutnya. `docker compose ... down -v`
  nanti di akhir lab.
- **Gerbang 2:** Kalau `up --wait` gagal, jangan tebak: `docker compose -p idp-lab-5-06 ps` lalu
  `docker compose -p idp-lab-5-06 logs <service>` untuk service yang `unhealthy` atau `exited`.
