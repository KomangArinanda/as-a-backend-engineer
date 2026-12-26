# K3. Metrik Kafka lewat Micrometer dan Actuator [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Aplikasi Spring yang punya Actuator dan klien Kafka otomatis mengekspor metrik klien Kafka
  lewat **Micrometer** (counter, timer, `MeterRegistry`, dan kardinalitas tag: 6-04 K5). Kamu bisa membacanya di `/actuator/metrics`, atau nanti di-scrape Prometheus. Metrik ini
  datang dari **dalam aplikasi**, jadi ia menjawab pertanyaan berbeda dari CLI: bukan "berapa
  committed lag group ini" tetapi "apa yang dirasakan consumer ini sekarang".
- **Mekanisme:** Spring Boot memasang pengamat metrik pada `ConsumerFactory` dan `ProducerFactory` bila ada
  `MeterRegistry`. Metrik klien Kafka diberi nama `kafka.consumer.*` dan `kafka.producer.*`. Spring Kafka
  menambah `spring.kafka.listener` (timer lama proses satu record) dan `spring.kafka.template` (timer
  kirim). Seperti di 6-04 K1, Actuator hanya mengekspos `health` lewat HTTP kalau tidak diatur, jadi kamu menambah
  `management.endpoints.web.exposure.include=health,metrics`. `GET /actuator/metrics` mendaftar nama,
  `GET /actuator/metrics/<nama>` memberi nilai dan tag yang tersedia, dan `?tag=partition:0` menyaring.
  Empat metrik yang dipakai di lab ini: `kafka.consumer.fetch.manager.records.lag.max` (lag terbesar),
  `kafka.consumer.last.poll.seconds.ago` (detik sejak consumer terakhir `poll`: kalau naik terus, consumer
  macet, 7-04 membahas penyebabnya), `kafka.consumer.fetch.manager.records.consumed.total` (jumlah
  record terbaca), dan `spring.kafka.listener` (jumlah dan lama pemrosesan). Hati-hati dengan tiga sifat
  `records.lag.max`: (1) ia dihitung dari posisi baca consumer (current position), **bukan** offset commit,
  jadi bisa berbeda dari CLI. (2) ia **maksimum dalam jendela waktu** (bawaan 30 detik), jadi bertahan di
  nilai puncak kurang lebih satu menit setelah lag habis, lalu `NaN` saat consumer diam, lalu hilang.
  (3) meter per partisi (`tag partition`) baru muncul sampai kurang lebih satu menit setelah consumer
  mulai membaca. Metrik hanya ada selama aplikasi hidup: consumer mati, metrik mati.
- **Analogi:** Speedometer mobil dan catatan pos tol. Speedometer (metrik aplikasi) menunjukkan keadaan
  mobil saat ini, tetapi hanya selama mobil menyala. Pos tol (broker) mencatat berapa mobil lewat, dan
  catatannya tetap ada walau satu mobil mogok. Analogi ini berhenti di satu titik: speedometer yang
  macet tidak bisa kamu bedakan dari mobil yang berhenti, kecuali kamu juga melihat catatan pos tol.
- **Contoh konkret:** Hands-on mengatur 400 event berkey sama untuk consumer lambat, lalu membaca lag
  per partisi lewat metrik dan lewat CLI pada waktu yang sama. Angkanya dekat tetapi tidak sama. Setelah
  consumer mengejar, CLI `0` sedangkan metrik masih di nilai puncak.
- **Fakta percobaan:** consumer macet (jeda 40 detik per record, 50 event berkey sama): `last.poll.seconds.ago`
  15 lalu 35, `records.lag.max` 30, CLI 50. Setelah consumer mengejar, `records.lag.max` bertahan 252 (CLI `0`),
  `NaN` setelah kurang lebih 70 detik. `spring.kafka.listener`: `COUNT` 198, `TOTAL_TIME` 9,3 detik, `MAX` 0,06.
  Mematikan consumer yang sedang tidur di listener menunggu sampai 30 detik (timeout shutdown Spring).
- **Salah kaprah umum:** (1) "Metrik lag di aplikasi sama dengan lag di CLI." Beda sumber (posisi
  baca versus commit) dan beda waktu (jendela). (2) "Alert dari metrik aplikasi cukup." Consumer yang mati
  tidak mengirim metrik. Alert tidak pernah bunyi karena datanya tidak ada, bukan karena sehat. (3)
  "`NaN` berarti 0." `NaN` berarti tidak ada sampel. (4) "Nilai di `/actuator/metrics` adalah rata-rata."
  Tiap metrik punya definisi sendiri, baca `description`-nya. (5) "Menambah dependency Actuator saja sudah
  cukup." Tanpa `exposure.include=metrics` endpoint-nya tidak tersedia lewat HTTP.
- **Pendalaman:** [S] `spring.kafka.listener.observation-enabled=true` dan
  `spring.kafka.template.observation-enabled=true` menyalakan Observation API (timer plus trace kalau
  ada Micrometer Tracing). Itu jalur resmi untuk trace di K5 (di 6-04 K3 baru disebut [B]). [B] Prometheus: Actuator mengekspos
  `/actuator/prometheus`, dan aturan alert ditulis sebagai ekspresi atas metrik itu (K4).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dashboard dari `records.lag.max` menunjukkan 0 selama dua jam, tetapi support melaporkan
  event tidak diproses. CLI menunjukkan lag 12.000. Beri dua penjelasan yang berbeda untuk dashboard 0.
- **Pertanyaan varian:** `kafka.consumer.last.poll.seconds.ago` 600 dan terus naik, `records.lag.max` tetap
  30, CLI menunjukkan 50 dan tidak berubah. Apakah consumer mati? Apa yang kamu periksa lebih dulu, dan
  kenapa dua angka lag itu berbeda?
- **Kriteria tuntas:** (a) Consumer mati atau tidak ter-scrape, jadi tidak ada data (di dashboard
  tampak sebagai 0 atau "tidak ada titik", bukan lag tinggi). (b) Metrik dihitung dari posisi baca, atau
  jendela waktu, atau group lain dibaca. Varian: consumer hidup (metriknya masih ada) tetapi tidak memanggil
  `poll`: satu record diproses sangat lama (7-04, `max.poll.interval.ms`). Periksa thread dump atau log
  listener. Metrik 30 dari posisi baca (20 dari 50 record sudah diambil), CLI 50 dari commit (belum ada).
  Alert harus mendeteksi data yang **hilang** (K4) dan memakai sumber broker.
- **Jawaban keliru yang lazim:** "Metriknya salah" atau "dashboard rusak" tanpa menyebut jendela dan
  ketiadaan data.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Consumer lambat dengan 400 event berkey sama. Apakah angka
  `records.lag.max` untuk partisi itu sama dengan `LAG` di CLI? Apa yang terjadi pada metrik satu menit
  setelah consumer mengejar, dan apa yang terjadi saat consumer dimatikan?
- **Perintah:** (Persiapan selesai)
  ```
  cd ~/labs/spring/7-08
  m() { apiC "/actuator/metrics/$1$2" | grep -o '"measurements":.*' | sed 's/"measurements"://;s/,"name.*//'; }
  kc kafka-topics.sh --create --topic lab-met --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  nyalaC --lab.topik=lab-met --lab.group=met --management.endpoints.web.exposure.include=health,metrics
  apiC /actuator/metrics | tr ',' '\n' | grep -E 'records.lag|last.poll|spring.kafka'
  api "/kirim?topik=lab-met&jumlah=30" -X POST | head -1
  sleep 70
  apiC "/lab/jeda?ms=50" -X POST
  api "/kirim?topik=lab-met&jumlah=400&kunci=satu" -X POST | head -1
  sleep 4
  P=$(lag met | awk 'NR>1 && $6+0>m {m=$6; p=$3} END {print p}'); echo "partisi paling tertinggal: $P"
  lag met | awk 'NR>1 && NF {print $3, $6}'
  m kafka.consumer.fetch.manager.records.lag.max "?tag=partition:$P"
  m kafka.consumer.last.poll.seconds.ago
  m spring.kafka.listener
  apiC "/lab/jeda?ms=0" -X POST
  sleep 10; lag met | awk 'NR>1 && NF {print $3, $6}'
  m kafka.consumer.fetch.manager.records.lag.max "?tag=partition:$P"
  sleep 60; m kafka.consumer.fetch.manager.records.lag.max "?tag=partition:$P"
  matiC; apiC /actuator/metrics -m 3; echo "rc=$?"
  ```
- **Hasil diharapkan:** Daftar nama berisi enam baris (`records.lag.max`, `last.poll.seconds.ago`, dan empat
  `spring.kafka.*`; dua di antaranya `container.start.count` dan `container.stop.count`, bukan timer).
  Metrik per partisi: kurang lebih 300 sampai 340 (CLI kurang lebih 290 sampai 330, berbeda beberapa
  puluh). `last.poll.seconds.ago` kecil, kurang lebih 0 sampai 1. `spring.kafka.listener` punya `COUNT` (puluhan
  sampai seratusan), `TOTAL_TIME`, dan `MAX` (kurang lebih 0,06 detik). Setelah 10 detik CLI `0`, tetapi
  metrik masih di nilai puncak. Setelah 60 detik lagi: `"NaN"` atau nilai kosong (meter hilang). Consumer
  mati: `curl` tidak tersambung, `rc=7`.
  `TODO(verify)`: bila `NaN` atau hilang dan berapa lama bergantung pada versi klien.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa metrik masih di nilai puncak
  padahal CLI sudah `0`, dan apa yang dicatat metrik ketika consumer mati.
