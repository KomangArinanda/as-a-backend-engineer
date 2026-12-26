# Break-it

Hanya di lab (`~/labs/spring/7-05`, Kafka `~/labs/kafka`, PostgreSQL `~/labs/db`, laptop atau VPS). Jalankan skill
`preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil (`uji.sh` sembilan `ok`), `A`,
`kc`, `pe`, dan fungsi dari Persiapan terdefinisi. Jangan beri tahu mentee isi sabotase sebelum ia mendiagnosis.
Skenario 1 berjalan kurang lebih 45 detik, skenario 2 kurang lebih 30 detik.

## Skenario 1: "Satu order tidak pernah dipenuhi dan log bersih"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** seseorang memindahkan pencatatan dedup ke transaksi sendiri "supaya tidak ikut rollback",
  dan satu order gagal di efek bisnisnya.
  ```
  cd ~/labs/spring/7-05
  kosong; buat lab-bo1 1; nyala > /dev/null; kirim lab-bo1 5; mati
  nyala --lab.konsumen=true --lab.topik=lab-bo1 --lab.group=g-bo1 --lab.dedup=terpisah --lab.gagal-order=o-00003 > /dev/null
  sleep 12; hasil; grep -c ' ERROR ' app.log; grup g-bo1 | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5}'
  mati
  ```
  Beri tahu mentee: "Finance bilang order o-00003 tidak pernah dikirim. Dashboard consumer hijau, lag nol, tidak ada
  error. Perubahan terakhir: kode dedup dirapikan." (Pada versi nyata, gagalnya karena stok kosong sesaat.)
- **Gejala:** `fulfillment=4 order_unik=4 dedup=5`, `0` baris `ERROR`, dan `committed: 5 dari 5`. Lima event
  sudah "selesai", empat yang punya efek.
- **Petunjuk 1 (penuntun):** Hitung `fulfillment` dan `processed_event`. Event mana yang ada di satu tabel dan tidak
  di tabel yang lain?
- **Petunjuk 2 (arah):** Baca `PemrosesEvent`, cabang yang dipakai, dan `DedupRepo.catatTerpisah`. Di transaksi mana
  `INSERT` dedup commit, dan apa yang terjadi pada percobaan ulang order itu?
- **Akar masalah:** `catatTerpisah` memakai `REQUIRES_NEW`, jadi catatan dedup commit sebelum efek. Efek gagal dan
  rollback, catatan tetap. Percobaan ulang melihat "sudah pernah" dan lolos, offset maju, event hilang tanpa error.
- **Perbaikan benar:** dedup dan efek dalam satu transaksi (`unique`). Bukan perbaikan: menaikkan jumlah percobaan ulang,
  menambah log, atau me-redrive event sambil membiarkan catatan dedup. Bukti, bagian 1: perbaiki penyebab dan kirim ulang
  order 1 sampai 3 ke topik yang sama dengan `terpisah`:
  ```
  nyala > /dev/null; ganda lab-bo1 3 1; mati
  nyala --lab.konsumen=true --lab.topik=lab-bo1 --lab.group=g-bo1 --lab.dedup=terpisah > /dev/null; sleep 8; hasil; mati
  ```
  `fulfillment=4` tetap: order 3 dilewati sebagai "duplikat" selamanya. Bukti, bagian 2: ulangi dengan `unique` di topik baru.
  ```
  kosong; buat lab-bo1b 1; nyala > /dev/null; kirim lab-bo1b 5; mati
  nyala --lab.konsumen=true --lab.topik=lab-bo1b --lab.group=g-bo1b --lab.dedup=unique --lab.gagal-order=o-00003 > /dev/null; sleep 12; hasil; mati
  nyala > /dev/null; ganda lab-bo1b 3 1; mati
  nyala --lab.konsumen=true --lab.topik=lab-bo1b --lab.group=g-bo1b --lab.dedup=unique > /dev/null; sleep 8; hasil; mati
  ```
  Hasil pertama `fulfillment=4 dedup=4`, setelah perbaikan dan kirim ulang `fulfillment=5 dedup=5`: order 3 akhirnya
  diproses, order 1 dan 2 dilewati.
- **Pemulihan lab:**
  ```
  mati; kosong; rm -f app.log
  for t in bo1 bo1b; do kc kafka-topics.sh --delete --topic lab-$t --bootstrap-server kafka:9092; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-$t; done
  ```
- **Pertanyaan pencegahan:** "Alarm apa yang menangkap ini lebih awal (selisih jumlah baris efek dan baris dedup per jam,
  atau uji yang memaksa efek gagal dan memeriksa dedup kosong), dan apa aturan review untuk kode yang menulis catatan
  dedup di luar transaksi efek?"

## Skenario 2: "Tabel dedup ada, tetapi pelanggan tetap ditagih dua kali"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** sebuah migrasi "merapikan indeks" menghapus `PRIMARY KEY` `processed_event`, dan consumer
  versi lama memeriksa dedup dengan `SELECT` dulu (`cek-dulu`). Producer mengirim tiap order dua kali ke dua partisi.
  ```
  cd ~/labs/spring/7-05
  kosong; buat lab-bo2 3; nyala > /dev/null; ganda lab-bo2 3 2; mati
  pe -c "ALTER TABLE processed_event DROP CONSTRAINT processed_event_pkey"
  nyala --lab.konsumen=true --lab.topik=lab-bo2 --lab.group=g-bo2 --lab.concurrency=3 --lab.dedup=cek-dulu --lab.jeda-ms=2000 > /dev/null
  sleep 14; hasil; mati
  ```
  Beri tahu mentee: "Kami punya tabel dedup dan consumer-nya mengecek sebelum menulis. Tetap saja tiga order muncul dobel
  di fulfillment sejak minggu lalu. Kejadiannya tidak setiap hari."
- **Gejala:** `fulfillment=6 order_unik=3 dedup=6` (kurang lebih: bisa 3 sampai 6 tergantung waktu). Ada pasangan
  `eventId` kembar di `processed_event`.
- **Petunjuk 1 (penuntun):** Lihat `processed_event`: adakah `(consumer_group, event_id)` yang muncul dua kali? Apa yang
  seharusnya menolak baris kedua?
- **Petunjuk 2 (arah):** Jalankan `pe -c '\d processed_event'` dan bandingkan dengan `aset/schema.sql`. Lalu baca urutan
  `sudahAda`, `efek`, `catat` di cabang `cek-dulu`: apa yang terjadi kalau dua transaksi melewati `sudahAda` bersamaan?
- **Akar masalah:** Tanpa `PRIMARY KEY`, tidak ada yang menolak baris kembar. `SELECT` lalu `INSERT` punya celah, dan
  dua salinan di dua partisi masuk lewat celah itu. Penjaganya harus batasan di database.
- **Perbaikan benar:** kembalikan `PRIMARY KEY (consumer_group, event_id)` (setelah membersihkan kembaran) dan pakai
  `catatJikaBaru` sebelum efek. Bukan perbaikan: menambah `synchronized`, memperbesar `jeda`, atau mengurangi
  `concurrency` (balapan tetap terjadi antar pod). Bukti:
  ```
  kosong; pe -c "ALTER TABLE processed_event ADD PRIMARY KEY (consumer_group, event_id)"
  nyala --lab.konsumen=true --lab.topik=lab-bo2 --lab.group=g-bo2b --lab.concurrency=3 --lab.dedup=unique --lab.proses-ms=2000 > /dev/null
  sleep 16; hasil; mati
  ```
  memberi `fulfillment=3 order_unik=3 dedup=3`.
- **Pemulihan lab:**
  ```
  mati; kosong; rm -f app.log
  pe -At -c "SELECT count(*) FROM pg_constraint WHERE conrelid = 'processed_event'::regclass AND contype = 'p'"
  kc kafka-topics.sh --delete --topic lab-bo2 --bootstrap-server kafka:9092
  for g in g-bo2 g-bo2b; do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
  nyala > /dev/null; mati; sh $A/uji.sh | grep -c '^ok'
  ```
  `SELECT` memberi `1`, dan `uji.sh` memberi `9`. Kalau `ADD PRIMARY KEY` gagal, hapus dulu baris kembar (`kosong`).
- **Pertanyaan pencegahan:** "Uji atau pemeriksaan apa yang menjaga `PRIMARY KEY` tetap ada setelah migrasi (uji skema
  di CI, `pg_constraint` di `review.md`), dan kenapa tes dengan satu thread tidak pernah menangkap ini?"
