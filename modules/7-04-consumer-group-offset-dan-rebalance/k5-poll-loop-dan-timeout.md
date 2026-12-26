# K5. Poll loop, `max.poll.interval.ms`, dan `session.timeout.ms` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Consumer hidup dari satu loop: `poll()` mengambil sampai `max.poll.records` record, kamu memprosesnya,
  lalu `poll()` lagi. Ada dua jam yang bisa mengeluarkan consumer dari group. **`session.timeout.ms`** diawasi lewat
  heartbeat dari thread terpisah (tiap `heartbeat.interval.ms`): proses beku, mati, atau putus jaringan
  berhenti mengirim heartbeat. **`max.poll.interval.ms`** mengawasi loop: kalau jarak antar `poll()` lebih dari
  batas itu, consumer dianggap macet walau heartbeat jalan. Pemrosesan yang lambat memukul jam kedua, bukan
  yang pertama. Nilai bawaan klien referensi (lihat `ConsumerConfig values`): sesi 45 detik, heartbeat 3 detik,
  `max.poll.interval.ms` 300000 (lima menit), `max.poll.records` 500.
- **Mekanisme:** Aturan praktis: `max.poll.records` x waktu terburuk per record harus jauh di bawah
  `max.poll.interval.ms`. Kalau terlampaui: klien mencatat `consumer poll timeout has expired`, mengirim
  `LeaveGroup`, partisi `lost` (K4), lalu `poll()` berikutnya bergabung lagi dan mendapat partisi yang sama.
  Commit batch yang baru selesai ditolak (anggota sudah keluar), jadi batch yang sama dibaca ulang. Siklus ini
  bisa tidak pernah selesai (livelock): di lab, 5 record x 2 detik melawan batas 6 detik berputar di 5 record
  pertama, 22 pemrosesan dalam 45 detik tetapi hanya 5 record unik, tanpa error aplikasi dan tanpa commit.
  Tiga perbaikan: kecilkan `max.poll.records` (di lab 2 record x 2 detik = 4 detik, selesai semua, tanpa ganda),
  percepat pemrosesan (atau batasi dengan timeout), atau naikkan `max.poll.interval.ms`. Menaikkannya saja menunda
  deteksi consumer macet. `session.timeout.ms` dipilih sebagai kompromi: pendek mendeteksi crash cepat tetapi mudah
  memicu rebalance saat jeda GC atau jaringan, panjang membuat partisi mati lama tak terproses. Di lab, instance
  B dibekukan (`kill -STOP`): A baru mendapat partisi B kurang lebih 5 sampai 7 detik kemudian (sesi 6 detik). Saat B
  dibangunkan (`kill -CONT`) ia mencatat `partitions lost`, lalu bergabung lagi. Dibatasi broker:
  `group.min.session.timeout.ms` (`TODO(verify)`: bawaan 6000 ms).
- **Analogi:** Satpam yang harus lapor ke pos tiap beberapa menit (heartbeat) dan harus kembali ke pos
  membawa laporan tiap putaran (poll). Satpam yang pingsan berhenti lapor. Satpam yang terlalu lama mengisi
  formulir tetap lapor, tetapi tidak kembali ke pos. Analogi ini berhenti di satu titik: pos tidak menahan
  formulir yang setengah jadi, jadi seluruh putaran diulang.
- **Contoh konkret:** `max.poll.interval.ms=6000`, 2000 ms per record. `max.poll.records=5`: log
  `consumer poll timeout has expired` tiap kurang lebih 10 detik, `unik=5`. `max.poll.records=2`: 12 record
  selesai, `CURRENT-OFFSET 12`.
- **Percobaan tambahan (angka halaman):** 8 record di satu partisi, 2500 ms per record, `max.poll.interval.ms=8000`:
  `max.poll.records=4` selama 50 detik `total=19 unik=4 ganda=4`, tanpa commit, `poll timeout` tiap kurang lebih 10 detik,
  log `INFO ... Failing OffsetCommit request since the consumer is not part of an active group` dan
  `Found no committed offset`, nol baris `ERROR`; `max.poll.records=2`: `total=8 unik=8 ganda=0`, `committed: 8 dari 8`.
- **Salah kaprah umum:** (1) "Heartbeat berjalan, jadi consumer aman." Heartbeat tidak melihat loop. (2) "Naikkan
  `max.poll.interval.ms` ke satu jam." Consumer yang benar-benar macet baru terdeteksi sejam kemudian. (3)
  "`session.timeout.ms` kecil membuat deteksi cepat tanpa harga." Jeda GC memicu rebalance. (4) "Tidak ada
  error berarti sehat." Livelock tidak melempar exception di aplikasi. (5) "Pemrosesan lambat bisa diatasi
  dengan menambah thread di dalam listener." Itu memutus commit dari selesainya kerja (K3).
- **Pendalaman:** [S] `max.poll.records` juga mengatur ukuran batch untuk `BATCH` ack. [B] `pause()` dan
  `resume()` pada container supaya `poll()` tetap jalan saat beban sementara dihentikan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Consumer `pembayaran` mengambil 50 record per batch dan tiap record memanggil gateway kurang lebih
  4 detik. `max.poll.interval.ms` bawaan (5 menit). Apakah aman? Lalu gateway melambat jadi 8 detik per record:
  hitung, apa yang berubah, dan apa yang kamu lihat di log?
- **Pertanyaan varian:** Kenapa heartbeat yang masih jalan tidak mencegah consumer ini dikeluarkan, dan kapan
  `session.timeout.ms` yang berperan?
- **Kriteria tuntas:** 50 x 4 = 200 detik, di bawah 300 detik, aman tetapi mepet. Pada 8 detik per record: 50 x 8 =
  400 detik, melebihi batas, jadi consumer keluar (`consumer poll timeout has expired`), commit gagal (`Failing
  OffsetCommit request ...`), partisi `lost`, batch yang sama dibaca ulang (ganda, lag tetap), tanpa `ERROR`.
  Perbaikan: kecilkan `max.poll.records`, percepat atau beri timeout pada gateway. Varian: heartbeat tidak melihat loop
  `poll()`, sedangkan `session.timeout.ms` berperan saat proses beku, mati, atau jaringan putus (tidak ada heartbeat).
- **Jawaban keliru yang lazim:** "Naikkan `session.timeout.ms`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `max.poll.interval.ms=6000`, 12 record di satu partisi, 2000 ms per
  record. Berapa record unik yang selesai dalam 45 detik untuk `max.poll.records` 5 dan 2? Lalu satu dari dua
  consumer dibekukan: berapa detik sampai yang lain mengambil partisinya (`session.timeout.ms=6000`)?
- **Perintah:** (bagian pertama kurang lebih 100 detik)
  ```
  cd ~/labs/spring/7-04
  P=--spring.kafka.consumer.properties
  buat lab-pl 1; nyala > /dev/null && kirim lab-pl 12
  for mp in 5 2; do
    mati; rm -f diproses.txt
    nyala --lab.konsumen=true --lab.topik=lab-pl --lab.group=g-pl$mp --lab.proses-ms=2000 --spring.kafka.consumer.max-poll-records=$mp $P.max.poll.interval.ms=6000 > /dev/null
    sleep 45; echo "== max.poll.records=$mp"; hitung
    grep -E 'poll timeout|partitions (lost|revoked|assigned)' app.log | sed -E 's/^[^T]*T([0-9:.]{12})[^ ]* +[A-Z]+ [0-9]+ --- .*\] [^ ]+ +: /\1 /' | cut -c1-90 | head -6
    grup g-pl$mp | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5}'
  done
  mati
  S="$P.session.timeout.ms=6000 $P.heartbeat.interval.ms=2000"
  buat lab-st 4
  nyala --lab.konsumen=true --lab.topik=lab-st --lab.group=g-st $S > /dev/null; sleep 5
  lagi --lab.konsumen=true --lab.topik=lab-st --lab.group=g-st $S; sleep 10
  date +%T; kill -STOP $APP2; sleep 14
  grep -E 'partitions (revoked|assigned)' app.log | sed -E 's/^[^T]*T([0-9:.]{12})[^ ]* +[A-Z]+ [0-9]+ --- .*\] [^ ]+ +: /\1 /' | tail -2
  kill -CONT $APP2; sleep 8
  grep -E 'partitions (lost|assigned)' app2.log | sed -E 's/^[^T]*T([0-9:.]{12})[^ ]* +[A-Z]+ [0-9]+ --- .*\] [^ ]+ +: /\1 /' | tail -2
  mati2; mati
  ```
- **Hasil diharapkan:** `max.poll.records=5`: `total` kurang lebih 22 tetapi `unik=5`, baris `consumer poll timeout has
  expired` lalu `partitions lost`, `revoked`, `assigned` berulang tiap kurang lebih 10 detik, dan `committed: -`
  (tidak ada). `max.poll.records=2`: `total=12 unik=12 ganda=0`, `committed: 12 dari 12`. Pembekuan:
  `revoked` lalu `assigned [0,1,2,3]` di A kurang lebih 5 sampai 7 detik setelah `date`, dan B mencatat `partitions
  lost` setelah dibangunkan. Jam di log mengikuti zona waktu mesin.
- **Gerbang 2:** Kalau mentee berkata "total 22 berarti hampir selesai": minta ia menghitung `unik`, lalu
  menjelaskan kenapa tidak ada `ERROR` di aplikasi.
