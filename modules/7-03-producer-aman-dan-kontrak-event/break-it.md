# Break-it

Hanya di lab (`~/labs/spring/7-03` dan Kafka `~/labs/kafka`, laptop atau VPS). Jalankan skill
`preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil (`uji.sh` tujuh
`ok`), `A`, `kc`, dan fungsi dari Persiapan terdefinisi. Jangan beri tahu mentee isi sabotase sebelum ia
mendiagnosis. Skenario 1 menulis log sangat besar: ikuti durasinya dan hapus `app.log` sesudahnya.

## Skenario 1: "Satu pesan rusak, consumer berhenti dan disk penuh"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** consumer dijalankan tanpa `ErrorHandlingDeserializer`, topik berisi satu pesan
  yang bukan JSON di tengah event sehat.
  ```
  cd ~/labs/spring/7-03
  kc kafka-topics.sh --create --topic pp-prod --partitions 1 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  api "/kirim?topik=pp-prod&jumlah=3" -X POST | head -1
  echo 'bukan-json{' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic pp-prod
  api "/kirim?topik=pp-prod&jumlah=3&versi=2" -X POST | head -1
  nyala --lab.consumer=true --lab.topik=pp-prod --lab.group=g-bo1 --spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JacksonJsonDeserializer
  sleep 2
  api /terima | head -1
  ls -lh app.log | awk '{print $5}'
  grep -c 'Consumer exception' app.log
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group g-bo1
  mati
  ```
  Beri tahu mentee: "Pagi ini layanan `pembayaran` berhenti memproses dan lag naik. Alert disk
  berbunyi karena log. Kemarin hanya ada deploy kecil di producer lain. Tidak ada perubahan di consumer."
- **Gejala:** `perVersi={1=3}` (hanya tiga event pertama), `app.log` kurang lebih 250 MB dalam dua detik, ratusan
  ribu baris `Consumer exception`, dan `--describe` menunjukkan `CURRENT-OFFSET 3`, `LOG-END-OFFSET 7`,
  lag `4`. Angka log berbeda tiap run.
- **Petunjuk 1 (penuntun):** Offset consumer tetap sama tiap kali kamu cek. Apa yang dikatakan baris
  `Error deserializing VALUE for partition ... at offset N`?
- **Petunjuk 2 (arah):** Baca isi record di offset itu dengan `baca pp-prod 7`. Apa bedanya dengan yang
  lain, dan bagian mana dari alur consumer yang menjalankan deserializer?
- **Akar masalah:** record di offset 3 bukan JSON. Deserializer gagal di dalam `poll()`, sebelum
  listener, jadi tidak ada record yang bisa dilewati dan consumer mengulang record yang sama tanpa
  henti. Restart tidak membantu: ia mulai dari offset yang sama.
- **Perbaikan benar:** bungkus deserializer dengan `ErrorHandlingDeserializer` (properti yang ada di
  `application.properties`, jangan override), kirim ulang group baru atau lanjutkan group lama, dan
  siapkan penanganan record rusak (DLQ, 7-06). **Bukan perbaikan:** `try/catch` di listener,
  menaikkan `max.poll.records`, menghapus topik, atau me-restart consumer. Bukti:
  ```
  nyala --lab.consumer=true --lab.topik=pp-prod --lab.group=g-bo1b
  sleep 8; api /terima | head -1; grep -c ' ERROR ' app.log; mati
  ```
  memberi `perVersi={1=3, 2=3}` dan `1`.
- **Pemulihan lab:**
  ```
  mati; rm -f app.log
  kc kafka-topics.sh --delete --topic pp-prod --bootstrap-server kafka:9092
  for g in g-bo1 g-bo1b; do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
  ```
- **Pertanyaan pencegahan:** "Alarm apa yang menangkap ini lebih awal (lag per partisi yang tidak
  turun, ukuran log, rasio error deserialisasi), dan siapa yang bertanggung jawab atas kontrak
  topik yang ditulis banyak tim?"

## Skenario 2: "Producer sudah idempotent, tetapi order dobel"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** producer "dituning" untuk latensi rendah. Dua properti ikut diubah.
  ```
  cd ~/labs/spring/7-03
  P=--spring.kafka.producer.properties
  kc kafka-topics.sh --create --topic dobel-prod --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  nyala --spring.kafka.producer.acks=1 $P.request.timeout.ms=2 $P.retry.backoff.ms=50 $P.delivery.timeout.ms=30000 $P.linger.ms=0
  api "/kirim?topik=dobel-prod&jumlah=1000" -X POST | head -1
  isi dobel-prod
  ```
  Beri tahu mentee: "Tim memakai Kafka dengan setting bawaan yang katanya sudah idempotent. Setelah
  tuning latensi, laporan menunjukkan order dobel. Aplikasi melaporkan semua kirim sukses."
- **Gejala:** `ok=1000 gagal=0`, tetapi `isi` kurang lebih `2000` (di atas `1000`, angkanya berubah
  tiap run).
- **Petunjuk 1 (penuntun):** Berapa record di topik dibanding event yang dikirim, dan apakah
  `eventId` yang sama muncul dua kali (`baca dobel-prod 30 | cut -f4,5 | cut -c1-60 | sort | uniq -c`)?
- **Petunjuk 2 (arah):** Baca blok `ProducerConfig values` di `app.log`. Nilai apa yang berbeda dari
  bawaan, dan satu setting mana yang mematikan jaminan lain tanpa pesan?
- **Akar masalah:** `acks=1` secara diam-diam menonaktifkan idempotence (`enable.idempotence = false`),
  dan `request.timeout.ms` yang sangat kecil membuat producer mengulang kiriman yang sudah ditulis
  broker. Hasilnya duplikat, tanpa error.
- **Perbaikan benar:** hapus `acks=1` (kembali ke `acks=all`, idempotence aktif lagi), pakai
  `request.timeout.ms` yang masuk akal, dan tetap pasang dedup di consumer lewat `eventId` (7-05).
  **Bukan perbaikan:** menyalakan `enable.idempotence=true` bersama `acks=1` (producer menolak
  dibuat: `ConfigException`), atau menaikkan `retries`. Bukti: ulangi dengan topik baru tanpa `acks=1`
  dan `isi` bernilai `1000`.
- **Pemulihan lab:**
  ```
  mati
  kc kafka-topics.sh --delete --topic dobel-prod --bootstrap-server kafka:9092
  nyala && sh $A/uji.sh | grep -c '^ok'
  ```
  Harus mencetak `7`.
- **Pertanyaan pencegahan:** "Bagaimana kamu mencegah perubahan konfigurasi producer yang mematikan
  jaminan tanpa pesan (review konfigurasi, uji otomatis yang membaca `ProducerConfig`, atau
  alarm record ganda), dan kenapa consumer tetap harus tahan ganda?"
