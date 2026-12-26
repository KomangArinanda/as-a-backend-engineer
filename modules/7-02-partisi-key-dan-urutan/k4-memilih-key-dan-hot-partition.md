# K4. Memilih key dan hot partition [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Key menjawab dua pertanyaan sekaligus: **urutan apa yang harus terjaga** (semua
  record sekelompok masuk satu partisi) dan **seberapa merata beban** (kelompok yang terlalu
  besar membuat satu partisi jadi hot partition). Tidak ada key yang selalu benar: pilih
  berdasarkan unit urutan yang dibutuhkan, lalu ukur sebarannya.
- **Mekanisme:** Tiga pilihan untuk checkout. `orderId`: urutan per order terjaga, sebaran
  rata karena jumlah order sangat banyak. `customerId`: urutan per pelanggan terjaga, tetapi
  pelanggan besar (reseller, akun tamu) membuat satu partisi menampung porsi besar. `null`:
  sebaran paling rata, tetapi tanpa jaminan urutan. Beban sebuah partisi adalah jumlah record
  **dan** ukuran kerjanya. **Skew** (kemiringan) terlihat dari perbandingan partisi terbesar
  dengan rata-rata. Hot partition membatasi throughput: consumer yang memegangnya jadi
  bottleneck, sementara consumer lain menganggur (K5). Mitigasi untuk key yang wajib per
  pelanggan: key diberi bucket (`customerId#n`), dengan harga urutan per pelanggan hanya terjaga
  per bucket. Jangan memilih key dari sifat yang hampir konstan (jenis event, nama service,
  `true/false`): semua record jatuh ke satu partisi.
- **Analogi:** Memilih kasir untuk pelanggan berdasarkan huruf awal nama: kalau separuh pelanggan
  bernama depan sama, satu kasir kewalahan. Analogi ini berhenti di satu titik: di Kafka kasir
  tidak bisa dibagi dua tanpa mengubah aturan pemilihannya.
- **Contoh konkret:** Hands-on: 5.000 event, 60% di antaranya milik satu pelanggan (`c-001`),
  dikirim dengan empat strategi, dan sebaran per partisi dihitung.
- **Salah kaprah umum:** (1) "Key harus yang paling bermakna bisnis." Harus yang unit urutannya
  tepat dan sebarannya cukup. (2) "Kalau key-nya UUID, pasti merata." Merata, tetapi urutan per
  order hilang kalau UUID dibuat per event, bukan per order. (3) "Hot partition diselesaikan
  dengan menambah partisi." Key yang sama tetap satu partisi. (4) "Hash pasti merata." Untuk
  sedikit key, sebaran bisa miring karena kebetulan (K3).
- **Pendalaman:** [S] Ukur sebaran sebelum rilis dari data nyata, bukan data uji seragam.
  [B] Custom partitioner untuk key panas yang dikenal. Konsekuensinya urutan dan kompatibilitas
  antar-producer (K1).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Layanan stok butuh semua event satu order berurutan. Layanan loyalty butuh
  event satu pelanggan berurutan. Kamu hanya boleh satu key per topik. Apa yang kamu pilih dan apa
  yang kamu korbankan?
- **Pertanyaan varian:** Dashboard menunjukkan satu partisi menampung 80% record, padahal
  key-nya `orderId`. Apa tiga hal yang kamu periksa, dan apakah menambah partisi membantu?
- **Kriteria tuntas:** Menyebut unit urutan masing-masing layanan, bahwa satu key tidak cukup
  untuk dua unit sekaligus, dan memilih (mis. `orderId` dengan topik terpisah untuk loyalty, atau
  satu key dengan konsekuensi jelas). Varian: periksa apakah key benar-benar `orderId` (bukan
  nilai konstan atau `null` yang tercatat), apakah ada order yang menghasilkan banyak sekali event,
  dan kebetulan hash; menambah partisi tidak memecah satu key.
- **Jawaban keliru yang lazim:** "Pakai customerId karena lebih bisnis."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 5.000 event, 60% milik `c-001`. Partisi terbesar dengan key
  `orderId`, `customerId`, dan `customerId#bucket` kira-kira berapa persen?
- **Perintah:** (dengan `KunciPemilih` lengkap, lihat lab)
  ```
  cd ~/labs/spring/7-02
  nyala
  for s in order customer customer-bucket null; do
    kc kafka-topics.sh --create --topic latihan-$s --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null
    api "/kirim?topik=latihan-$s&strategi=$s" -X POST | grep -v '^$'
  done
  kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic latihan-customer
  ```
- **Hasil diharapkan:** `order`: kurang lebih `1686/1710/1604` (terbesar sekitar 34%). `customer`:
  kurang lebih `550/3850/600` (terbesar sekitar 77%: seluruh 3.000 order `c-001` ditambah beberapa
  pelanggan lain). `customer-bucket`: kurang lebih `1625/1886/1489` (terbesar sekitar 38%).
  `null`: kurang lebih rata dan **berbeda tiap run**. Angka untuk key tetap sama tiap run.
  `get-offsets` mencocokkan respons `/kirim` (`latihan-customer:1:3850` kurang lebih).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia mengubah jumlah bucket (mis. 8, lalu 64),
  mengukur ulang, menjelaskan hasilnya, dan urutan apa yang hilang dengan bucket.
