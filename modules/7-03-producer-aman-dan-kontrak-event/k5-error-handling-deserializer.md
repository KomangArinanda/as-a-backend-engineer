# K5. Poison pill: `ErrorHandlingDeserializer` dan trusted packages [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Deserializer berjalan di dalam `poll()` milik consumer, sebelum record sampai ke listener
  kamu. Kalau satu record tidak bisa dideserialisasi (JSON rusak, tipe salah, kelas tidak dipercaya),
  `poll()` melempar error pada record yang sama setiap kali dipanggil, offset tidak maju, dan consumer
  macet selamanya. Record seperti itu disebut poison pill. `ErrorHandlingDeserializer` membungkus
  deserializer asli: ia menangkap error, mengganti isi record dengan `null`, dan menaruh exception
  di header. Listener container lalu menangani record itu lewat error handler dan offset maju.
- **Mekanisme:** Tanpa pembungkus, Spring melihat `SerializationException` di `poll()` dan tidak
  punya record yang bisa dilewati. Hands-on membuktikannya: ratusan ribu baris `Consumer exception` dalam
  beberapa detik, offset diam, dan log membengkak ratusan MB. Dengan pembungkus, `DefaultErrorHandler`
  mencatat satu baris `ERROR ... exhausted for <topik>-<partisi>@<offset>`, melewati record, dan
  record sesudahnya diproses. Konfigurasinya tiga properti Boot: `value-deserializer` diisi
  `ErrorHandlingDeserializer`, dan `spring.deserializer.value.delegate.class` diisi deserializer
  JSON yang sebenarnya. **Trusted packages:** deserializer JSON hanya mau membuat objek dari kelas
  di paket yang dipercaya (bawaan: `java.util`, `java.lang`). Kalau memakai header `__TypeId__` dari
  producer, nama kelas di header itu dipakai untuk membuat objek. Itu pintu bagi producer (atau
  penyerang) menentukan kelas apa yang diinstansiasi consumer, jadi paketnya dibatasi. Cara lebih aman:
  `spring.json.value.default.type` (tipe tetap) dan `spring.json.use.type.headers=false`, lalu
  `spring.json.trusted.packages` hanya paket sendiri. Jangan `*`. Pemeriksaan trusted hanya berlaku untuk
  tipe yang berasal dari header (diamati di hands-on): tipe default tetap tidak diperiksa. Karena itu run
  terakhir hands-on menimpa tipe default dan menyalakan header untuk memperlihatkan pemeriksaan itu. Record yang gagal itu hilang bagi
  consumer biasa. Menyimpannya untuk dianalisis (DLQ) dibahas di 7-06.
- **Analogi:** Mesin sortir surat yang berhenti setiap menemukan surat tanpa alamat dan menolak
  lanjut sampai surat itu diambil manusia. `ErrorHandlingDeserializer` membuat mesin menaruh surat
  itu di keranjang dan jalan terus. Analogi ini berhenti di satu titik: keranjangnya belum ada. Surat
  yang tersisih hilang sampai 7-06 membuat keranjang sungguhan (DLQ).
- **Contoh konkret:** Topik berisi tiga event, satu teks `bukan-json{`, dan tiga event lagi. Tanpa
  pembungkus consumer berhenti di offset 3 dan tidak pernah membaca tiga event sesudahnya. Dengan
  pembungkus keenam event sehat terbaca dan satu baris `ERROR` mencatat offset 3.
- **Salah kaprah umum:** (1) "`try/catch` di listener menangkapnya." Error terjadi sebelum listener
  dipanggil. (2) "`DefaultErrorHandler` sudah cukup." Tanpa pembungkus ia tidak punya record untuk
  dilewati. (3) "Isi `trusted.packages=*` supaya berhenti error." Itu membuka deserialisasi
  kelas apa pun. (4) "Error ini kasus langka." Satu producer bug atau tim lain yang menulis ke
  topik yang sama cukup. (5) "Record yang dilewati tersimpan di suatu tempat." Belum: hanya dicatat
  di log.
- **Pendalaman:** [S] Key juga bisa rusak: pakai `ErrorHandlingDeserializer` juga untuk key kalau key
  bukan `String`. [B] `DeadLetterPublishingRecoverer` pada `DefaultErrorHandler` mengirim record rusak
  ke topik `.DLQ` (7-06).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pagi hari consumer `pembayaran` berhenti memproses, lag naik, dan disk server
  hampir penuh oleh log yang berulang. Offset consumer tidak bergerak. Apa dugaan kamu, bagaimana
  mengonfirmasinya dari log, dan apa perbaikan permanennya?
- **Pertanyaan varian:** Tim ingin cepat dan mengisi `spring.json.trusted.packages=*`. Apa risikonya,
  dan setting apa yang lebih aman?
- **Kriteria tuntas:** Poison pill di offset yang sama. Konfirmasi: error `Error deserializing VALUE
  for partition ... at offset N` berulang dengan N tetap, dan `kafka-consumer-groups --describe`
  menunjukkan `CURRENT-OFFSET` diam dengan lag tersisa. Perbaikan: `ErrorHandlingDeserializer` (dan
  rencana DLQ di 7-06). Varian: producer menentukan kelas yang dibuat consumer lewat header, jadi
  gunakan tipe default tetap, abaikan header tipe, dan trusted packages hanya paket sendiri.
- **Jawaban keliru yang lazim:** "Restart consumer, lalu beres." Ia kembali ke record yang sama.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Topik berisi 3 event, satu teks bukan JSON, 3 event lagi. Dengan
  `ErrorHandlingDeserializer`, berapa event yang sampai ke listener, dan berapa baris `ERROR`? Lalu
  header `__TypeId__` dipercaya tanpa trusted packages: apa yang terjadi?
- **Perintah:** (Break-it 1 menunjukkan versi tanpa pembungkus)
  ```
  cd ~/labs/spring/7-03
  cat >> src/main/resources/application.properties <<'EOF'

  spring.kafka.consumer.auto-offset-reset=earliest
  spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
  spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JacksonJsonDeserializer
  spring.kafka.consumer.properties.spring.json.value.default.type=lab.idp.checkout.EventEnvelope
  spring.kafka.consumer.properties.spring.json.use.type.headers=false
  spring.kafka.consumer.properties.spring.json.trusted.packages=lab.idp.checkout
  EOF
  kc kafka-topics.sh --create --topic latihan-pp --partitions 1 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  api "/kirim?topik=latihan-pp&jumlah=3" -X POST | head -1
  echo 'bukan-json{' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic latihan-pp
  api "/kirim?topik=latihan-pp&jumlah=3&versi=2" -X POST | head -1
  nyala --lab.consumer=true --lab.topik=latihan-pp --lab.group=g-pp
  sleep 8; api /terima | head -1
  grep -c ' ERROR ' app.log; grep 'exhausted for' app.log | cut -c100-260
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group g-pp
  nyala --lab.consumer=true --lab.topik=latihan-pp --lab.group=g-percaya --spring.kafka.consumer.properties.spring.json.use.type.headers=true --spring.kafka.consumer.properties.spring.json.trusted.packages=java.util --spring.kafka.consumer.properties.spring.json.value.default.type=java.util.LinkedHashMap
  sleep 8; api /terima | head -1; grep -c 'not in the trusted packages' app.log; mati
  ```
- **Hasil diharapkan:** `perVersi={1=3, 2=3}`, satu baris `ERROR`, bunyi `Backoff ... exhausted for
  latihan-pp-0@3`, dan `--describe` menunjukkan `CURRENT-OFFSET 7`, `LOG-END-OFFSET 7`, lag `0`. Pada
  run terakhir `perVersi={}` dan `not in the trusted packages` muncul `6` kali (satu per record
  ber-header), karena `lab.idp.checkout` tidak dipercaya dan tipe kini diambil dari header.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `perVersi` pada run pertama
  tidak `{1=3, 2=3, ...}` dengan satu entri untuk teks rusak, dan di mana teks itu sekarang.
- **Poison pill tanpa pembungkus (angka halaman, kurang lebih):** dua detik: `app.log` 49 MB dan kurang lebih 10 ribu
  baris `Consumer exception`; empat detik: 335 MB. `--describe`: `CURRENT-OFFSET 3`, `LOG-END-OFFSET 7`, `LAG 4`.
- **Studi kasus (halaman):** tim lain menulis `event.toString()` lewat `StringSerializer` ke topik yang sama. Topik
  `latihan-ts`: tiga record sehat, satu teks `EventEnvelope[eventId=..., payload={orderId=o-00004, ...}]` di offset 3,
  satu record sehat. Consumer dengan konfigurasi akhir: `perVersi={1=4}`, satu `ERROR ... exhausted for latihan-ts-0@3`
  (`Caused by ... StreamReadException: Unrecognized token 'EventEnvelope'`), `CURRENT-OFFSET 5`, `LAG 0`. Record
  asli masih di topik: `kafka-console-consumer.sh --partition 0 --offset 3 --max-messages 1`. Menerbitkan ulang JSON
  yang benar untuk `o-00004` membuat group baru membaca `perVersi={1=5}` dan satu `ERROR`.
