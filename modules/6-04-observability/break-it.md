# Break-it

Hanya di lab (`~/labs/spring/6-04`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.

## Skenario 1: "Database batuk sebentar, aplikasinya restart terus"
- **Prasyarat:** tugas mandiri lolos review hasil, container `app` sehat.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-04
  cp $A/breakit/cek-hidup.sh .
  cp $A/breakit/restart.yaml compose.override.yaml
  docker compose up -d --no-deps app && tunggu
  sleep 15
  docker compose pause db
  sleep 90
  docker inspect -f 'restart={{.RestartCount}}' $(docker compose ps -q app)
  docker compose unpause db
  ```
  Beri tahu mentee: "Database tidak responsif sebentar. Kenapa aplikasi ikut mati berkali-kali,
  padahal kodenya tidak diubah?"
- **Gejala:** `restart` minimal 1 (di uji saya 5 dalam 90 detik, angkamu bisa berbeda).
  `docker compose logs app` berisi `Commencing graceful shutdown`, lalu berulang
  `Application run failed` karena database tidak menjawab saat start.
- **Petunjuk 1 (penuntun):** Siapa yang mematikan prosesnya, dan atas dasar apa?
- **Petunjuk 2 (arah):** Panggil URL yang dipakai probe itu saat database di-`pause`. Apa jawabnya?
- **Akar masalah:** liveness memakai `/actuator/health`, yang ikut memeriksa database. Restart tidak
  memperbaiki database, dan aplikasi yang baru pun tidak bisa start.
- **Perbaikan benar:** liveness memakai `/actuator/health/liveness`:
  ```
  sed -i.bak 's#/actuator/health >#/actuator/health/liveness >#' cek-hidup.sh
  docker compose up -d --force-recreate --no-deps app && tunggu
  sleep 15; docker compose pause db; sleep 45
  docker inspect -f 'restart={{.RestartCount}}' $(docker compose ps -q app)
  docker compose unpause db
  ```
  Hasilnya `restart=0`. Readiness tetap boleh memeriksa database.
  **Bukan perbaikan:** menaikkan jumlah kegagalan atau interval saja. Itu hanya menunda.
- **Pemulihan lab:**
  ```
  rm compose.override.yaml cek-hidup.sh cek-hidup.sh.bak
  docker compose up -d --force-recreate --no-deps app && tunggu
  ```
- **Pertanyaan pencegahan:** "Untuk tiap komponen di health check, apakah restart memperbaikinya?"

## Skenario 2: "Ada yang tahu password database kita"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-04
  cp $A/breakit/bantu-debug.yaml compose.override.yaml
  docker compose up -d --no-deps app && tunggu
  ```
  Beri tahu mentee: "Kemarin rekan men-debug di server. `application.properties` tidak berubah,
  tetapi laporan keamanan bilang password bisa diambil lewat HTTP. Buktikan, lalu tutup."
- **Gejala (buktikan dengan data lab sendiri):**
  ```
  P=$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)
  curl -s localhost:58640/actuator/env/SPRING_DATASOURCE_PASSWORD | grep -c "$P"
  curl -s -o heap.hprof -w 'heapdump %{http_code}\n' localhost:58640/actuator/heapdump
  grep -ac "$P" heap.hprof
  ```
  `env` menampilkan password apa adanya (`1`), `heapdump 200`, dan `grep` menemukan password di
  dalam berkas (angka lebih dari `0`).
- **Petunjuk 1 (penuntun):** Setelan bisa datang dari mana saja selain berkas properties?
- **Petunjuk 2 (arah):** Bandingkan `docker compose config` dengan `compose.yaml` milikmu.
- **Akar masalah:** variabel environment di `compose.override.yaml` mengalahkan
  `application.properties`: semua endpoint dibuka, `env` menampilkan nilai, `heapdump` diizinkan.
- **Perbaikan benar:** buang setelan debug itu, deploy ulang, lalu **ganti password** karena harus
  dianggap bocor (di lab cukup sebut langkahnya). Cegah dengan review konfigurasi deploy dan port
  management yang tidak dipublish.
  **Bukan perbaikan:** hanya mengubah `application.properties`, atau menyamarkan `env` sambil
  membiarkan `heapdump`.
- **Pemulihan lab:**
  ```
  rm compose.override.yaml heap.hprof
  docker compose up -d --force-recreate --no-deps app && tunggu
  curl -s -o /dev/null -w 'env %{http_code}\n' localhost:58640/actuator/env
  ```
  Hasilnya `env 404`.
- **Pertanyaan pencegahan:** "Cek apa yang kamu jalankan sesudah deploy supaya ini ketahuan?"
