# K3. DeadLetterPublishingRecoverer dan topik .DLQ [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Recoverer adalah langkah terakhir sesudah `BackOff` habis atau exception not-retryable. Bawaannya hanya
  menulis log, jadi record hilang (K1). `DeadLetterPublishingRecoverer` mengganti log itu dengan **mengirim record asli
  ke topik lain** (dead letter queue, DLQ) beserta header yang menjelaskan kenapa ia gagal. Sesudah publish berhasil,
  offset asal maju dan partisi jalan lagi. Record tidak hilang, ia dipindahkan ke tempat yang bisa dibaca orang.
- **Mekanisme:** `new DeadLetterPublishingRecoverer(template, (record, ex) -> new TopicPartition(record.topic() +
  ".DLQ", record.partition()))`. Tanpa resolver, nama bawaannya `<topik>-dlt` (kita memakai `.DLQ`). Header dari
  `DefaultErrorHandler`: `kafka_dlt-exception-fqcn`, `kafka_dlt-exception-cause-fqcn`, `kafka_dlt-exception-message`,
  `kafka_dlt-exception-stacktrace`, `kafka_dlt-original-topic`, `-partition`, `-offset`, dan `-timestamp` (delapan header inti; versi klien bisa menambah `-timestamp-type` dan
  `-consumer-group`, di satu run kami muncul sepuluh nama). Partisi dan offset asal berupa `int` dan `long` biner: console consumer mencetaknya sebagai
  karakter aneh, jadi `DlqController` di lab mendekodenya (`GET /dlq?topik=`). Header `cause-fqcn` memuat kelas
  asli, sedangkan `exception-fqcn` hanya `ListenerExecutionFailedException`. Resolver di atas meminta **partisi yang
  sama** dengan asal, jadi DLQ harus punya partisi minimal sebanyak topik asal. Terukur di lab: kalau kurang,
  Spring hanya mencatat `WARN Destination resolver returned non-existent partition` dan Kafka memilih partisi dari
  hash key, sehingga pemetaan partisi asal ke DLQ hilang diam-diam. Kalau publish ke DLQ **gagal** (broker mati, record
  terlalu besar), recoverer melempar, handler mencatat `Dead-letter publication ... failed`, dan record **tidak
  dilewati**: partisi itu berhenti maju dan diulang, partisi lain jalan. Aman dari kehilangan, tetapi macet.
  Dengan ack manual (7-04) handler **tidak** meng-commit offset record yang dipindahkan atau dilewati, kecuali
  `handler.setCommitRecovered(true)`. Tanpa itu, kalau record tersebut record terakhir di partisi, offset ter-commit
  tertinggal satu (`LAG 1`), dan tiap restart consumer membacanya lagi lalu mengirimnya ke DLQ lagi (terukur di lab:
  DLQ bertambah satu per restart, juga pada handler bawaan). Record gagal deserialisasi (7-03) tiba sebagai `byte[]`. Template JSON bawaan mengubahnya menjadi string base64 dan merusak
  nilai asli. Beri recoverer peta `byte[].class -> template ByteArraySerializer` dan `Object.class -> template JSON`.
- **Fakta tambahan (studi kasus halaman):** Terukur tanpa `setCommitRecovered`, record gagal terakhir di partisi: DLQ 1, 2, 3
  record dengan `original-offset` sama pada start ke-1, 2, 3, dan `LAG 1` (offset 5 dari end 6). Dengan `setCommitRecovered(true)`:
  DLQ tetap 1 dan `LAG 0` pada tiga start. Satu template JSON: nilai poison `"e2J1a2FuIGpzb24="`. Topik 3 partisi dengan DLQ
  1 partisi: 6 WARN `non-existent partition lab-c3p.DLQ-1`.
- **Analogi:** Kotak "barang bermasalah" di gudang. Barang yang rusak dipindah ke kotak itu dengan label alasan,
  lintasan utama jalan lagi. Analogi ini berhenti di satu titik: kotak itu tidak dibaca sendiri, kalau tidak ada yang
  memeriksanya isinya hanya menumpuk (K5).
- **Contoh konkret:** Enam order, `o-00003` selalu gagal, ditambah satu record `{bukan json`. `/dlq` mencetak dua
  baris: `asal=lab-k3-0@2 exception=java.lang.IllegalStateException` dan `asal=lab-k3-0@6 exception=...DeserializationException
  nilai={bukan json`. `fulfillment=5`.
- **Salah kaprah umum:** (1) "DLQ otomatis ada." Topiknya harus dibuat dengan partisi cukup, jangan mengandalkan auto
  create (satu partisi). (2) "Header cukup untuk tahu kenapa." Pesan exception bisa panjang dan stack trace besar,
  jadi DLQ juga perlu `max.request.size` yang muat. (3) "Satu template untuk semua." Nilai poison pill rusak.
  (4) "Record sudah di DLQ berarti urusan selesai." Tidak ada yang membacanya sampai K5. (5) "Offset pasti maju sesudah
  recover." Dengan ack manual hanya kalau `commitRecovered` menyala.
- **Pendalaman:** [S] Resolver bisa mengembalikan partisi `-1` supaya Kafka memilih sendiri (key yang sama tetap ke
  partisi yang sama di DLQ). [B] `ExceptionBasedDltDestination` mengarahkan jenis galat ke DLQ berbeda.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik `order-events` punya 6 partisi dan DLQ-nya dibuat otomatis dengan 1 partisi. Resolver memakai
  `r.partition()`. Apa yang terjadi saat record dari partisi 4 gagal, dan apa yang terjadi kalau broker DLQ tidak bisa
  dijangkau?
- **Pertanyaan varian:** DLQ berisi `"e2J1a2...="` (string pendek) padahal record asli di topik utama `{bukan json`.
  Apa yang mengubahnya, dan di mana kamu memperbaikinya?
- **Kriteria tuntas:** Partisi 4 tidak ada di DLQ: Spring memberi WARN dan record mendarat di partisi menurut hash
  key, jadi pemetaan asal ke DLQ tidak konsisten (di versi lain bisa gagal kirim, `TODO(verify)`). DLQ harus dibuat
  dengan partisi minimal sama. Kalau DLQ tak terjangkau: publish gagal, record tidak dilewati, partisi asal berhenti
  dan diulang. Tidak hilang, tetapi macet. Varian: serializer JSON pada `byte[]`, perbaiki dengan template per tipe.
- **Jawaban keliru yang lazim:** "DLQ pasti menerima semuanya, pasti tidak ada masalah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk satu poison bisnis dan satu poison deserialisasi di topik 1 partisi dengan
  DLQ 1 partisi: berapa baris di DLQ, apa `exception` tiap baris, dan berapa percobaan untuk yang kedua?
- **Perintah:** Di `KonfigurasiError` tambah recoverer (mode `dlq`), mula-mula dengan satu template (`template` bawaan)
  untuk melihat nilai poison rusak, lalu perbaiki dengan peta template per tipe.
  ```
  cd ~/labs/spring/7-06
  kosong; buat lab-k3 1; buat lab-k3.DLQ 1; nyala > /dev/null; kirim lab-k3 6; mati; rusak lab-k3
  nyala --lab.konsumen=true --lab.topik=lab-k3 --lab.group=g-k3 --lab.gagal-order=o-00003 --lab.retry=dlq > /dev/null
  sleep 16; dlq lab-k3.DLQ | cut -c1-110; hasil; mati
  grup g-k3 | awk 'NR>1 && $1!="" {print "lag:", $6}'
  kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic lab-k3.DLQ --from-beginning --timeout-ms 5000 --formatter-property print.headers=true 2>/dev/null | grep -a -oE 'kafka_dlt-[a-z-]+' | sort -u
  buat lab-k3b 3; buat lab-k3b.DLQ 1; nyala > /dev/null; kirim lab-k3b 12; mati
  nyala --lab.konsumen=true --lab.topik=lab-k3b --lab.group=g-k3b --lab.gagal-order=o-00001,o-00002,o-00003,o-00004,o-00005,o-00006 --lab.retry=dlq --lab.backoff-awal-ms=500 --lab.backoff-total-ms=1500 > /dev/null
  sleep 25; grep -c 'non-existent partition' app.log; dlq lab-k3b.DLQ | cut -c1-60; mati
  nyala --lab.konsumen=true --lab.topik=lab-k3b --lab.group=g-k3c --lab.gagal-order=o-00003 --lab.retry=dlq --lab.backoff-awal-ms=500 --lab.backoff-total-ms=1500 --spring.kafka.producer.properties.max.request.size=1000 > /dev/null
  sleep 15; grep -c 'Dead-letter publication to lab-k3b.DLQ failed' app.log; grup g-k3c | awk 'NR>1 && $1!="" {print $3, $4, $5}'; mati
  ```
- **Hasil diharapkan:** `buat lab-k3.DLQ` mencetak `WARNING ... a period ('.') or underscore`: abaikan, itu hanya soal nama metrik.
  Tahap satu template: baris `DeserializationException` bernilai `"e2J1a2FuIGpzb24="`. Sesudah perbaikan:
  `nilai={bukan json`, `fulfillment=5 order_unik=5`, `lag: 0` (tanpa `setCommitRecovered(true)`: `lag: 1`), dan daftar header (delapan nama inti, bisa lebih pada versi klien lain: `exception-fqcn`, `-cause-fqcn`, `-message`, `-stacktrace`, `original-topic`, `-partition`, `-offset`, `-timestamp`). Topik tiga partisi dengan DLQ satu partisi: `grep -c`
  `6` (satu WARN per record) dan semua baris `/dlq` di `dlq=0@...`. Publish gagal: `grep -c` satu atau lebih, dan di `grup`
  partisi tempat `o-00003` berada menampilkan `-` di kolom offset ter-commit.
- **Gerbang 2:** Kalau DLQ kosong dan `app.log` bersih: mode bukan `dlq` (`lab.retry`), atau topik `.DLQ` baru dibuat
  otomatis dengan nama berbeda (periksa `kc kafka-topics.sh --list`). Kalau `nilai` masih base64: peta template belum
  dipakai atau urutannya salah (`byte[].class` harus lebih dulu dari `Object.class`).
