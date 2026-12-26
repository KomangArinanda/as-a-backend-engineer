# K1. Consumer group dan `concurrency` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Consumer group adalah sekumpulan consumer dengan `group.id` yang sama. Kafka membagi partisi topik
  di antara anggota group: satu partisi dipegang paling banyak satu consumer dalam group, satu consumer boleh
  memegang beberapa partisi. Group yang berbeda tidak saling tahu: masing-masing membaca seluruh topik dengan
  offset sendiri. Jadi jumlah partisi adalah batas paralelisme dalam satu group, dan menambah consumer di atas
  jumlah partisi hanya menambah consumer yang menganggur.
- **Mekanisme:** `@KafkaListener(groupId=..., concurrency=N)` membuat N container, masing-masing satu thread dan
  satu `KafkaConsumer` (satu anggota group). Anggota diberi partisi oleh group coordinator di broker lewat
  assignor (K4). Dengan 3 partisi: `concurrency=1` satu thread memegang tiga partisi (diproses bergantian dalam
  satu loop, jadi lambat), `concurrency=3` satu partisi per thread, `concurrency=5` tiga thread kerja dan dua
  thread menganggur (`#PARTITIONS 0` di `--members`). Urutan record tetap per partisi (7-02): paralelisme
  datang dari partisi berbeda, tidak dari memproses satu partisi dengan banyak thread. Instance aplikasi kedua
  dengan `group.id` yang sama bergabung ke group yang sama dan memicu rebalance. Total thread kerja di seluruh
  instance tetap dibatasi jumlah partisi. Memperbesar partisi (7-02) mengubah pemetaan key.
- **Analogi:** Kasir supermarket dan antrean per lajur. Satu lajur dilayani satu kasir pada satu waktu. Menambah
  kasir mempercepat selama ada lajur yang belum dilayani. Analogi ini berhenti di satu titik: kasir yang
  berhenti di tengah melempar lajurnya ke kasir lain, dan di Kafka perpindahan itu (rebalance) menghentikan
  semua lajur sebentar (K4).
- **Contoh konkret:** 60 record, 3 partisi, 100 ms per record. `concurrency=1`: kurang lebih 6300 ms.
  `concurrency=3`: kurang lebih 2500 ms. `concurrency=5`: tetap kurang lebih 2500 ms, hanya tiga thread yang
  bekerja. `concurrency=2`: kurang lebih 3900 ms (thread `[0, 1]` memegang 36 record, thread `[2]` 24).
  Dua instance `concurrency=2` dengan group sama: empat anggota, satu `#PARTITIONS 0`.
  Dua layanan dengan `group.id` sama (120 record, 3 partisi): satu membaca 69 record, satu 51 (kurang lebih,
  tergantung kapan instance kedua bergabung), lag 0 dan tanpa error. Dengan group berbeda: keduanya 120.
- **Salah kaprah umum:** (1) "`concurrency=10` membuat consumer sepuluh kali lebih cepat." Dibatasi jumlah
  partisi. (2) "Dua consumer dengan group sama menerima pesan yang sama." Yang sama hanya untuk group berbeda.
  (3) "Satu thread per partisi artinya urutan terjamin di semua partisi." Urutan hanya per partisi. (4) "Group
  baru melanjutkan dari tempat group lain." Offset dipegang per group. (5) "Memproses di thread pool
  buatan sendiri mempercepat." Itu merusak hubungan antara commit dan selesai diproses (K2).
- **Pendalaman:** [S] `ConcurrentMessageListenerContainer` menamai thread `...#<listener>-<n>-C-1` dan
  `client.id` `consumer-<group>-<n>`. [B] `group.instance.id` (static membership) menahan rebalance saat restart cepat.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik `order-events` punya 3 partisi. `pembayaran` menjalankan 4 instance, masing-masing
  `concurrency=2`, dan lambat. Tim ingin menambah instance kelima. Apa yang terjadi pada beban, dan apa yang
  kamu usulkan?
- **Pertanyaan varian:** Group `pembayaran` punya 2 instance. Instance kedua mati dan tidak diganti. Siapa
  yang memproses partisi yang tadi dipegangnya, dan di perintah mana kamu melihat perpindahannya?
- **Kriteria tuntas:** Total 8 thread untuk 3 partisi: paling banyak 3 yang bekerja, 5 menganggur (tidak
  ada yang berubah dengan instance kelima). Solusi: tambah partisi (dengan efek ke pemetaan key, 7-02), atau
  percepat pemrosesan per record. Varian: partisi instance yang mati dipindahkan ke anggota yang tersisa lewat rebalance (K4),
  dan kolom `CONSUMER-ID` di `kafka-consumer-groups --describe --group` berganti ke anggota itu.
- **Jawaban keliru yang lazim:** "Naikkan `concurrency` ke 20."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 60 record di 3 partisi, 100 ms per record. Berapa lama kurang lebih
  untuk `concurrency` 1, 3, dan 5, dan thread mana yang memegang partisi mana?
- **Perintah:**
  ```
  cd ~/labs/spring/7-04
  buat lab-c 3
  nyala && kirim lab-c 60
  for c in 1 3 5; do
    mati; rm -f diproses.txt
    nyala --lab.konsumen=true --lab.topik=lab-c --lab.group=g-c$c --lab.concurrency=$c --lab.proses-ms=100
    sleep 12; echo "concurrency=$c"; api /konsumen
  done
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group g-c5 --members
  mati
  ```
- **Hasil diharapkan:** `diproses=60 unik=60` di ketiga run. `durasi_ms` kurang lebih 6400, 2600, 2600.
  `thread=` memuat satu thread berisi `[0, 1, 2]` pada `concurrency=1`, tiga thread masing-masing satu
  partisi pada 3 dan 5. `--members` untuk `g-c5` menampilkan lima baris, dua di antaranya `#PARTITIONS 0`.
- **Gerbang 2:** Kalau mentee memprediksi `concurrency=5` lebih cepat: minta ia membaca `--members`, lalu
  menjelaskan ke mana partisi keempat dan kelima pergi. Tidak ada, topiknya hanya punya tiga.
