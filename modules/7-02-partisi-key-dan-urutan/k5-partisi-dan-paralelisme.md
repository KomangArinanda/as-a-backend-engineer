# K5. Partisi dan paralelisme consumer: berapa partisi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Dalam satu consumer group, **satu partisi dibaca paling banyak satu consumer** pada
  satu waktu. Jadi jumlah partisi adalah batas atas paralelisme: dengan 3 partisi, consumer ke-4
  dalam group yang sama menganggur. Lebih banyak partisi memberi ruang paralelisme, tetapi ada
  harganya, dan jumlahnya sulit diubah belakangan (K3).
- **Mekanisme:** Broker (group coordinator) membagi partisi ke anggota group. Group lain
  membaca topik yang sama dengan pembagian sendiri-sendiri. Menentukan jumlah partisi:
  hitung `throughput puncak / throughput satu consumer` untuk jumlah consumer minimum, lalu beri
  ruang tumbuh (kali 2 atau lebih), karena menambah nanti memecah urutan. Harga partisi banyak:
  lebih banyak file di broker, replikasi dan election lebih berat, rebalance lebih lama, dan
  latency ujung ke ujung bisa naik. TODO(verify): angka batas praktis per broker. Hot partition
  (K4) membuat paralelisme semu: partisi ada banyak, tetapi satu consumer memegang hampir semua
  beban. Detail rebalance, offset, dan commit dibahas di 7-04.
- **Analogi:** Satu loket dilayani satu petugas. Menambah petugas melebihi jumlah loket tidak
  mempercepat antrean, hanya menambah yang berdiri menunggu. Analogi ini berhenti di satu titik:
  kalau satu petugas keluar, loketnya dioper ke petugas lain secara otomatis (rebalance).
- **Bukti uji (consumer 50 ms per record, 20 detik, kurang lebih):** topik 3 partisi: 3 consumer
  memproses 361+363+361 = 1.085; 6 consumer: tiga memproses 360 dan tiga `#PARTITIONS 0` memproses
  0 (total 1.084). Topik 6 partisi dengan 6 consumer: 6 x 361 = 2.167. Group `stok` 3 instance dan
  `loyalty` 2 instance pada topik 3 partisi: stok 1,1,1; loyalty 2 dan 1.
- **Contoh konkret:** Hands-on: topik 3 partisi dan 4 consumer dalam group `paralel`. Tiga
  consumer mendapat satu partisi masing-masing, satu consumer `#PARTITIONS 0`.
- **Salah kaprah umum:** (1) "Tambah consumer untuk menambah kecepatan, tanpa batas." Batasnya
  jumlah partisi. (2) "Banyak partisi selalu lebih baik." Ada biaya broker dan rebalance.
  (3) "Dua group saling berbagi partisi." Tiap group membaca semua partisi sendiri. (4) "Partisi
  banyak membuat urutan lebih baik." Urutan tetap per partisi.
- **Pendalaman:** [S] `concurrency` di `@KafkaListener` membuat beberapa consumer thread dalam
  satu aplikasi (7-04). [B] Kapasitas bisa naik tanpa menambah partisi dengan memproses record di
  thread pool, dengan konsekuensi urutan dan commit offset yang rumit.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik punya 6 partisi dan layanan stok (group `stok`) berjalan dengan 4 instance.
  Layanan loyalty (group `loyalty`) lalu ikut membaca topik itu dengan 2 instance. Berapa partisi
  dipegang tiap instance di masing-masing group, dan apakah loyalty mengurangi jatah stok?
- **Pertanyaan varian:** Puncak 300 event per detik, satu instance memproses 50 per detik. Berapa
  partisi minimal, dan berapa yang kamu pilih untuk produksi? Apa yang membuatmu tidak memilih
  200 partisi "supaya aman"?
- **Kriteria tuntas:** Stok: dua instance memegang 2 partisi, dua memegang 1 (uji: `q1` 0,1; `q2` 2,3;
  `q3` 4; `q4` 5), jadi beban tidak merata dan instance yang memegang 2 partisi menjadi batas laju
  group: jumlah instance sebaiknya pembagi jumlah partisi (2, 3, atau 6). Loyalty: group berbeda
  membaca keenam partisi dengan pembagian sendiri (dua instance, jatah serata mungkin), tidak mengurangi stok.
  Varian: minimal 6, pilih dengan ruang tumbuh (mis. 12), disertai alasan bahwa menambah belakangan
  memecah urutan. Menyebut biaya partisi sangat banyak.
- **Jawaban keliru yang lazim:** "Scale instance saja, Kafka akan membagi sendiri tanpa batas."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Empat consumer, satu group, topik 3 partisi. Berapa
  partisi di tiap consumer? Apa yang berubah kalau topiknya 6 partisi?
- **Perintah:** (topik `latihan-order` dari K4, atau topik 3 partisi apa pun)
  ```
  cd ~/labs/spring/7-02
  for i in 1 2 3 4; do kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic latihan-order --from-beginning --group paralel --consumer-property client.id=c$i --timeout-ms 40000 > /dev/null 2>&1 & done
  sleep 15
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group paralel --members --verbose
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group paralel
  sleep 35
  ```
- **Hasil diharapkan:** Daftar anggota berisi `c1` sampai `c4`. Kolom `#PARTITIONS` bernilai `1`
  untuk tiga anggota (dengan `CURRENT-ASSIGNMENT` `latihan-order:0`, `:1`, `:2`) dan `0` untuk
  satu anggota. **Anggota mana yang menganggur bisa berbeda tiap run.** Tabel kedua: tiga
  baris partisi dengan `LAG 0` karena semua sudah terbaca. Setelah kurang lebih 40 detik tanpa
  record, keempat consumer berhenti sendiri (itu sebabnya ada `sleep 35` di akhir).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menghitung ulang kebutuhan partisi untuk
  puncak 900 event per detik dengan 40 event per detik per instance, lengkap dengan ruang tumbuhnya.
