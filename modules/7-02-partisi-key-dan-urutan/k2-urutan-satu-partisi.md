# K2. Urutan hanya di dalam satu partisi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kafka menjamin urutan record **hanya di dalam satu partisi**: record yang ditulis lebih
  dulu punya offset lebih kecil dan dibaca lebih dulu. Antar-partisi tidak ada urutan sama sekali.
  Jadi urutan event satu order hanya terjaga kalau semua event order itu masuk partisi yang sama,
  dan caranya adalah key yang sama (K1).
- **Mekanisme:** Consumer yang membaca topik 3 partisi mengambil record dari tiap partisi dalam
  batch sendiri-sendiri, lalu menyerahkannya ke aplikasi. Urutan gabungannya tidak terkait urutan
  kirim. Record tanpa key (`null`) dipilihkan partisi oleh producer: bawaan modern menaruh satu
  batch ke satu partisi, lalu pindah ke partisi lain untuk batch berikutnya (sticky). Hasilnya
  record tersebar merata kurang lebih, tetapi event satu order bisa berada di partisi berbeda.
  TODO(verify): rincian sticky dan adaptive partitioning di versi referensi. Jaminan urutan juga
  butuh producer yang tidak mengacak urutan saat retry (7-03) dan satu consumer per partisi
  (7-04). Modul ini hanya soal sisi partisi.
  Key juga **kontrak antar producer**: kalau satu layanan menulis `PAID` dengan key `customerId`
  sementara checkout memakai `orderId`, event satu order terpecah walau semua orang "memakai
  key". Uji nyata: 1.000 order, `CREATED` dan `SHIPPED` berkey `orderId`, `PAID` berkey
  `customerId`: `order_di_lebih_dari_satu_partisi=684` (tetap sama tiap run karena key tetap).
  Offset di partisi berbeda tidak bisa dibandingkan, jadi `PAID` offset 324 tidak "lebih baru"
  dari `CREATED` offset 4 di partisi lain.
- **Analogi:** Antrean di tiga loket bank: di satu loket urutannya jelas, tetapi nomor 7 di loket B
  bisa dilayani sebelum nomor 3 di loket A. Analogi ini berhenti di satu titik: di Kafka
  "loket" dipilih dari label (key), bukan dari panjang antrean.
- **Contoh konkret:** Hands-on: 1.000 order, masing-masing tiga event (`CREATED`, `PAID`,
  `SHIPPED`) dikirim berturut-turut. Dengan key `orderId`, tiap order di satu partisi. Tanpa key,
  sebagian besar order tersebar di lebih dari satu partisi.
- **Salah kaprah umum:** (1) "Event dikirim berurutan berarti dibaca berurutan." Hanya kalau satu
  partisi. (2) "Tanpa key, Kafka tetap menjaga urutan." Tidak, dan pelanggarannya tidak selalu
  muncul di tes kecil. (3) "Cukup satu partisi supaya aman." Aman untuk urutan, tetapi
  menutup paralelisme (K5). (4) "Satu order pasti satu partisi." Hanya dengan key yang tepat.
- **Pendalaman:** [S] Kalau urutan lintas-order dibutuhkan, itu bukan soal Kafka: pakai satu partisi
  atau rancang consumer yang tahan tidak berurutan (versi event, state machine). [B] Event time
  vs offset: urutan offset bukan urutan waktu kejadian.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Event `CREATED`, `PAID`, `SHIPPED` order `o1` dikirim tanpa key ke topik 3
  partisi. Consumer bisa membaca `SHIPPED` sebelum `CREATED`? Kenapa?
- **Pertanyaan varian:** Tim bilang "kami pakai key `orderId`, jadi semua event di seluruh topik
  terbaca urut waktu." Apa yang salah, dan di bagian mana urutannya benar-benar dijamin?
- **Kriteria tuntas:** Bisa, karena tiap event bisa masuk partisi berbeda dan tidak ada urutan
  antar-partisi. Varian: jaminan hanya per partisi, sehingga hanya event dengan key yang sama
  (order yang sama) yang urut. Urutan antar-order tidak dijamin.
- **Jawaban keliru yang lazim:** "Urutan dijamin karena topiknya sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 1.000 order dikirim tiga putaran (semua `CREATED`, lalu semua
  `PAID`, lalu semua `SHIPPED`). Dengan key `orderId`, berapa order yang event-nya terpecah di
  lebih dari satu partisi? Dan tanpa key?
- **Perintah:**
  ```
  cd ~/labs/spring/7-02
  nyala
  for s in order null; do
    kc kafka-topics.sh --create --topic latihan-urut-$s --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
    api "/urut?topik=latihan-urut-$s&strategi=$s" -X POST
    kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic latihan-urut-$s
    baca latihan-urut-$s 3000 | sh $A/cek-urut.sh
  done
  baca latihan-urut-order 3000 | grep '"orderId":"o-00007"'
  ```
- **Hasil diharapkan:** Untuk `order`: tiga angka offset yang jumlahnya `3000` (kurang lebih
  `972`, `987`, `1041`), lalu `record=3000 order_terbaca_mundur=0 order_di_lebih_dari_satu_partisi=0`,
  dan tiga baris `o-00007` di partisi yang sama dengan offset naik (`CREATED`, `PAID`, `SHIPPED`;
  offsetnya tidak berurutan rapat karena order lain ikut masuk). Untuk `null`: offset timpang dan
  berbeda tiap run, dan `order_di_lebih_dari_satu_partisi` bernilai ratusan sampai `1000` (dalam
  uji: `318` sampai `1000`, tidak pernah `0`). Nilai `order_terbaca_mundur` untuk `null` tidak
  stabil, di antara `0` dan `1000`, **tergantung partisi mana yang dibaca consumer lebih dulu**.
  Karena itu bukti yang pasti adalah `order_di_lebih_dari_satu_partisi`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `order_terbaca_mundur`
  untuk `null` kadang `0` padahal urutannya tetap tidak dijamin.
