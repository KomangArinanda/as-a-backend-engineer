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
- **Bukti uji:** skew = partisi terbesar dibagi rata-rata: `order` 1,03; `customer` 2,31;
  `customer-bucket` 1,13; `null` kurang lebih 1,16. Kasus nilai pengganti: 5.000 event, 40% berkey
  `GUEST`: partisi terbesar 3.150 (63%, skew 1,89); dengan key `orderId` untuk guest: 1.757 (35%).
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
- **Pertanyaan varian:** Satu partisi menampung 60% record dari topik 3 partisi (key `customerId`,
  satu pelanggan besar). Tim menaikkan partisi ke 12 untuk "membagi beban". Apa yang kamu perkirakan
  terjadi pada partisi panas itu, dan apa yang kamu lakukan sebagai gantinya?
- **Kriteria tuntas:** Menyebut unit urutan masing-masing layanan, bahwa satu key tidak cukup
  untuk dua unit sekaligus, dan memilih (mis. `orderId` dengan topik terpisah untuk loyalty, atau
  satu key dengan konsekuensi jelas). Varian: key yang sama tetap satu partisi, jadi partisi panas
  tetap kurang lebih sama besar (uji: 12 partisi, `customerId`: 3.175 dari 5.000 = 63% di satu
  partisi, sebelumnya 77% pada 3 partisi) dan partisi lain hanya mengecil; solusinya ubah key
  (bucket, atau key berbeda untuk kelompok besar) dan terima harga urutannya.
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
