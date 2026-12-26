# K2. Topic, partisi, offset, broker, dan key [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Topic** adalah nama untuk sekumpulan log. Tiap topic dibagi menjadi **partisi**, dan
  tiap partisi adalah satu log terurut sendiri. **Offset** adalah nomor urut record **di dalam satu
  partisi**, bukan di seluruh topic. **Broker** adalah proses server yang menyimpan partisi.
  Kafka menjamin urutan **hanya di dalam satu partisi**. Record membawa `key` (opsional), `value`,
  timestamp, dan header. Record dengan key yang sama selalu masuk partisi yang sama, selama jumlah
  partisi tidak berubah.
- **Mekanisme:** Producer menghitung `hash(key)` lalu membaginya dengan jumlah partisi untuk memilih
  partisi. Jadi semua event satu order (`orderId` sebagai key) berurutan di satu partisi. Tanpa
  key, pemilihan partisi diserahkan ke producer, dan urutan antar-record tidak bisa diandalkan.
  Partisi juga unit paralelisme: dalam satu consumer group, satu partisi dibaca satu consumer
  (7-04). `kafka-topics --describe` menampilkan per partisi: `Leader` (broker yang melayani),
  `Replicas` (salinan), `Isr` (salinan yang sinkron). Node tunggal berarti satu replika, jadi
  tidak ada redundansi. Itu cukup untuk lab, bukan untuk production. Memilih key dan jumlah partisi
  dibahas di 7-02. Di disk, tiap partisi satu folder `<topic>-<nomor>` di `log.dirs`. Menambah
  partisi mengubah pemetaan key: pada percobaan, `o-1003` pindah dari partisi 2 (topic 3 partisi)
  ke partisi 5 (topic 6 partisi), sedangkan `o-1001` tetap di partisi 1.
- **Analogi:** Topic itu satu rak arsip, partisi itu laci di rak, offset itu nomor map di laci.
  Dalam satu laci urutan map pasti. Antar-laci tidak ada urutan, jadi "map ke-3" harus selalu
  disebut bersama nama lacinya. Analogi ini berhenti di key: laci dipilih otomatis dari label
  map, bukan oleh pembaca.
- **Contoh konkret:** Hands-on: enam event dari tiga order dikirim dengan `orderId` sebagai key.
  Semua event satu order ada di satu partisi dengan offset berurutan.
- **Salah kaprah umum:** (1) "Kafka menjamin urutan per topic." Hanya per partisi. (2) "Offset
  itu nomor global." Offset `0` ada di tiap partisi. (3) "Key harus unik." Key itu pengelompokan,
  bukan ID: banyak record berbagi key. (4) "Dua key berbeda pasti partisi berbeda." Bisa sama,
  seperti `o2` dan `o3` di hands-on. (5) "Lebih banyak partisi selalu lebih cepat." Ada
  harganya (7-02).
- **Pendalaman:** [S] Replication factor dan `min.insync.replicas` pada cluster banyak broker.
  Di lab node tunggal, replication factor hanya boleh `1`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topic `order-events` punya 3 partisi dan memakai `orderId` sebagai key. Siang hari
  tim menambah partisinya menjadi 6. Apa yang bisa terjadi pada urutan event satu order yang
  eventnya tertulis sebelum dan sesudah penambahan itu, dan kenapa?
- **Pertanyaan varian:** Rekanmu bilang "offset 7 di topic `order-events` itu event kedelapan
  yang pernah masuk." Apa yang salah dari kalimat itu?
- **Kriteria tuntas:** Pemetaan key ke partisi memakai hash dibagi jumlah partisi, jadi saat jumlah
  berubah, key yang sama bisa pindah partisi (`o-1003` pindah 2 ke 5 pada percobaan). Event lama
  tertinggal di partisi lama, event baru masuk partisi baru, sehingga urutan per order tidak lagi
  dijamin di antara keduanya. Varian: offset hanya bermakna bersama nomor partisinya, dan hitungan
  "ke-8 yang masuk" tidak ada di Kafka.
- **Jawaban keliru yang lazim:** "Urutan dijamin karena key-nya sama, berapa pun jumlah partisinya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Topik 3 partisi, enam record dengan key `o1`, `o2`, `o3`,
  `o1`, `o2`, `o1`. Berapa partisi yang terpakai? Apakah ketiga record `o1` bersebelahan dalam
  keluaran consumer?
- **Perintah:**
  ```
  cd ~/labs/kafka-latihan
  kc kafka-topics.sh --create --topic latihan-order --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  kc kafka-topics.sh --describe --topic latihan-order --bootstrap-server kafka:9092
  printf 'o1:CREATED\no2:CREATED\no3:CREATED\no1:PAID\no2:PAID\no1:SHIPPED\n' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic latihan-order --reader-property parse.key=true --reader-property key.separator=:
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic latihan-order --group k2 --from-beginning --max-messages 6 --formatter-property print.key=true --formatter-property print.partition=true --formatter-property print.offset=true
  kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic latihan-order
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group k2
  ```
- **Hasil diharapkan:** `describe`: `PartitionCount: 3`, `ReplicationFactor: 1`, tiga baris dengan
  `Leader: 1 Replicas: 1 Isr: 1`. Keluaran consumer: `o1` ada di satu partisi (kurang lebih
  partisi 1) dengan offset `0, 1, 2` berurutan `CREATED, PAID, SHIPPED`. `o2` dan `o3` sama-sama
  di partisi lain (kurang lebih partisi 2), offset `0, 1, 2` dengan urutan tulis
  `o2 CREATED`, `o3 CREATED`, `o2 PAID`. Satu partisi tetap kosong. **Urutan baris antar-partisi
  di layar bisa berbeda tiap run.** `kafka-get-offsets` memberi `latihan-order:<p>:<akhir>` per
  partisi (kurang lebih `0:0`, `1:3`, `2:3`). Pemetaan key ke partisi bisa berbeda kalau jumlah
  partisi lain. `--describe` group menunjukkan `LAG 0` setelah semua terbaca.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `o2` dan `o3` bisa
  satu partisi padahal keynya beda, dan apa artinya untuk urutan antar-order.
- **Studi kasus (halaman):** tiga event `o-1001` dikirim tanpa key ke `order-events` (3 partisi):
  `CREATED` dan `SHIPPED` di partisi 2 (offset 0, 1), `PAID` di partisi 0 (offset 0), consumer menerima
  `SHIPPED` sebelum `PAID`. Dengan key `o-1001`: semua di partisi 1, offset 0, 1, 2. Partisi terpilih dan urutan
  tampil bisa berbeda di tiap run (kurang lebih). Satu record dibaca dengan `print.timestamp`,
  `print.headers`: `CreateTime:... Partition:1 Offset:0 NO_HEADERS o-1001 {...}`.
