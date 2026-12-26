# K3. `AckMode`, ack manual, dan `@KafkaListener` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di Spring Kafka, `spring.kafka.listener.ack-mode` memilih kapan container menulis commit.
  `BATCH` (bawaan): setelah semua record dari satu `poll()` selesai. `RECORD`: setelah tiap `@KafkaListener`
  method kembali. `MANUAL` dan `MANUAL_IMMEDIATE`: container menunggu kamu memanggil `Acknowledgment.acknowledge()`.
  `MANUAL` mengumpulkan ack lalu meng-commit di akhir batch, `MANUAL_IMMEDIATE` meng-commit saat `acknowledge()`
  dipanggil. Memilih mode berarti memilih seberapa banyak record yang diproses ulang kalau crash, dan di mana
  kamu menaruh `acknowledge()` menentukan ganda atau hilang.
- **Mekanisme:** Record ganda setelah crash = record yang sudah selesai tetapi belum ter-commit. Di lab
  (`max.poll.records=10`, mati paksa pada record ke-7): `BATCH` 7 ganda, `RECORD` 1, `MANUAL` 7, `MANUAL_IMMEDIATE` 1.
  `RECORD` dan `MANUAL_IMMEDIATE` memanggil broker per record: lebih sedikit ganda, lebih banyak request.
  Letak `acknowledge()` di method: **sesudah** proses = at-least-once (crash di antaranya memberi 1 ganda).
  **Sebelum** proses = at-most-once (crash di antaranya menghilangkan record, di lab 1 record hilang dan
  tidak ada ganda). Parameter `Acknowledgment` hanya diisi pada mode manual. Kalau method menerimanya sebagai
  argumen biasa dan mode bukan manual, container melempar `IllegalStateException: No Acknowledgment available
  as an argument` di setiap record. Karena itu `PemrosesPesanan` memakai `@Header(name = KafkaHeaders.ACKNOWLEDGMENT,
  required = false)` (nilai `null` kalau bukan manual). Kalau listener melempar exception, `DefaultErrorHandler` mengulang
  (bawaan sembilan kali tanpa jeda backoff; tiap percobaan menunggu kurang lebih 500 ms, jadi kurang lebih lima detik
  per record di lab), lalu melewati record. Di lab ini record yang dilewati bukan yang terakhir di partisi, jadi
  offsetnya ikut ter-commit walau kamu tidak memanggil `acknowledge()`. Kalau ia record terakhir, dengan mode manual
  offsetnya tertinggal (lag 1) dan record diproses lagi saat restart; perbaikannya `setCommitRecovered(true)` (7-06 K3). Satu baris `ERROR ... exhausted for
  <topik>-<partisi>@<offset>` mencatatnya. Ini sementara: 7-06 menggantinya dengan backoff dan DLQ.
- **Analogi:** Mencentang daftar tugas. `BATCH` mencentang semua setelah satu tumpukan selesai. `RECORD`
  mencentang tiap tugas. Mencentang sebelum mengerjakan membuat tugas yang gagal tampak selesai. Analogi ini
  berhenti di satu titik: daftar tugas tidak dibaca ulang orang lain, sedangkan centang Kafka menentukan
  dari mana consumer berikutnya mulai.
- **Contoh konkret:** 20 record, mati paksa pada record ke-7 sesudah diproses. `BATCH`: tidak ada offset
  ter-commit, `total=27 unik=20 ganda=7`. `MANUAL_IMMEDIATE`: `CURRENT-OFFSET 6`, `total=21 unik=20 ganda=1`.
  Ack sebelum proses, mati sebelum selesai: `total=19 unik=19`, satu record tidak pernah diproses.
- **Percobaan tambahan (angka halaman):** 30 record, `max.poll.records=10`, mati paksa pada record ke-12:
  `BATCH` offset ter-commit 10, `ganda=2`; `MANUAL_IMMEDIATE` offset 11, `ganda=1`; ack sebelum proses
  (`MANUAL_IMMEDIATE`, `--lab.ack-awal=true --lab.crash-titik=sebelum`): offset 12, `total=29 unik=29`. Ganda pada
  `BATCH` dibatasi batas batch, bukan selalu semua record (pada 20 record, mati di ke-7, belum ada batch yang ter-commit: 7).
- **Salah kaprah umum:** (1) "Ack manual menghilangkan duplikat." Ia hanya mengecilkan jendelanya. (2) "Ack
  di awal lebih aman karena offset maju." Itu menukar ganda dengan hilang. (3) "`@Async` di listener membuat
  consumer cepat." Method kembali sebelum selesai, jadi commit mendahului pekerjaan (hilang). (4) "Kalau
  exception, offset tidak maju." Setelah retry habis ia dilewati. (5) "`MANUAL_IMMEDIATE` selalu lebih baik."
  Satu commit per record membebani broker saat throughput tinggi.
- **Pendalaman:** [S] Di K6 kamu melihat bagaimana mode ack dan berhenti mempengaruhi satu sama lain.
  [B] `Acknowledgment.nack()` dan `ack-mode=TIME`/`COUNT`. `TODO(verify)`: batasan thread untuk `acknowledge()`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu order (bukan yang terakhir di partisinya) selalu melempar exception di listener
  `MANUAL_IMMEDIATE`, tanpa crash proses. Apa yang terjadi pada order itu dan pada order sesudahnya, apa yang
  kamu lihat di log, dan kenapa itu belum berarti order tersebut aman?
- **Pertanyaan varian:** Throughput `pembayaran` 5.000 record per detik dan `MANUAL_IMMEDIATE` membuat broker
  sibuk. Alternatif apa yang kamu pilih, dan apa harganya?
- **Kriteria tuntas:** `DefaultErrorHandler` mengulang order itu (sembilan kali tambahan), lalu melewatinya. Order
  sesudahnya diproses dan offset ikut maju (bukan yang terakhir di partisi), jadi order itu tidak pernah
  diproses dan hanya ada baris `ERROR ... exhausted for <topik>-<partisi>@<offset>`. Perlu DLQ atau penanganan
  gagal yang eksplisit (7-06). Varian: `MANUAL` atau `BATCH` (commit per batch), harganya record ganda sebanyak
  batch yang belum ter-commit, jadi consumer wajib idempotent (7-05).
- **Jawaban keliru yang lazim:** "Pakai `try/catch` supaya ack tetap jalan." Atau: "Exception menghentikan offset."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Lengkapi `TODO(lab)` di `PemrosesPesanan` (satu baris, sesudah proses).
  Lalu mati paksa pada record ke-7 dari 20 (`max.poll.records=10`): berapa record ganda untuk `BATCH`, `RECORD`,
  `MANUAL`, `MANUAL_IMMEDIATE`? Dan berapa yang hilang kalau `acknowledge()` dipanggil sebelum proses?
- **Perintah:** (tiap `crash.sh` kurang lebih 40 detik)
  ```
  cd ~/labs/spring/7-04
  nyala > /dev/null; mati    # kompilasi ulang setelah mengisi TODO(lab)
  for m in BATCH RECORD MANUAL MANUAL_IMMEDIATE; do
    echo "== $m"; sh $A/crash.sh k3-$m --spring.kafka.listener.ack-mode=$m
  done
  echo "== ack sebelum proses"
  sh $A/crash.sh k3-awal --spring.kafka.listener.ack-mode=MANUAL_IMMEDIATE --lab.ack-awal=true --lab.crash-titik=sebelum
  echo "== exception di listener"
  buat lab-g 1; nyala > /dev/null && kirim lab-g 5; rm -f diproses.txt
  nyala --lab.konsumen=true --lab.topik=lab-g --lab.group=g-g --lab.gagal-order=o-00003 --spring.kafka.listener.ack-mode=MANUAL_IMMEDIATE
  sleep 8; api /konsumen | head -2; grep ' ERROR ' app.log | cut -c100-230; grup g-g; mati
  ```
- **Hasil diharapkan:** `ganda=7`, `ganda=1`, `ganda=7`, `ganda=1` untuk keempat mode, dengan offset ter-commit
  `-`, `6`, `-`, `6`. Ack sebelum proses: `total=19 unik=19` (satu hilang, tanpa ganda). Exception: `diproses=4`,
  `durasi_ms` kurang lebih 5000, satu baris `Backoff ... exhausted for lab-g-0@2`, dan `CURRENT-OFFSET 5` (record
  ketiga dilewati dan, karena bukan yang terakhir, ter-commit).  Angka waktu bisa berbeda.
- **Gerbang 2:** Kalau mentee menyimpulkan "ack di awal aman karena tidak ada ganda": minta ia menghitung
  `unik` dan menjelaskan ke mana record ketujuh pergi.
