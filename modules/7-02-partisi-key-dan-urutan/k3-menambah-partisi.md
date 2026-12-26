# K3. Menambah partisi: key pindah, urutan lama patah [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Jumlah partisi bisa **dinaikkan**, tidak bisa diturunkan. Setelah dinaikkan, rumus K1
  memakai pembagi baru, jadi sebagian key pindah ke partisi lain. Record lama tidak ikut pindah.
  Akibatnya event baru dan event lama dari satu key bisa berada di partisi berbeda, dan jaminan
  urutan per key patah untuk event yang melintasi titik penambahan.
- **Mekanisme:** Kafka hanya menambah partisi kosong di belakang. Isi partisi lama tidak
  diacak ulang. Pada kelipatan (3 menjadi 6), tiap key yang tadinya di partisi `p` sekarang di `p`
  atau `p+3`: kurang lebih separuh key tetap, separuh pindah. Pada penambahan lain (3 menjadi 4)
  polanya tidak teratur dan bisa lebih banyak key yang pindah (cek dengan `/partisi`). Dampak lain: producer yang **sedang jalan** menyimpan metadata
  topik dan baru melihat partisi baru setelah `metadata.max.age.ms` (bawaan 5 menit) atau
  restart. Selama itu ia masih memakai pembagi lama, lalu tiba-tiba berganti. Dampaknya
  tertunda dan sulit diprediksi. Consumer group juga ikut rebalance (7-04).
- **Analogi:** Gudang yang menambah rak baru dan mengubah aturan "nomor rak = nomor barang dibagi
  jumlah rak". Barang lama tetap di rak lama, barang baru dengan nomor yang sama bisa masuk rak
  lain. Analogi ini berhenti di satu titik: Kafka tidak punya fitur memindahkan barang lama
  secara otomatis.
- **Contoh konkret:** Hands-on: delapan key `o1..o8` pada 3 partisi, ditambah menjadi 6, lalu
  dikirim lagi. `o3`, `o7`, dan `o8` pindah, sisanya tidak.
- **Salah kaprah umum:** (1) "Menambah partisi itu aman, tinggal naikkan." Aman untuk kapasitas,
  tidak untuk urutan per key. (2) "Data lama dibagi ulang ke partisi baru." Tidak. (3) "Kalau
  kebanyakan, tinggal dikurangi." Tidak bisa, hanya bisa membuat topik baru. (4) "Efeknya
  langsung terlihat." Producer lama baru menyesuaikan setelah metadata disegarkan.
- **Pendalaman:** [S] Cara aman: pilih jumlah partisi dengan ruang tumbuh sejak awal. Kalau harus
  menambah, buat topik baru lebih besar, jeda producer, kuras consumer sampai lag 0, lalu
  pindahkan. [B] Pola menambah di jam sepi dengan mengosongkan lag lebih dulu supaya event lama
  tidak lagi menunggu diproses.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik `order-events` naik dari 3 ke 6 partisi saat order `o3` baru memiliki
  `CREATED` dan `PAID`. Event `SHIPPED` order itu dikirim sesudahnya. Apa yang bisa salah?
- **Pertanyaan varian:** Rekanmu menaikkan partisi pukul 10:00 dan tes pukul 10:02 tidak
  menunjukkan masalah di aplikasi producer yang sedang jalan. Apakah aman? Kenapa?
- **Kriteria tuntas:** `SHIPPED` bisa masuk partisi baru (pembagi 6) sementara `CREATED` dan
  `PAID` ada di partisi lama, sehingga consumer bisa memproses `SHIPPED` lebih dulu. Varian:
  belum tentu aman, producer lama masih memakai metadata lama sampai disegarkan, jadi masalah
  muncul belakangan dan acak. Rencanakan penambahan sebagai perubahan berisiko.
- **Jawaban keliru yang lazim:** "Kafka memindahkan event lama ke partisi yang benar."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Topik 3 partisi, key `o1..o8`. Dinaikkan ke 6. Berapa key
  yang pindah partisi? Hitung dulu dengan `partisi $k 3` dan `partisi $k 6`.
- **Perintah:**
  ```
  cd ~/labs/spring/7-02
  nyala
  T=latihan-tambah
  kc kafka-topics.sh --create --topic $T --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  for k in 1 2 3 4 5 6 7 8; do echo "o$k:v1"; done | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic $T --reader-property parse.key=true --reader-property key.separator=:
  for k in 1 2 3 4 5 6 7 8; do echo "o$k $(partisi o$k 3 | sed 's/.*partisi=//') $(partisi o$k 6 | sed 's/.*partisi=//')"; done
  kc kafka-topics.sh --alter --topic $T --partitions 6 --bootstrap-server kafka:9092
  for k in 1 2 3 4 5 6 7 8; do echo "o$k:v2"; done | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic $T --reader-property parse.key=true --reader-property key.separator=:
  baca $T 16 | awk -F'\t' '{print $3, $4, $1, $2}' | sort
  kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic $T
  kc kafka-topics.sh --alter --topic $T --partitions 2 --bootstrap-server kafka:9092
  ```
- **Hasil diharapkan:** Tabel hitungan: `o1 1 1`, `o2 2 2`, `o3 2 5`, `o4 0 0`, `o5 0 0`, `o6 2 2`,
  `o7 0 3`, `o8 2 5`. Sesudah `--alter`, `baca` menunjukkan `o3`, `o7`, dan `o8` versi `v2` di
  partisi baru (5, 3, 5) sedangkan `v1`-nya tetap di partisi lama (2, 0, 2). Key lain
  `v1` dan `v2` di partisi yang sama dengan offset naik. Offset akhir per partisi:
  `0:5 1:2 2:6 3:1 4:0 5:2`. Perintah terakhir gagal dengan `InvalidPartitionsException`
  (`currently has 6 partition(s); 2 would not be an increase`).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjukkan dari keluaran `baca` satu key
  yang urutannya patah, dan menjelaskan kenapa `o1` tidak.
