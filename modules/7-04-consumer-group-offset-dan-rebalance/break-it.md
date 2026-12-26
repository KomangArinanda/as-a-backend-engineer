# Break-it

Hanya di lab (`~/labs/spring/7-04` dan Kafka `~/labs/kafka`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil (`uji.sh` delapan `ok`), `A`, `kc`,
dan fungsi dari Persiapan terdefinisi. Jangan beri tahu mentee isi sabotase sebelum ia mendiagnosis.
Skenario 1 berjalan kurang lebih 50 detik, skenario 2 kurang lebih 40 detik.

## Skenario 1: "Consumer berputar di lima order yang sama"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** consumer dipasangi integrasi lambat (2 detik per record) dan `max.poll.interval.ms`
  yang diperketat, dengan batch lima record.
  ```
  cd ~/labs/spring/7-04
  P=--spring.kafka.consumer.properties
  buat lab-bo1 1; nyala > /dev/null && kirim lab-bo1 12
  rm -f diproses.txt
  nyala --lab.konsumen=true --lab.topik=lab-bo1 --lab.group=g-bo1 --lab.proses-ms=2000 --spring.kafka.consumer.max-poll-records=5 $P.max.poll.interval.ms=6000 > /dev/null
  sleep 45; hitung; grep -c 'poll timeout' app.log; grep -c ' ERROR ' app.log; grup g-bo1 | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5}'
  mati
  ```
  Beri tahu mentee: "Sejak integrasi baru, pembayaran dobel dan antrean tidak turun. Aplikasi sehat, tidak ada
  error, CPU rendah. Kemarin hanya ada perubahan di pemanggilan gateway."
- **Gejala:** `total` kurang lebih 22, `unik=5`, `ganda=5`, baris `poll timeout` kurang lebih 8 (dua per siklus), tidak ada baris `ERROR`,
  dan `committed: - dari 12`. Angka total bisa berbeda satu atau dua.
- **Petunjuk 1 (penuntun):** Record mana yang muncul berkali-kali di `diproses.txt`, dan apa yang tidak pernah
  muncul sama sekali?
- **Petunjuk 2 (arah):** Cari `poll timeout` di `app.log` dan bandingkan lama satu batch (`max.poll.records` x
  `proses-ms`) dengan `max.poll.interval.ms` di blok `ConsumerConfig values`.
- **Akar masalah:** Satu batch (5 x 2 detik = 10 detik) lebih lama dari `max.poll.interval.ms` (6 detik).
  Consumer keluar dari group, commit batch ditolak, partisi diberikan lagi, dan batch yang sama dibaca ulang.
  Siklusnya tidak pernah selesai, dan tidak ada exception di aplikasi.
- **Perbaikan benar:** kecilkan `max.poll.records` sampai batch jauh di bawah batas (di lab 2 record = 4
  detik), percepat atau beri timeout pada pemanggilan lambat, atau naikkan `max.poll.interval.ms` dengan sadar.
  **Bukan perbaikan:** menaikkan `session.timeout.ms`, menambah `concurrency` pada topik 1 partisi, atau
  me-restart consumer. Bukti: ulangi dengan group baru dan `--spring.kafka.consumer.max-poll-records=2`:
  `total=12 unik=12 ganda=0` dan `committed: 12 dari 12`.
- **Pemulihan lab:**
  ```
  mati; rm -f diproses.txt app.log
  kc kafka-topics.sh --delete --topic lab-bo1 --bootstrap-server kafka:9092
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-bo1
  ```
- **Pertanyaan pencegahan:** "Alarm apa yang menangkap ini lebih awal (lag per partisi yang tidak turun,
  rasio `poll timeout` di log, durasi pemrosesan per record), dan di mana kamu mengatur batas waktu pemanggilan
  gateway supaya satu batch tidak pernah melewati `max.poll.interval.ms`?"

## Skenario 2: "Satu order tidak pernah dibayar dan tidak ada error"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** seseorang memindahkan `acknowledge()` ke awal listener "supaya offset cepat maju".
  Lab mereproduksinya lewat `--lab.ack-awal=true`, lalu satu pod mati paksa (OOM) di tengah record.
  ```
  cd ~/labs/spring/7-04
  nyala > /dev/null; mati
  sh $A/crash.sh bo2 --spring.kafka.listener.ack-mode=MANUAL_IMMEDIATE --lab.ack-awal=true --lab.crash-titik=sebelum
  ```
  Beri tahu mentee: "Setelah satu pod restart karena OOM, finance menemukan satu order yang tidak pernah
  dibayar. Log tidak menunjukkan error. Perubahan terakhir: kode listener dirapikan."
- **Gejala:** `setelah crash: diproses=6`, `offset ter-commit: 7 dari 20`, lalu `total=19 unik=19 ganda=0`.
  Tidak ada duplikat, dan satu record (yang ketujuh) hilang.
- **Petunjuk 1 (penuntun):** Berapa record yang selesai diproses sebelum mati dan berapa offset yang sudah
  ter-commit? Apa selisihnya?
- **Petunjuk 2 (arah):** Baca `PemrosesPesanan`. Di baris ke berapa `acknowledge()` dipanggil dibanding
  pemrosesannya, dan apa yang terjadi kalau JVM mati di antara keduanya?
- **Akar masalah:** `acknowledge()` sebelum proses meng-commit record ketujuh sebelum selesai. JVM mati
  sebelum efeknya terjadi, dan setelah restart consumer melanjutkan dari offset 7: record itu dianggap sudah
  selesai. Semantics at-most-once tanpa disengaja.
- **Perbaikan benar:** panggil `acknowledge()` sesudah pemrosesan selesai (at-least-once), dan jadikan
  pemrosesan idempotent (7-05) karena ganda sekarang mungkin. **Bukan perbaikan:** menambah `try/catch` di
  sekitar proses, menaikkan `concurrency`, atau mengganti mode ack tanpa memindahkan barisnya. Bukti:
  ```
  sh $A/crash.sh bo2b --spring.kafka.listener.ack-mode=MANUAL_IMMEDIATE --lab.crash-titik=sebelum
  ```
  memberi `total=20 unik=20 ganda=0`.
- **Pemulihan lab:**
  ```
  mati; rm -f diproses.txt app.log
  for t in bo2 bo2b; do kc kafka-topics.sh --delete --topic lab-$t --bootstrap-server kafka:9092; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-$t; done
  nyala > /dev/null; mati; sh $A/uji.sh | grep -c '^ok'
  ```
  Harus mencetak `8`.
- **Pertanyaan pencegahan:** "Bagaimana kamu mencegah perubahan urutan `acknowledge()` lolos review (uji
  yang mematikan consumer di tengah record, atau aturan review pada kode listener), dan kenapa hilang lebih berbahaya
  daripada ganda untuk pembayaran?"
