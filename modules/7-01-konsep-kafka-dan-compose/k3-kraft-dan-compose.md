# K3. KRaft dan Kafka di Compose [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kafka modern mengelola metadata cluster (siapa leader partisi, topik apa ada) sendiri
  lewat **KRaft**: sekelompok node berperan **controller** menyepakati metadata. Tidak ada
  ZooKeeper. Di lab kita menjalankan **satu node** dengan peran ganda `broker,controller`. Image
  `apache/kafka` dikonfigurasi lewat environment variable `KAFKA_*`. Aturannya: awali `KAFKA_`,
  ubah titik menjadi underscore, huruf besar. `node.id` menjadi `KAFKA_NODE_ID`.
- **Mekanisme:** Setting yang **wajib konsisten** pada node tunggal:

  | Setting (env tanpa `KAFKA_`) | Isi di lab | Kenapa |
  |---|---|---|
  | `NODE_ID`, `PROCESS_ROLES` | `1`, `broker,controller` | satu node memikul dua peran |
  | `CONTROLLER_LISTENER_NAMES` dan `LISTENERS` | `CONTROLLER`, `CONTROLLER://:9093` | controller punya listener sendiri |
  | `CONTROLLER_QUORUM_VOTERS` | `1@kafka:9093` | format `id@host:port` node controller. Pakai nama service, sama dengan nama yang dilihat node lain |
  | `OFFSETS_TOPIC_REPLICATION_FACTOR`, `TRANSACTION_STATE_LOG_REPLICATION_FACTOR`, `TRANSACTION_STATE_LOG_MIN_ISR` | `1`, `1`, `1` | bawaan `3` mustahil dengan satu broker |
  | `LOG_DIRS` | `/var/lib/kafka/data` | arahkan data ke volume |

  Dua hal yang diamati di image: (1) tanpa `KAFKA_LOG_DIRS`, data ditulis ke `/tmp/kafka-logs`
  **di lapisan container**, sedangkan volume yang kamu pasang di `/var/lib/kafka/data` tetap
  kosong, jadi `down` menghapus data. (2) Berkas bawaan image menyebut `log.dirs` yang lain dan
  `localhost`, tetapi broker memakai nilai env. Kesimpulan saya: kalau env diberikan, kamu
  harus melengkapi semuanya sendiri. Di Compose, key `version:` usang: Compose memberi
  peringatan `the attribute version is obsolete` dan mengabaikannya. Hapus saja.
- **Analogi:** Controller itu panitia yang menyimpan daftar siapa memegang apa. Di node tunggal,
  panitianya satu orang yang juga bekerja di lapangan. Analogi ini berhenti di ketahanan: satu
  orang yang sakit berarti semuanya berhenti, dan cluster production memakai beberapa node.
- **Contoh konkret:** Hands-on: status quorum, topik internal dengan satu replika, lokasi data,
  dan topik yang hilang setelah `docker compose down`.
- **Salah kaprah umum:** (1) "KRaft butuh banyak node." Satu node cukup untuk lab. (2) "Mount
  volume ke direktori data di image otomatis menyimpan data." Hanya kalau `log.dirs` menunjuk ke
  sana. (3) "`down` aman, `down -v` yang menghapus data." Benar hanya bila data memang di volume.
  (4) "Salin compose dari slide, pasti jalan." Slide memakai `version:` usang, `latest`, dan
  konfigurasi listener yang tidak lengkap (K4).
- **Pendalaman:** [S] Cluster tiga node: voters `1@..,2@..,3@..` dan replication factor `3`.
  [B] Schema Registry dan Avro: di luar scope Track 7.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menjalankan node tunggal dengan `CONTROLLER_QUORUM_VOTERS` benar tetapi
  tanpa pengaturan replication factor topik internal. Broker start, produce berhasil, tetapi
  consumer dengan group diam. Kenapa, dan di mana kamu mencarinya?
- **Pertanyaan varian:** Rekanmu mengubah `KAFKA_NODE_ID` menjadi `2` tetapi
  `KAFKA_CONTROLLER_QUORUM_VOTERS` tetap `1@kafka:9093`. Apa yang terjadi saat `up`, dan di mana kamu
  melihat penyebabnya?
- **Kriteria tuntas:** Consumer group butuh topik internal `__consumer_offsets`, yang diminta
  dengan replication factor bawaan `3`. Satu broker tidak bisa memenuhinya (`INVALID_REPLICATION_
  FACTOR`), sehingga group tidak pernah mendapat coordinator. Produce tidak butuh topik itu. Cari
  di log broker. Varian: broker tidak jadi start dan container `Exited (1)`. Log memuat `If process.roles
  contains the 'controller' role, the node id 2 must be included in the set of voters
  controller.quorum.voters=Set(1)`. Lihat dengan `docker compose logs kafka`. Node id harus ada di voters.
- **Jawaban keliru yang lazim:** "Consumer-nya salah konfigurasi." Konfigurasi consumer-nya benar.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Compose latihan tidak punya volume. Kamu membuat topik,
  `docker compose down`, lalu `up`. Apakah topik masih ada? Siapa voter di quorum?
- **Perintah:**
  ```
  cd ~/labs/kafka-latihan
  kc kafka-metadata-quorum.sh --bootstrap-server kafka:9092 describe --status | grep -E 'LeaderId|CurrentVoters'
  kc kafka-log-dirs.sh --bootstrap-server kafka:9092 --describe | tail -1 | grep -o '"logDir":"[^"]*"'
  kc kafka-topics.sh --describe --topic __consumer_offsets --bootstrap-server kafka:9092 | head -1
  kc kafka-topics.sh --list --bootstrap-server kafka:9092
  docker compose down && docker compose up -d --wait
  kc kafka-topics.sh --list --bootstrap-server kafka:9092
  ```
- **Hasil diharapkan:** `LeaderId: 1` dan `CurrentVoters` berisi `"id": 1` dengan endpoint
  `CONTROLLER://kafka:9093`. `logDir` `/tmp/kafka-logs`. `__consumer_offsets` baru ada kalau sudah
  ada consumer group (jalankan K1 dulu): `PartitionCount: 50`, `ReplicationFactor: 1`. Daftar
  topik sebelum `down` memuat topik latihanmu, sesudahnya kosong: data ada di lapisan container
  yang ikut terhapus.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjukkan di `latihan.yaml` baris mana
  yang membuat `__consumer_offsets` punya satu replika, dan apa yang terjadi bila baris itu dihapus.
- **Studi kasus (halaman):** Compose dengan volume di `/var/lib/kafka/data` tanpa `KAFKA_LOG_DIRS`: topic
  `order-events` (4 record, offset akhir `0:0, 1:2, 2:2`) hilang setelah `down` lalu `up`. Volume
  `idpkafka_kafkadata` ada tetapi folder datanya kosong, `logDir` `/tmp/kafka-logs`. Dengan `KAFKA_LOG_DIRS`
  topic dan offset selamat, folder berisi `__cluster_metadata-0`, `meta.properties`, `order-events-*`.
- **Urutan start (log):** listener `CONTROLLER` (9093) dibuka dulu, broker mendaftar (`Successfully
  registered broker 1`), `STARTING` ke `RECOVERY` ke `RUNNING`, baru port 9092 dan 59092, lalu `Kafka Server started`.
