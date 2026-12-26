# K2. Offset, commit, dan `auto.offset.reset` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Ada dua angka berbeda. **Position** adalah offset record berikutnya yang akan dibaca consumer, disimpan
  di memori consumer dan maju tiap `poll()`. **Committed offset** adalah catatan di broker (topik internal
  `__consumer_offsets`, kunci: group, topik, partisi) tentang sampai mana group ini dianggap selesai. Saat
  consumer mulai atau pindah partisi, ia melanjutkan dari committed offset, bukan dari position yang hilang
  bersama prosesnya. Kolom `CURRENT-OFFSET` di `kafka-consumer-groups --describe` adalah committed offset, dan
  `LAG` adalah `LOG-END-OFFSET` dikurangi itu.
- **Mekanisme:** Siapa yang menulis commit menentukan jaminan. **Auto-commit** (`enable.auto.commit=true`): klien meng-commit
  position di dalam `poll()` berikutnya kalau `auto.commit.interval.ms` sudah lewat. Ia tidak tahu apakah
  record dari `poll()` sebelumnya sudah selesai diproses. **Commit oleh Spring** (bawaan lab: klien
  `enable.auto.commit=false`, lihat `ConsumerConfig values` di `app.log`): container meng-commit sesuai `AckMode` (K3).
  Crash di antara "selesai diproses" dan "ter-commit" membuat record dibaca lagi setelah restart: **ganda**.
  Commit lebih dulu lalu crash sebelum selesai: **hilang**. Kafka tidak mengetahui isi proses kamu, jadi
  menggabungkan keduanya tanpa dedup tidak mungkin: pilih at-least-once (ganda mungkin, tidak hilang) dan
  buat consumer idempotent (7-05). `auto.offset.reset` hanya berlaku kalau group **belum punya** committed
  offset (atau offsetnya sudah dihapus retensi): `earliest` mulai dari awal, `latest` dari ujung topik. Kalau
  committed offset ada, setting ini tidak dipakai. Kemajuan group tidak hilang saat consumer mati, karena
  disimpan broker.
- **Analogi:** Pembatas buku dan buku catatan resepsionis. Pembatas (position) ada di tangan pembaca dan
  hilang kalau ia pingsan. Catatan resepsionis (committed offset) bertahan, tetapi hanya sebatas yang pernah
  ditulis. Analogi ini berhenti di satu titik: pembaca bisa menulis catatan sebelum selesai membaca halaman itu,
  dan resepsionis tidak memeriksanya.
- **Contoh konkret:** Topik 1 partisi berisi 20 record. Group `g-o1` selesai: `CURRENT-OFFSET 20`, lag `0`. Group
  baru `g-o2` dengan `latest` membaca 0 record walau topik berisi 20. Restart `g-o1` membaca 0 record
  (tidak membaca ulang). Mati paksa pada record ke-7 dengan auto-commit: tidak ada offset ter-commit, setelah
  restart 20 unik dan 7 ganda.
- **Percobaan tambahan (angka halaman):** topik 30 record, `max.poll.records=10`, mati paksa pada record ke-12:
  auto-commit `total=42 unik=30 ganda=12` (offset ter-commit `-`, karena kurang dari 5 detik); `BATCH` offset
  ter-commit 10, `ganda=2`; `MANUAL_IMMEDIATE` offset 11, `ganda=1`. Group `latest` pada topik berisi 15 record
  lama: `CURRENT-OFFSET 15` langsung, lalu 4 record baru terbaca (offset 19). Menjalankan ulang group itu dengan
  `earliest`: `diproses=0`. Group baru dengan `earliest`: 19.
- **Salah kaprah umum:** (1) "Offset ter-commit artinya record sudah diproses." Artinya "sampai sini dianggap
  selesai", dan kamu yang memutuskan kapan. (2) "Auto-commit itu aman karena sederhana." Ia meng-commit menurut
  jam dan `poll()`, bukan menurut selesainya pemrosesan. (3) "`auto.offset.reset=earliest` membaca ulang tiap
  restart." Hanya untuk group tanpa offset. (4) "Offset itu milik topik." Milik group. (5) "`latest`
  aman untuk lab." Record yang ada sebelum group pertama jalan tidak pernah terbaca.
- **Pendalaman:** [S] `LAG` bukan urusan modul ini (7-08). [S] Retensi dan `offsets.retention.minutes`: offset
  group yang lama tidak aktif bisa dihapus, dan `auto.offset.reset` berlaku lagi. `TODO(verify)`: nilai retensi bawaan. [B] Mengubah offset
  secara manual (`--reset-offsets`) dibahas di 7-06.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Consumer `pembayaran` memakai `ack-mode=BATCH` dengan `max.poll.records=10`, dan mati paksa
  tepat setelah menyelesaikan record ke-12. Berapa `CURRENT-OFFSET` yang kamu harapkan di `--describe`, berapa
  record yang diproses ulang setelah restart, dan kenapa Kafka tidak tahu dua record itu sudah selesai?
- **Pertanyaan varian:** Group `pembayaran` sudah berjalan berbulan-bulan. Tim ingin ia membaca ulang semua event
  dari awal topik dan menyetel `auto.offset.reset=earliest`, lalu restart. Apakah itu cukup, dan apa
  yang kamu lakukan sebagai gantinya?
- **Kriteria tuntas:** `CURRENT-OFFSET` 10: batch pertama (10 record) sudah ter-commit, record ke-11 dan ke-12
  (offset 10 dan 11) belum, jadi dua record itu diproses ulang. Kafka hanya tahu angka yang di-commit, bukan isi
  pekerjaan, dan commit `BATCH` baru ditulis setelah seluruh batch selesai. Varian: tidak cukup, karena
  `auto.offset.reset` hanya berlaku kalau group tanpa committed offset. Pakai group baru atau geser offset
  group (7-06), dan sadari bahwa membaca ulang berarti consumer harus idempotent (7-05).
- **Jawaban keliru yang lazim:** "Kafka menyimpan record sampai dibaca lalu menghapusnya." Record tetap sampai
  retensi, dan group lain bisa membacanya. Atau: "`earliest` membaca ulang tiap restart."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Topik 1 partisi berisi 20 record. Group `g-o1` membacanya sampai habis.
  Berapa `CURRENT-OFFSET`, berapa record yang dibaca saat `g-o1` di-restart, dan berapa yang dibaca group baru
  dengan `auto-offset-reset=latest`? Lalu consumer mati paksa pada record ke-7 dengan auto-commit: berapa
  ganda setelah restart?
- **Perintah:**
  ```
  cd ~/labs/spring/7-04
  buat lab-o 1
  nyala && kirim lab-o 20
  rm -f diproses.txt
  nyala --lab.konsumen=true --lab.topik=lab-o --lab.group=g-o1; sleep 8; grup g-o1; api /konsumen | head -1; mati
  rm -f diproses.txt
  nyala --lab.konsumen=true --lab.topik=lab-o --lab.group=g-o2 --spring.kafka.consumer.auto-offset-reset=latest; sleep 8; api /konsumen | head -1; grup g-o2; mati
  rm -f diproses.txt
  nyala --lab.konsumen=true --lab.topik=lab-o --lab.group=g-o1; sleep 8; api /konsumen | head -1; mati
  kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep consumer_offsets
  sh $A/crash.sh o-auto --spring.kafka.consumer.enable-auto-commit=true
  ```
- **Hasil diharapkan:** Run pertama: `CURRENT-OFFSET 20`, `LAG 0`, `diproses=20`. `g-o2`: `diproses=0` walau topik
  berisi 20, dan offset-nya langsung 20. Restart `g-o1`: `diproses=0`. Daftar topik memuat `__consumer_offsets`.
  `crash.sh`: `diproses=7` sebelum mati, offset ter-commit `-`, lalu `total=27 unik=20 ganda=7` (kurang lebih,
  tergantung kapan `poll()` terjadi). Satu run `crash.sh` kurang lebih 40 detik.
- **Gerbang 2:** Kalau mentee memprediksi ganda `0` untuk auto-commit: tanya kapan klien menulis commit
  (di dalam `poll()` berikutnya) dan apa yang sudah terjadi pada record ke-1 sampai ke-7 saat itu.
