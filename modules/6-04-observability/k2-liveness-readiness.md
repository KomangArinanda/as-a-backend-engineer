# K2. Liveness vs readiness di Compose [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Liveness** menjawab "apakah proses ini perlu dimulai ulang?". **Readiness** menjawab
  "apakah dia siap menerima request sekarang?". Database mati membuat aplikasi tidak siap, bukan
  perlu di-restart.
- **Mekanisme:** `/actuator/health/liveness` dan `/actuator/health/readiness` adalah health group.
  Bawaannya hanya melihat status aplikasi sendiri. Database baru ikut kalau kamu menambahkan
  `management.endpoint.health.group.readiness.include=readinessState,db`. `/actuator/health` polos
  memeriksa semuanya, termasuk database. Di Compose, `healthcheck` hanya memberi label `healthy`
  atau `unhealthy`. Label itu dipakai `depends_on: condition: service_healthy`, tetapi Compose
  **tidak** me-restart container `unhealthy`. `restart` bereaksi saat prosesnya keluar. Healthcheck
  dinilai dari exit code: `curl -s` tanpa `-f` tetap keluar `0` saat jawabannya `503`.
- **Analogi:** Kasir yang mesin kartunya rusak pasang papan "tutup sebentar" (readiness). Kamu
  tidak memecat lalu merekrut ulang kasirnya (liveness).
- **Contoh konkret:** Hands-on: `pause` database, lalu baca tiga endpoint.
- **Salah kaprah umum:** (1) "`readiness` otomatis cek database." Tidak. (2) "`unhealthy` akan
  di-restart Compose." Tidak. (3) Memakai `/actuator/health` sebagai liveness, padahal ada
  orkestrator atau skrip yang me-restart berdasarkan itu.
- **Pendalaman:** [S] Di Kubernetes, liveness gagal memicu restart, readiness gagal menghentikan
  traffic. [B] Readiness yang bergantung pada layanan luar bisa mematikan semua instance sekaligus.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sesudah start, aplikasimu butuh dua menit mengisi cache. HTTP sudah hidup, tetapi
  jawabannya masih salah. Apa yang seharusnya dijawab liveness dan readiness, dan kenapa?
- **Pertanyaan varian:** Layanan email pihak ketiga mati. Fitur utama tetap jalan. Masukkan ke
  readiness atau tidak?
- **Kriteria tuntas:** Liveness `UP` (restart cuma mengulang pengisian dari awal), readiness
  belum siap (`503`) sampai cache terisi. Varian: tidak, karena request utama masih bisa dilayani;
  pantau lewat metrik atau alert.
- **Jawaban keliru yang lazim:** "Dua-duanya `DOWN`, biar jelas ada masalah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan setelan bawaan, database di-`pause`. Apa status
  `health`, `liveness`, dan `readiness`?
- **Perintah:**
  ```
  cd ~/labs/spring/6-04
  cek() { for p in /actuator/health /actuator/health/liveness /actuator/health/readiness; do echo "$p $(curl -s -m 20 -o /dev/null -w '%{http_code}' localhost:58642$p)"; done; }
  nyala
  docker compose pause db; cek; docker compose unpause db
  nyala --management.endpoint.health.group.readiness.include=readinessState,db
  docker compose pause db; cek; docker compose unpause db
  sleep 5; cek; mati
  printf 'services:\n  app:\n    restart: unless-stopped\n    healthcheck:\n      test: ["CMD", "false"]\n      interval: 2s\n      retries: 2\n' > compose.override.yaml
  docker compose up -d --no-deps app; sleep 15
  docker inspect -f '{{.State.Health.Status}} restart={{.RestartCount}}' $(docker compose ps -q app)
  rm compose.override.yaml; docker compose up -d --no-deps app
  ```
- **Hasil diharapkan:** Bawaan saat `pause`: `health 503`, `liveness 200`, `readiness 200`.
  Dengan `db` di readiness: `503`, `200`, `503`. Sesudah `unpause`: semuanya `200`. Healthcheck yang
  selalu gagal: `unhealthy restart=0`.
- **Gerbang 2:** Minta mentee menjelaskan baris `readiness 200` yang pertama: kenapa itu berbahaya?
