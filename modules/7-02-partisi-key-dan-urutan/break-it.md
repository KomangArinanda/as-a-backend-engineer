# Break-it

Hanya di lab (`~/labs/spring/7-02` dan Kafka `~/labs/kafka`, laptop atau VPS). Jalankan skill
`preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil
(`uji.sh` sepuluh `ok`), `A`, `kc`, dan fungsi dari Persiapan terdefinisi. Jangan beri tahu
mentee isi berkas sabotase sebelum dia mendiagnosis. `S=src/main/java/lab/idp/checkout`.

## Skenario 1: "Kapasitas naik, urutan order kacau"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** producer dibuat menyegarkan metadata tiap 2 detik supaya efeknya
  langsung terlihat (bawaannya 5 menit).
  ```
  cd ~/labs/spring/7-02 && S=src/main/java/lab/idp/checkout
  nyala --spring.kafka.producer.properties.metadata.max.age.ms=2000
  kc kafka-topics.sh --create --topic urut-prod --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  api "/urut?topik=urut-prod&strategi=order&langkah=CREATED,PAID" -X POST
  kc kafka-topics.sh --alter --topic urut-prod --partitions 5 --bootstrap-server kafka:9092
  sleep 4
  api "/urut?topik=urut-prod&strategi=order&langkah=SHIPPED" -X POST
  baca urut-prod 3000 | sh $A/cek-urut.sh
  ```
  Beri tahu mentee: "Kemarin tim menaikkan partisi `urut-prod` dari 3 ke 5 untuk menambah
  kapasitas. Sejak itu fulfillment sesekali menerima `SHIPPED` untuk order yang belum `PAID`.
  Kafka tidak mencatat error. Key-nya sudah `orderId`."
- **Gejala:** `record=3000`, `order_di_lebih_dari_satu_partisi` kurang lebih `782` dari
  1.000 order, dan `order_terbaca_mundur` kurang lebih ratusan (angkanya berbeda tiap run, bisa
  `0`).
- **Petunjuk 1 (penuntun):** Untuk satu order yang bermasalah, di partisi mana tiga event-nya?
  Gunakan `baca urut-prod 3000` dan `grep` ID order itu, mis. `o-00003`.
- **Petunjuk 2 (arah):** Bandingkan `partisi <key> 3` dan `partisi <key> 5`. Kapan perubahan itu
  terjadi relatif terhadap event yang sudah ada?
- **Akar masalah:** menaikkan partisi mengganti pembagi di rumus key. `SHIPPED` untuk sebagian
  order masuk partisi baru, sedangkan `CREATED` dan `PAID` tertinggal di partisi lama. Tidak ada
  jaminan urutan antar-partisi, jadi consumer bisa membaca `SHIPPED` lebih dulu.
- **Perbaikan benar:** perlakukan penambahan partisi sebagai migrasi. Buat topik baru dengan
  jumlah partisi target, jeda producer, kuras consumer topik lama sampai lag `0`, arahkan producer
  dan consumer ke topik baru. Consumer juga menolak transisi status yang mundur (7-05).
  **Bukan perbaikan:** menaikkan partisi lagi, memulai ulang consumer, atau menghapus event
  salah urut. Bukti: ulangi tiga putaran penuh ke `urut-prod-v2` (5 partisi) dengan `/urut`,
  `cek-urut.sh` memberi `order_di_lebih_dari_satu_partisi=0`.
- **Pemulihan lab:**
  ```
  mati
  for t in urut-prod urut-prod-v2; do kc kafka-topics.sh --delete --topic $t --bootstrap-server kafka:9092; done 2>/dev/null
  ```
- **Pertanyaan pencegahan:** "Siapa yang boleh menaikkan partisi topik produksi, dan apa
  yang harus dicek dulu (lag, key, consumer yang menganggap urutan)?"

## Skenario 2: "Tiga consumer, tetapi satu yang bekerja"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** `KunciPemilih` diganti versi yang "memudahkan pelacakan".
  ```
  cd ~/labs/spring/7-02 && S=src/main/java/lab/idp/checkout
  cp $S/KunciPemilih.java KunciPemilih.java.asli
  cp $A/breakit/KunciPemilih.java $S/
  nyala
  kc kafka-topics.sh --create --topic hot-order --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  api "/kirim?topik=hot-order&strategi=order" -X POST
  for i in 1 2 3; do kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic hot-order --group hot --consumer-property client.id=h$i --timeout-ms 40000 > /dev/null 2>&1 & done
  sleep 15
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group hot
  sleep 35
  ```
  Beri tahu mentee: "Topik 3 partisi, group 3 consumer, strategi `order` seperti di lab. Tetapi
  hanya satu consumer yang kerja dan CPU dua lainnya nol. Menambah instance tidak membantu."
- **Gejala:** respons `/kirim` memberi satu baris `pN=5000`. `--describe` menampilkan tiga partisi
  dengan `LOG-END-OFFSET` `5000` hanya di satu partisi dan `0` di dua lainnya.
- **Petunjuk 1 (penuntun):** Berapa record di tiap partisi? Dan record di partisi besar itu, key-nya
  apa saja?
- **Petunjuk 2 (arah):** Jalankan `baca hot-order 5` dan lihat kolom key. Lalu baca
  `KunciPemilih.kunci`.
- **Akar masalah:** key dibuat dari nilai konstan (`"OrderCreated"`), jadi semua record
  mendapat hash yang sama dan masuk satu partisi, apa pun strateginya. Menambah partisi atau
  consumer tidak mengubahnya.
- **Perbaikan benar:** key dari data yang membedakan record sekaligus menjadi unit urutan, di sini
  `orderId` lewat strategi `order` yang benar. Cek sebaran di topik baru. **Bukan perbaikan:**
  menambah partisi atau consumer, atau mengganti key dengan UUID acak per event kalau urutan per
  order masih dibutuhkan. Bukti: `/kirim` ke topik baru memberi sebaran kurang lebih `34%` per
  partisi terbesar, dan `sh $A/uji.sh` sepuluh `ok`.
- **Pemulihan lab:**
  ```
  mati
  cp KunciPemilih.java.asli $S/KunciPemilih.java && rm KunciPemilih.java.asli
  kc kafka-topics.sh --delete --topic hot-order --bootstrap-server kafka:9092
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group hot
  nyala && sh $A/uji.sh | grep -c '^ok'
  ```
  Harus mencetak `10`.
- **Pertanyaan pencegahan:** "Metrik apa yang kamu pasang alarmnya untuk menangkap ini (sebaran
  record per partisi, lag per partisi), dan uji apa yang menolak key konstan di CI?"
