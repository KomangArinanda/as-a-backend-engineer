# K5. Correlation id lewat header record dan MDC [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Satu request bisa menghasilkan event, dan event itu diproses oleh proses lain beberapa detik
  kemudian. Kalau kedua log tidak punya kata yang sama, kamu tidak bisa menghubungkannya. Solusinya satu
  id (correlation id) yang lahir di request, dibawa di **header record** Kafka, lalu dipasang lagi ke log
  consumer lewat **MDC**. Hasilnya: `grep` satu id di dua berkas log menampilkan seluruh perjalanan.
- **Mekanisme:** MDC (peta milik satu thread, diisi lalu dihapus di `finally`) sudah dibahas di 6-04 K3.
  Di sini sisi Kafka-nya: pola log `%X{correlationId}` mencetak isi MDC di tiap baris thread itu. Alur lab: (1) filter HTTP membaca `X-Correlation-Id` (atau membuat id baru) dan memasangnya di MDC. (2)
  Producer, di thread yang sama dengan `send()`, mengambil id dari MDC dan menaruhnya di **header** record
  bersama `traceparent` (format W3C `00-<trace-id 32 hex>-<span-id 16 hex>-<flags>`). Header adalah
  pasangan nama dan byte di luar payload, jadi kontrak event (7-03) tidak berubah. (3)
  `RecordInterceptor` di container listener berjalan di thread consumer sebelum listener dipanggil: ia
  membaca header dan mengisi MDC. (4) Setelah record selesai (`afterRecord`) ia menghapus kunci tadi,
  karena thread consumer dipakai ulang untuk record berikutnya. Header `traceparent` adalah standar
  yang dipahami Micrometer Tracing dan OpenTelemetry: dengan observation menyala dan pustaka tracing
  terpasang, pasang-lepas header ini dilakukan otomatis. Lab menulisnya manual supaya mekanismenya
  terlihat; jalur otomatis lewat Observation API ada di K3 (Pendalaman) dan Micrometer Tracing di 6-04 K3 [B].
  MDC tidak menyeberang thread (6-02, 6-04 K3): kerja yang dipindah ke thread lain (executor, `@Async`)
  kehilangan isinya kecuali disalin. Pembeda id: `eventId` adalah identitas **event** (stabil per order, dipakai dedup di 7-05).
  `correlationId` adalah identitas **alur** (satu request). Dua request untuk order yang sama punya
  `eventId` sama tetapi `correlationId` berbeda.
  Di 6-04 K3 kunci MDC-nya `traceId` dengan header `X-Trace-Id`. `correlationId` di sini perannya sama,
  hanya beda nama. Pilih satu nama di service sungguhan.
- **Analogi:** Nomor resi paket yang ditempel di dus: gudang asal, kurir, dan gudang tujuan masing-masing
  mencatat nomor yang sama di buku mereka. Analogi ini berhenti di satu titik: resi menempel di dus
  secara fisik, sedangkan header Kafka hanya terbawa kalau setiap pihak menyalinnya (aplikasi lain, atau retry
  yang menulis ulang record, bisa menghilangkannya).
- **Contoh konkret:** Hands-on mengirim dua event dengan `X-Correlation-Id: req-abc-123`. Sebelum kode
  `Jejak` diisi, log producer memuat `cid=req-abc-123`, header record hanya `__TypeId__`, dan log consumer
  `cid=` kosong. Sesudah diisi (lab), `grep req-abc-123 app.log consumer.log` menampilkan baris kedua berkas.
- **Fakta percobaan (studi kasus halaman):** dua request (`req-pagi-17`, `req-siang-42`) untuk `jumlah=1`
  menghasilkan dua record dengan `eventId` yang sama. `grep` `eventId` di log consumer memberi dua baris yang
  tidak bisa dipasangkan ke request. `grep` `correlationId` memberi pasangan yang benar. Baris log producer
  yang dicetak saat `KafkaProducer` pertama dibuat (di thread request) juga membawa `cid`.
- **Salah kaprah umum:** (1) "`eventId` cukup untuk melacak." Ia identik untuk dua request pada order yang
  sama, jadi dua cerita tercampur. (2) "MDC otomatis ikut ke consumer." MDC hidup dalam satu thread.
  (3) "Tidak perlu membersihkan MDC, thread-nya selesai." Thread consumer tidak selesai: record berikutnya
  mewarisi id lama (Break-it 2). (4) "Taruh id di payload saja." Itu mengubah kontrak dan versi event
  untuk data yang bukan data bisnis. (5) "Trace id dan correlation id sama." Trace id berformat tetap dan
  dikelola pustaka tracing. Correlation id bebas bentuknya, dan bisa berasal dari klien.
- **Pendalaman:** [S] Record yang masuk retry atau DLQ (7-06) harus ikut membawa header ini, atau
  jejaknya putus tepat saat kamu paling membutuhkannya. [B] Satu span per record dan hubungan antar-span
  (trace sungguhan) lewat OpenTelemetry.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Di log consumer, record dari request A tertulis dengan `cid=` milik request B yang
  diproses sebelumnya. Header record A sudah benar (kamu cek dengan `baca`). Apa kemungkinan penyebabnya?
- **Pertanyaan varian:** Id muncul di log producer tetapi `cid=` di log consumer selalu kosong, padahal
  header ada di record. Sebutkan tiga hal yang kamu periksa.
- **Kriteria tuntas:** Record A tidak punya header (atau header tidak terbaca) dan MDC masih berisi id
  record B yang belum dibersihkan, yaitu `afterRecord` tidak menghapus kunci, atau tidak dipanggil.
  Perbaikan: hapus kunci setelah tiap record, dan pasang id hanya kalau headernya ada. Varian: (1)
  interceptor tidak terdaftar di container listener, (2) kunci MDC pada kode dan pada pola log berbeda,
  (3) pemrosesan berjalan di thread lain dari thread yang diisi MDC.
- **Jawaban keliru yang lazim:** "Tambah id ke payload" atau "set MDC di listener tanpa membersihkan".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sebelum kamu menulis kode `Jejak`: untuk request dengan
  `X-Correlation-Id: req-abc-123`, header apa yang ada di record, dan apa isi `cid=` di log producer dan log
  consumer?
- **Perintah:** (Persiapan selesai, `Jejak.java` masih berisi `TODO(lab)`)
  ```
  cd ~/labs/spring/7-08
  kc kafka-topics.sh --create --topic lab-jejak --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  POLA='--logging.pattern.level=%5p [cid=%X{correlationId:-} trace=%X{traceId:-}]'
  nyala "$POLA"
  nyalaC --lab.topik=lab-jejak --lab.group=jejak "$POLA"
  curl -s -i -X POST -H 'X-Correlation-Id: req-abc-123' "localhost:$APP_PORT/kirim?topik=lab-jejak&jumlah=2" | grep -iE 'x-correlation|topik'
  sleep 3
  baca lab-jejak 2 | cut -f3
  grep 'kirim selesai' app.log | cut -d' ' -f3-6
  grep 'Penerima' consumer.log | cut -d' ' -f3-6
  ```
- **Hasil diharapkan:** Respons membawa `X-Correlation-Id: req-abc-123`. `baca` menampilkan hanya
  `__TypeId__:lab.idp.checkout.EventEnvelope` di kolom header. Log producer
  `INFO [cid=req-abc-123 trace=]`, log consumer dua baris `INFO [cid= trace=]`. Setelah kamu mengisi `Jejak`
  (lab langkah 5) dan mengulang perintah yang sama (`baca` membaca dari awal topik, jadi dua record lama tanpa
  header tampil lebih dulu: pakai `baca lab-jejak 4 | cut -f3 | tail -2`): header menjadi `correlation-id:req-abc-123,traceparent:00-...-01,__TypeId__:...`
  dan log consumer `cid=req-abc-123` dengan `trace=` berisi 32 karakter hex yang berbeda tiap record.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjukkan di `baca` bahwa header tidak ada, lalu
  menjelaskan kenapa log producer sudah punya id sedangkan consumer belum.
