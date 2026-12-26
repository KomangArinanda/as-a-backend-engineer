# K4. Amplop event dan serializer JSON [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kafka hanya menyimpan byte. Yang membuat byte itu menjadi event adalah kontrak antara
  producer dan consumer: bentuk isinya, identitas tiap event, dan versinya. Kontrak yang baik
  membungkus data bisnis dalam amplop (envelope) dengan empat field tetap: `eventId`, `type`,
  `version`, `occurredAt`, lalu `payload`. Serializer menerjemahkan objek ke byte (producer),
  deserializer sebaliknya (consumer). Keduanya harus sepakat.
- **Mekanisme:** `eventId` mengidentifikasi satu kejadian dan harus **stabil**: kirim ulang kejadian
  yang sama menghasilkan `eventId` yang sama, karena consumer memakainya untuk dedup (7-05). Di lab ia
  berasal dari `orderId`, bukan UUID acak per kirim. `type` menyebut jenis event (`OrderCreated`),
  `version` bentuk payload-nya (K6), `occurredAt` waktu kejadian di sumber (bukan waktu kirim, dan
  bukan timestamp record Kafka). Key record tetap `orderId` (7-02), tidak sama dengan `eventId`. Serializer
  JSON bawaan Spring untuk Jackson 3 di versi referensi adalah `JacksonJsonSerializer`. Ia menulis
  JSON dan, secara bawaan, header `__TypeId__` berisi nama kelas Java lengkap. Header itu membuat
  consumer bergantung pada nama kelas producer (K5). Matikan dengan `spring.json.add.type.headers=false`
  kalau consumer menetapkan tipenya sendiri. Dipasang lewat properti Boot, bukan kode:
  `spring.kafka.producer.value-serializer=...JacksonJsonSerializer`. Tanpa itu, `KafkaTemplate` memakai
  `StringSerializer` dan `send()` gagal `ClassCastException` (hands-on).
- **Analogi:** Surat dengan amplop: alamat, nomor surat, tanggal, dan jenis surat ada di luar, isinya
  di dalam. Analogi ini berhenti di satu titik: amplop surat tidak membuat isinya bisa dibaca bila
  penerima tidak mengerti bahasanya. Itu tugas versi dan serializer.
- **Contoh konkret:** Hands-on mengirim tiga order, membaca JSON-nya langsung dari topik, melepas
  serializer sampai gagal, dan membandingkan header `__TypeId__` dengan dan tanpa
  `spring.json.add.type.headers=false`.
- **Salah kaprah umum:** (1) "Cukup kirim objek bisnisnya." Tanpa `eventId` dan `version` consumer
  tidak bisa dedup atau beradaptasi. (2) "`eventId` boleh `UUID.randomUUID()` saat kirim." Retry di
  aplikasi lalu menghasilkan ID berbeda untuk kejadian yang sama. (3) "Nama kelas Java di header itu
  kontrak." Itu detail implementasi producer. (4) "`occurredAt` sama dengan timestamp record." Yang
  pertama waktu bisnis, yang kedua waktu produksi atau penulisan, dan keduanya bisa berjauhan saat
  replay. (5) "Serializer dipilih per request." Ia diset sekali di konfigurasi producer. (6) "`eventId` stabil per order
  sudah cukup." Stabil per **kejadian**: dua jenis event untuk order yang sama (`OrderCreated`, `OrderPaid`) yang
  memakai `eventId` dari `orderId` saja bertabrakan, dan dedup membuang yang kedua. Turunkan dari `type` dan `orderId`.
- **Pendalaman:** [S] Menaruh `type` dan `version` di header record (bukan body) memungkinkan routing
  tanpa mem-parse. Pilih satu tempat dan konsisten. [B] Format biner dengan Schema Registry (Avro,
  Protobuf) memindahkan kontrak ke registry dan memeriksa kompatibilitas saat publish. Tidak dipakai di
  Track ini.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim kirim `{"orderId":"o-1","totalAmount":10000}` tanpa envelope, `eventId` dibuat
  `UUID.randomUUID()` di consumer. Producer lalu retry di level aplikasi. Apa yang rusak?
- **Pertanyaan varian:** Dua layanan memakai kelas `OrderCreatedEvent` di paket berbeda. Header
  `__TypeId__` dari producer menunjuk paket producer. Apa yang terjadi di consumer, dan bagaimana
  kontrak seharusnya dijaga?
- **Kriteria tuntas:** Kejadian yang sama (retry) tidak bisa dikenali sebagai duplikat karena ID-nya
  baru tiap kali, jadi dedup mustahil. `eventId` harus dibuat sekali di sumber dan stabil. Varian:
  consumer mencoba memuat kelas yang tidak ada atau tidak dipercaya dan gagal (K5). Kontraknya adalah
  bentuk JSON dan `version`, bukan kelas Java: consumer menetapkan tipenya sendiri.
- **Jawaban keliru yang lazim:** "Serializer cukup yang bawaan, kelasnya sama di kedua sisi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bentuk satu record di topik: apa saja yang ada di key, header,
  dan value? Apa yang terjadi kalau `value-serializer` dihapus dari `application.properties`?
- **Perintah:**
  ```
  cd ~/labs/spring/7-03
  kc kafka-topics.sh --create --topic latihan-env --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  api "/kirim?topik=latihan-env&jumlah=3" -X POST | head -1
  baca latihan-env 3 | cut -f1-5
  cp src/main/resources/application.properties application.properties.asli
  sed -i.bak '/value-serializer/d' src/main/resources/application.properties
  nyala; api "/kirim?topik=latihan-env&jumlah=2" -X POST | head -1
  cp application.properties.asli src/main/resources/application.properties
  rm -f src/main/resources/application.properties.bak application.properties.asli
  kc kafka-topics.sh --create --topic latihan-env2 --partitions 1 --replication-factor 1 --bootstrap-server kafka:9092
  nyala --spring.kafka.producer.properties.spring.json.add.type.headers=false
  api "/kirim?topik=latihan-env2&jumlah=1" -X POST | head -1
  baca latihan-env2 1 | cut -f1-3; nyala
  ```
- **Hasil diharapkan:** `baca` mencetak tiga baris: `Partition:N`, `Offset:N`, header
  `__TypeId__:lab.idp.checkout.EventEnvelope`, key `o-0000X`, lalu JSON
  `{"eventId":"...","type":"OrderCreated","version":1,"occurredAt":"20...Z","payload":{...}}`.
  Tanpa serializer: `ok=0 gagal=2 galat={ClassCastException=2}` (`EventEnvelope cannot be cast to
  String` di log). Dengan `add.type.headers=false` kolom header berisi `NO_HEADERS`. `eventId` untuk
  `o-00001` selalu `b9ad2fbf-fad6-36f7-a1a1-32353e9f0fb1` di mesin mana pun (UUID dari nama).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjukkan dari keluaran `baca` field mana yang
  bisa dipakai consumer untuk dedup dan field mana yang tidak boleh dipercaya sebagai kontrak.
- **Studi kasus (halaman):** `OrderPaid` ditambahkan dengan `eventId` yang sama seperti `OrderCreated` (hanya dari
  `orderId`; kode uji di luar `aset/`). Tiga order, enam record, tiga `eventId` unik. Simulasi dedup per `eventId`
  (`awk '!s[$0]++'`) menyisakan 3 dari 6. Dengan `UUID.nameUUIDFromBytes("OrderPaid:" + orderId)` ada 6 `eventId`
  unik. `aset/` memakai `orderId` saja karena lab hanya punya satu jenis event: itu batas lab, bukan aturan.
- **Header tipe (diamati):** consumer yang mempercayai header `__TypeId__` dan menerima record berheader
  `lab.idp.checkout.event.EventEnvelope` (kelas tidak ada di consumer) gagal `ClassNotFoundException` ("failed to resolve
  class name. Class not found"). Dengan `spring.json.use.type.headers=false` dan tipe default, record yang sama terbaca.
  Header disuntik dengan console producer (`--reader-property parse.headers=true`, baris `__TypeId__:kelas<TAB>key:value`).
