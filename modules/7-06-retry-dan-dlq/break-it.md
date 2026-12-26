# Break-it

Hanya di lab (`~/labs/spring/7-06`, Kafka `~/labs/kafka`, PostgreSQL `~/labs/db`, laptop atau VPS). Jalankan skill
`preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil (`uji.sh` semua `ok`), `A`, `kc`,
`pe`, dan fungsi dari Persiapan terdefinisi. Jangan beri tahu mentee isi sabotase sebelum ia mendiagnosis. Skenario 1
berjalan kurang lebih 60 detik, skenario 2 kurang lebih 60 detik.

## Skenario 1: "Satu order buruk dan partisinya berhenti total"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** seseorang menghapus batas waktu backoff supaya "consumer tidak menyerah terlalu cepat".
  ```
  cd ~/labs/spring/7-06
  kosong; buat lab-bo1 1; buat lab-bo1.DLQ 1; nyala > /dev/null; kirim lab-bo1 8; mati
  nyala --lab.konsumen=true --lab.topik=lab-bo1 --lab.group=g-bo1 --lab.gagal-order=o-00003 --lab.retry=dlq --lab.backoff-total-ms=9223372036854775807 > /dev/null
  sleep 40; hasil; grep 'MASUK.*924eb89c' app.log | cut -c12-23 | tr '\n' ' '; echo
  grep -c ' ERROR ' app.log; grup g-bo1 | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5, "lag", $6}'
  mati
  ```
  Beri tahu mentee: "Sejak deploy tadi malam, pesanan checkout menumpuk. Consumer hidup, CPU rendah, tidak ada error di log.
  Perubahan terakhir: konfigurasi retry dirapikan."
- **Gejala:** `fulfillment=2`, enam cap waktu `MASUK` untuk satu `eventId` dengan jeda 1, 2, 4, 8, 16 detik (lalu 30),
  `0` baris `ERROR`, dan `committed: 2 dari 8 lag 6`. Tidak ada record yang sampai ke DLQ.
- **Petunjuk 1 (penuntun):** Hitung `MASUK` per `eventId`. Apakah ada satu `eventId` yang muncul berulang, dan apakah
  offset ter-commit bergerak sejak beberapa menit lalu?
- **Petunjuk 2 (arah):** Baca `KonfigurasiError`. Kapan `ExponentialBackOff` berhenti, dan apa nilai `setMaxElapsedTime`
  yang dipakai consumer ini (lihat argumen `nyala`)?
- **Akar masalah:** Tanpa batas waktu, `ExponentialBackOff` tidak pernah habis. Recoverer tidak pernah dipanggil, jadi
  record tidak ke DLQ, tidak ada `exhausted`, dan partisi berhenti di record itu. Jeda mentok 30 detik, jadi lag tampak
  naik pelan dan tidak ada alarm error.
- **Perbaikan benar:** batas waktu atau `setMaxAttempts` (nilai terbatas), dan DLQ sebagai tujuan akhir. Bukan perbaikan:
  menambah `concurrency` (satu partisi, satu thread yang macet), menaikkan `max.poll.interval.ms`, atau me-restart consumer
  (record yang sama diulang dari awal). Bukti:
  ```
  kosong; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-bo1
  nyala --lab.konsumen=true --lab.topik=lab-bo1 --lab.group=g-bo1 --lab.gagal-order=o-00003 --lab.retry=dlq > /dev/null
  sleep 16; hasil; dlq lab-bo1.DLQ | grep ringkasan; mati
  ```
  `fulfillment=7 order_unik=7` dan satu kelas `IllegalStateException=1` di DLQ.
- **Pemulihan lab:**
  ```
  mati; kosong; rm -f app.log
  kc kafka-topics.sh --delete --topic 'lab-bo1.*' --bootstrap-server kafka:9092
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-bo1
  ```
- **Pertanyaan pencegahan:** "Alarm apa yang menangkap ini lebih awal (umur offset ter-commit tidak bergerak selama N menit
  sementara lag lebih dari nol, atau jumlah `MASUK` per `eventId`), dan uji apa yang memastikan backoff selalu punya batas?"

## Skenario 2: "DLQ makin penuh setiap kali kami deploy"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** seseorang menghapus `setCommitRecovered(true)` karena "tidak ada yang memakainya". Record terakhir
  di partisi adalah poison.
  ```
  cd ~/labs/spring/7-06
  cp src/main/java/lab/idp/checkout/KonfigurasiError.java KonfigurasiError.java.asli
  sed -i.bak '/setCommitRecovered/d' src/main/java/lab/idp/checkout/KonfigurasiError.java; rm src/main/java/lab/idp/checkout/KonfigurasiError.java.bak
  kosong; buat lab-bo2 1; buat lab-bo2.DLQ 1; nyala > /dev/null; kirim lab-bo2 4; mati
  for i in 1 2 3; do nyala --lab.konsumen=true --lab.topik=lab-bo2 --lab.group=g-bo2 --lab.gagal-order=o-00004 --lab.retry=dlq > /dev/null; sleep 13; mati; done
  nyala > /dev/null; dlq lab-bo2.DLQ | grep -c '^dlq='; mati
  grup g-bo2 | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5, "lag", $6}'
  ```
  Beri tahu mentee: "Tim support bilang order o-00004 muncul tiga kali di DLQ. Kami deploy tiga kali hari ini, tidak ada
  order baru di topik itu. Consumer terlihat sehat dan lag satu."
- **Gejala:** `3` baris DLQ dengan `key=o-00004` dan `asal=lab-bo2-0@3` yang sama, `committed: 3 dari 4 lag 1`, `fulfillment=3`.
- **Petunjuk 1 (penuntun):** Bandingkan `asal=` ketiga baris DLQ. Apakah itu tiga kegagalan berbeda atau satu kegagalan yang
  dikirim tiga kali?
- **Petunjuk 2 (arah):** Lihat `grup` sesudah consumer berhenti. Siapa yang meng-commit offset record yang dipindahkan ke
  DLQ, dan apa kata `ack-mode` di `application.properties` tentang itu?
- **Akar masalah:** Dengan ack manual, `DefaultErrorHandler` tidak meng-commit offset record yang dipulihkan kecuali
  `setCommitRecovered(true)`. Record poison adalah yang terakhir, jadi tidak ada `acknowledge()` sesudahnya yang menutup
  celahnya. Tiap restart membaca ulang record itu, gagal lagi, dan mengirimnya ke DLQ lagi.
- **Perbaikan benar:** kembalikan `setCommitRecovered(true)`. Bukan perbaikan: menghapus duplikat DLQ dengan tangan tiap
  deploy, mematikan alarm DLQ, atau menaikkan retensi DLQ. Bukti:
  ```
  cp KonfigurasiError.java.asli src/main/java/lab/idp/checkout/KonfigurasiError.java
  kc kafka-topics.sh --delete --topic 'lab-bo2.*' --bootstrap-server kafka:9092; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-bo2
  sleep 5; kosong; buat lab-bo2 1; buat lab-bo2.DLQ 1; nyala > /dev/null; kirim lab-bo2 4; mati
  for i in 1 2 3; do nyala --lab.konsumen=true --lab.topik=lab-bo2 --lab.group=g-bo2 --lab.gagal-order=o-00004 --lab.retry=dlq > /dev/null; sleep 13; mati; done
  nyala > /dev/null; dlq lab-bo2.DLQ | grep -c '^dlq='; mati
  grup g-bo2 | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5, "lag", $6}'
  ```
  `1` baris DLQ dan `committed: 4 dari 4 lag 0`.
- **Pemulihan lab:**
  ```
  mati; kosong; rm -f app.log KonfigurasiError.java.asli
  grep -c 'setCommitRecovered' src/main/java/lab/idp/checkout/KonfigurasiError.java
  kc kafka-topics.sh --delete --topic 'lab-bo2.*' --bootstrap-server kafka:9092
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-bo2
  nyala > /dev/null; mati; sh $A/uji.sh | grep -c '^ok'
  ```
  `grep -c` memberi `1`, dan `uji.sh` memberi jumlah `ok` penuh (semua baris).
- **Pertanyaan pencegahan:** "Uji apa yang menangkap ini (restart consumer sesudah poison terakhir lalu hitung DLQ dan lag),
  dan kenapa tes dengan banyak record sehat sesudah poison tidak pernah menangkapnya?"
