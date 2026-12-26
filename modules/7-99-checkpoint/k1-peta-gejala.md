# K1. Dari gejala ke bukti ke modul: peta kerja insiden event-driven [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di insiden nyata kamu diberi gejala dari tim yang melihat satu sisi, bukan nama bug. Pada sistem event-driven
  gejala hampir selalu muncul **jauh dari penyebabnya**: duplikat terlihat di tabel hilir, penyebabnya di consumer atau
  producer. Keterampilan yang diuji: sebelum mengubah apa pun, (1) klasifikasikan kerugiannya, (2) kumpulkan **satu bukti
  yang membedakan** hipotesis yang mirip, dari sistem yang berjalan, (3) tunjuk modul yang menjelaskan mekanismenya.
- **Mekanisme:** Empat kelas kerugian, urut menurut sifatnya. **Hilang** (event atau efek tidak ada dan tidak ada jejak:
  tidak bisa dipulihkan, tiap deploy menambah korban). **Menyumbat** (consumer berhenti maju: data aman di topik tetapi
  ada tenggat, yaitu retensi). **Ganda** (efek terjadi dua kali: bisa dikoreksi, tetapi uang atau stok sudah salah).
  **Salah urut atau buta** (benar secara jumlah tetapi urutan patah, atau kamu tidak tahu apa yang terjadi). Untuk tiap
  gejala tulis satu kalimat hipotesis yang bisa salah, lalu cari bukti yang **hanya benar bila hipotesis itu benar**.
  Lag 0 bukan bukti sehat: ia hanya berarti offset ter-commit menyusul ujung log. Bukti yang bagus berasal dari dua sisi
  yang harus cocok: jumlah di tabel `orders`, jumlah offset di topik (`kafka-get-offsets`), dan jumlah efek di hilir.
- **Analogi:** Dokter jaga yang menerima lima pasien dengan keluhan berbeda. Ia menilai mana yang kehilangan darah (tidak
  bisa pulih), mana yang sesak (ada tenggat), dan mana yang hanya nyeri, lalu memesan satu pemeriksaan yang membedakan
  diagnosis. Analogi ini berhenti di satu titik: di sistem event, "darah" yang hilang sering tidak meninggalkan luka di
  log, jadi buktinya harus dicari dengan menghitung dari dua sisi.
- **Contoh konkret:** "Order tidak dipenuhi, tanpa error, lag 0." Hipotesis A: ack sebelum proses (7-04 K3, 7-05 K3).
  Hipotesis B: event tidak pernah terbit (7-09 K1). Bukti pembeda: bandingkan `count(orders)` dengan jumlah offset topik.
  Offset sama dengan jumlah order berarti event terbit dan A yang tersisa. Offset lebih kecil berarti B.
- **Salah kaprah umum:** (1) "Tidak ada error di log berarti tidak ada masalah." Ack sebelum proses dan blocking retry
  tanpa DLQ sama-sama sunyi. (2) "Lag 0 berarti semua order diproses." Lag mengukur offset, bukan efek. (3) "Satu gejala
  satu penyebab." Perbaikan pertama sering membuka gejala berikutnya: setelah ack dibetulkan, racun mulai menyumbat.
  (4) "Perbaiki yang paling mudah dulu." Urutkan menurut kerugian yang tidak bisa dipulihkan.
- **Pendalaman:** [S] Tiap bukti di bawah bisa dijadikan skrip yang dijalankan sesudah tiap rilis (smoke event-driven).
  [B] Chaos sederhana: matikan consumer atau broker di tengah beban dan hitung dua sisi.

### Peta gejala ke bukti ke modul

| Gejala | Kelas | Hipotesis pertama | Bukti yang membedakan | Modul |
|---|---|---|---|---|
| Efek ganda di tabel hilir | ganda | tanpa dedup, dedup di luar transaksi, event terbit dua kali | `GROUP BY order_id HAVING count(*) > 1`; `processed_event` kosong; dua record satu `eventId` di topik | 7-05, 7-09 K3 |
| Order tidak dipenuhi, tanpa error, lag 0 | hilang | ack sebelum commit; atau event tak pernah terbit | `count(orders)` lawan offset topik lawan efek; urutan `acknowledge()` dan proses; mati paksa lalu hitung | 7-04 K3, 7-05 K3, 7-09 K1 |
| Event untuk order yang tidak ada | hilang (bohong) | kirim ke Kafka di dalam transaksi sebelum commit | order ada di topik, tidak ada di tabel; coba `gagal=true` | 7-09 K1, K2 |
| Satu partisi lag naik, log sunyi | menyumbat | record gagal diulang tanpa batas, tanpa DLQ | `--describe` per partisi; baca record di offset macet; `CURRENT-OFFSET` diam | 7-06 K1, 7-03 K5, 7-08 K2 |
| Event satu order tidak berurutan | salah urut | key bukan agregat, atau partisi bertambah | tiap record order itu: partisi dan key (`print.partition`, `print.key`) | 7-02 K1, K2, K3 |
| Event bisa hilang saat broker gagal | hilang (durabilitas) | `acks` rendah, idempotence mati | blok `ProducerConfig` di log startup | 7-03 K1, K2 |
| Masalah diketahui dari pelanggan | buta | tanpa metrik dan alert lag | `/actuator/metrics` tidak memuat metrik consumer | 7-08 K3, K4 |
| Consumer berhenti sesudah deploy atau beban | menyumbat | rebalance berulang, `max.poll.interval.ms` terlampaui | log `rebalance` dan `member ... left`; waktu proses lawan batas | 7-04 K4, K5 |
| Konfirmasi tidak datang sejak deploy, log bersih, lag semua partisi naik | menyumbat (consumer tidak jalan) | `--describe --state`: `Empty` dan `#MEMBERS` 0; log tanpa `partitions assigned`; jumlah offset topik lawan efek | 7-04 K1, 7-08 K2 |
| Test hijau, produksi rusak | buta | tes memalsukan broker atau database | apa yang nyata di tes itu; mutasi manual | 7-07 K1, K6 |

Tiga baris terakhir tidak ada di lab checkpoint. Catatan: pada group `Empty`, `--describe` hanya menampilkan partisi yang pernah di-commit, jadi jumlah lag bisa kurang dari backlog (percobaan: 7 order, 3 efek, lag terlihat 3, backlog sebenarnya 4). Hitung backlog dari `kafka-get-offsets` dikurangi efek. Contoh penyebab group `Empty` padahal aplikasi hidup: `spring.kafka.listener.auto-startup=false` (tanpa exception, tanpa `ERROR`). Peta ini sengaja tidak lengkap: tambahkan barismu sendiri di `PETA.md`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tiga laporan masuk bersamaan: (a) beberapa order tidak dipenuhi sesudah deploy, tanpa error satu pun, (b)
  satu partisi lag naik sejak pagi dan log sunyi, (c) beberapa order tercatat dua kali setelah operasi mengulang
  pembacaan topik. Urutan mana yang kamu kerjakan, dan apa bukti pertama untuk masing-masing?
- **Pertanyaan varian:** Semua partisi menunjukkan lag 0, tetapi pelanggan melaporkan order tidak dipenuhi. Kenapa lag 0
  tidak membuktikan consumer sehat, dan dua bukti lain apa yang kamu minta?
- **Kriteria tuntas:** Urutan dengan alasan kerugian: (a) dulu karena hilang tanpa jejak dan bertambah tiap deploy,
  (b) berikutnya karena menyumbat dan punya tenggat retensi, (c) terakhir karena ganda masih bisa dikoreksi (tetapi
  uang ganda boleh dinaikkan bila terbukti besar, asal beralasan). Bukti: (a) `count(orders)` lawan offset topik lawan
  efek, lalu mati paksa di tengah proses. (b) `--describe` per partisi, baca record di offset macet. (c) `GROUP BY
  order_id` dan isi `processed_event`. Varian: lag memakai offset ter-commit; ack sebelum proses membuat offset maju
  walau efek tidak terjadi. Bukti lain: hitung efek di hilir lawan jumlah record, dan mati paksa lalu lihat apakah record
  diproses ulang.
- **Jawaban keliru yang lazim:** "Restart consumer dulu." Ia menambah korban pada kasus ack sebelum proses.

## Hands-on
Latihan mengumpulkan tiga bukti dari aplikasi awal yang sedang jalan, belum mendiagnosis apa pun. Aplikasi awal sudah
dinyalakan dari `siapkan.sh` (lihat `index.md`); `ulang` mengosongkan keadaan.
- **Prediksi (pertanyaan ke mentee):** Tiga order normal masuk. Berapa isi `/ringkas`, dan apa kolom `LAG` per partisi
  di `kafka-consumer-groups`? Dari mana kamu tahu konfigurasi producer tanpa membuka kode?
- **Perintah:**
  ```
  . $A/bantu.sh
  ulang; nyala
  for i in 1 2 3; do api "/pesan?id=k-$i" -X POST; done
  sleep 4
  api /ringkas
  lag
  grep -E '[[:space:]](acks|enable.idempotence) =' app.log | sort -u
  kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic lab-cp-orders
  mati
  ```
  Buka juga Kafka UI di `http://localhost:58085`: Topics, `lab-cp-orders`, tab Consumers: angka harus sama dengan CLI.
- **Hasil diharapkan:** Tiga baris `ok id=k-n`. `/ringkas`: `orders=3 ... fulfillment=3 order_unik=3 dedup=0`. `lag`: tiga
  baris untuk `g-cp` dengan `LAG` `0` (partisi tanpa record menampilkan `-`). Dua baris config `acks = ...` dan
  `enable.idempotence = ...` dari log startup. `kafka-get-offsets`: tiga angka yang jumlahnya `3`. Distribusi per partisi
  bisa berbeda. Catat nilai `acks` dan `enable.idempotence` yang kamu lihat: kamu akan memakainya lagi di lab.
- **Gerbang 2:** Kalau mentee berkata "semuanya sehat karena lag 0 dan ringkasnya cocok": minta ia menyebut apa yang
  **belum** diuji oleh tiga order normal (mati paksa, duplikat, data rusak, urutan, `gagal=true`).
