# Break-it

Hanya di lab (`~/labs/kafka`, laptop atau VPS). Jalankan skill `preflight` (kategori Break-it)
dulu. Pastikan tugas mandiri sudah lolos review hasil (`uji.sh` delapan `ok`), `A` terisi, dan
Kafka lab hidup. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.
Kedua sabotase memakai berkas override Compose di `aset/breakit/`, jadi `compose.yaml` mentee
tidak diubah.

## Skenario 1: "Broker sehat, tetapi UI tidak mau connect"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/kafka
  docker compose -f compose.yaml -f $A/breakit/advertised-salah.yaml up -d --wait
  docker compose restart kafka-ui
  sleep 30
  curl -s localhost:58085/api/clusters | grep -o '"status":"[A-Z]*"'
  docker compose ps --format '{{.Service}} {{.Status}}'
  kc kafka-topics.sh --list --bootstrap-server kafka:9092
  ```
  Beri tahu mentee: "Kemarin Kafka UI menampilkan cluster Online. Sejak rilis konfigurasi tadi
  pagi, UI tidak bisa connect. Broker sehat, dan CLI di container `kafka` jalan."
- **Gejala:** status cluster `INITIALIZING` (bukan `ONLINE`), `kafka` tetap `healthy`, CLI di
  dalam container `kafka` menampilkan daftar topik. Log UI berisi `Connection to node 1
  (localhost/127.0.0.1:9092) could not be established` berulang.
- **Petunjuk 1 (penuntun):** Baca alamat di pesan itu. Bootstrap UI-nya `kafka:9092`, tetapi
  alamat yang dicoba `localhost`. Dari mana UI mendapat alamat kedua itu?
- **Petunjuk 2 (arah):** Cetak `advertised.listeners` dari broker. Lalu jalankan `kafka-topics
  --list` dari container **lain** di jaringan `idpkafka_default`. Hasilnya sama dengan UI?
- **Akar masalah:** listener `INTERNAL` diiklankan sebagai `localhost:9092`. Klien di container
  lain mendapat metadata dengan `localhost`, yang berarti container klien sendiri. CLI di
  container `kafka` tetap jalan karena di sana `localhost` memang broker itu. Healthcheck juga
  jalan dari dalam container `kafka`, jadi ia tidak menangkap masalah ini.
- **Perbaikan benar:** iklankan `INTERNAL://kafka:9092`. Lalu restart UI supaya ia membaca
  metadata baru: `docker compose up -d --wait` (tanpa file override), `docker compose restart
  kafka-ui`. **Bukan perbaikan:** menambah `ports: 9092`, mematikan firewall, atau mengubah
  bootstrap UI ke `localhost:9092` (UI di container tidak menjangkau host dengan cara itu, dan
  masalah yang sama muncul pada klien lain). Bukti: status `ONLINE` dan `sh $A/uji.sh`
  delapan `ok`.
- **Pemulihan lab:**
  ```
  cd ~/labs/kafka
  docker compose up -d --wait
  docker compose restart kafka-ui
  sleep 30; sh $A/uji.sh | grep -c '^ok'
  ```
  Harus mencetak `8`.
- **Pertanyaan pencegahan:** "Healthcheck mana yang akan menangkap ini sebelum rilis? Apa yang
  harus ikut diuji di pipeline: klien dari luar container broker?"

## Skenario 2: "Producer jalan, consumer group diam"
- **Prasyarat:** tugas mandiri lolos review hasil. **Data lab hilang** (butuh `down -v`).
- **Sabotase (perintah):**
  ```
  cd ~/labs/kafka
  docker compose down -v
  docker compose -f compose.yaml -f $A/breakit/offsets-rf3.yaml up -d --wait
  kc kafka-topics.sh --create --topic t --partitions 3 --bootstrap-server kafka:9092
  echo 'x:hai' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic t --reader-property parse.key=true --reader-property key.separator=:
  kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic t
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic t --group g --from-beginning --max-messages 1 --timeout-ms 20000
  ```
  Beri tahu mentee: "Environment baru. Mengirim pesan berhasil, offset-nya bertambah. Tetapi
  consumer tidak menerima apa-apa. Kamu hanya boleh membaca log dan konfigurasi."
- **Gejala:** produce tanpa error, `kafka-get-offsets` menunjukkan satu partisi bernilai `1`,
  consumer berhenti dengan `TimeoutException` dan `Processed a total of 0 messages` setelah 20
  detik. Broker `healthy`.
- **Petunjuk 1 (penuntun):** Apa bedanya produce dan consume dengan `--group`? Apa yang group
  butuhkan dari broker?
- **Petunjuk 2 (arah):** `docker compose logs kafka | grep -i consumer_offsets`.
- **Akar masalah:** topik internal `__consumer_offsets` diminta dengan replication factor `3`,
  broker hanya satu, jadi pembuatannya gagal terus (`INVALID_REPLICATION_FACTOR`). Group tidak
  mendapat coordinator. Produce tidak memakai topik itu, jadi jalan.
- **Perbaikan benar:** replication factor topik internal `1` (`KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR`,
  bersama setting transaksi). Jalankan tanpa override supaya `compose.yaml` mentee yang berlaku,
  dan buat ulang dari `down -v` karena topik internal yang sudah gagal dibuat tidak diperbaiki
  sendiri. Ia juga harus menunjukkan baris itu di `compose.yaml`-nya. **Bukan perbaikan:** menaikkan `--timeout-ms`, atau memakai
  consumer tanpa group sebagai solusi permanen.
- **Pemulihan lab:**
  ```
  docker compose down -v
  docker compose up -d --wait
  kc kafka-topics.sh --create --topic order-events --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  sleep 20; sh $A/uji.sh | grep -c '^ok'
  ```
  Harus mencetak `8`.
- **Pertanyaan pencegahan:** "Tes mana (satu perintah) yang kamu jalankan setelah menaikkan
  Kafka baru, sebelum menyerahkannya ke tim aplikasi?"
