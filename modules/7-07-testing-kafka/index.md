---
id: 7-07
title: "Testing Kafka: Unit, Broker Nyata, Idempotent Consumer, Retry, dan DLQ"
summary: Menguji kode Kafka di tiap level, mulai dari logika consumer tanpa broker, lalu producer, consumer idempoten, retry, dan DLQ dengan broker nyata (Testcontainers atau EmbeddedKafka) dan PostgreSQL nyata, menunggu hasil asinkron dengan Awaitility, menjaga isolasi lewat topik dan group unik, dan membuktikan tesnya tajam dengan mutasi.
track: 7
level: W
env: any
est_time: 300m
prereqs: [5-05, 7-05, 7-06]
status: draft
---

# Testing Kafka: Unit, Broker Nyata, Idempotent Consumer, Retry, dan DLQ

Folder modul: `modules/7-07-testing-kafka/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, PostgreSQL, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan **Docker yang sedang berjalan**.
Windows: pakai WSL2 dengan integrasi Docker. Modul ini **tidak** memakai Compose Kafka (`~/labs/kafka`) dan PostgreSQL
(`~/labs/db`): tiap run tes membawa broker dan database-nya sendiri lewat Testcontainers (port acak), jadi tidak bentrok
dengan lab lain. Dari 5-05 kamu sudah tahu `@SpringBootTest`, Testcontainers, `@ServiceConnection`, isolasi data, dan
mutasi manual. Dari 7-05 dan 7-06 kamu tahu dedup dan retry/DLQ. Modul ini hanya menambah yang khusus Kafka.
Di VPS: port acak container tes terbuka ke semua interface (Docker `-P` terverifikasi mengikat `0.0.0.0`; Testcontainers diperkirakan sama, belum dites). Pastikan firewall VPS menutupnya, dan data tes hanyalah data palsu.

**Level tes modul ini:** unit (logika consumer tanpa broker) dan integration (broker dan database nyata). **Yang nyata:**
broker Kafka, PostgreSQL, serializer, consumer container, error handler. **Yang di-mock:** hanya di unit (repository
dedup, `JdbcClient`). **Menjawab:** "event yang masuk menghasilkan efek yang benar, tepat sekali, dan record
beracun berakhir di `.DLQ` tanpa menghentikan yang sehat?"

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi, terutama blok
`cat > ... <<'EOF'`. Tes yang menjadi target belajar ditulis mentee sendiri. Hands-on K1 sampai K3 memakai `aset/contoh/` (salinan empat berkas). Jangan membocorkan `aset/solusi/` sebelum ia
mencoba. Hal yang terukur di modul ini (kurang lebih): satu kelas dengan Testcontainers butuh kurang lebih 7 sampai 9 detik dari nol, seluruh suite
(18 tes di 9 kelas bila memakai semua berkas `aset/solusi`, 5 konteks Spring) kurang lebih 24 sampai 27 detik di mesin sepi (43 detik di mesin yang sangat sibuk), dan `@EmbeddedKafka` tidak lebih cepat (kurang lebih 27 sampai 29
detik di mesin sepi, 58 detik di mesin sibuk) karena tiap konteks Spring membawa broker sendiri. `@ServiceConnection` pada `KafkaContainer` tidak menjangkau kode yang membaca
`KafkaProperties` sendiri (producer DLQ di `KonfigurasiError`): itu sebabnya `DasarTes` memakai `@DynamicPropertySource`.
Di Boot referensi, `KafkaContainer` ada di `org.testcontainers.kafka`, dan `spring-boot-starter-kafka-test`,
`testcontainers-kafka`, serta Awaitility sudah ikut dari Initializr. `TODO(verify)`: perilaku `@EmbeddedKafka` bila kelas
dasar dipakai bersama banyak konteks pada versi lain.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi variabel dari tabel README. Docker harus hidup (`docker info` tanpa error).
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-07-testing-kafka/aset
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README, versi PostgreSQL>
export KAFKA_TAG=<isi dari README, versi Apache Kafka>
mkdir -p ~/labs/spring/7-07 && cd ~/labs/spring/7-07
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=checkout -d packageName=lab.idp.checkout -d dependencies=web,kafka,jdbc,postgresql,testcontainers -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/checkout/*.java
cp $A/app/*.java src/main/java/lab/idp/checkout/
cp $A/application.properties src/main/resources/
mkdir -p src/test/resources && cp $A/application-test.properties $A/schema.sql src/test/resources/
cp $A/awal/BantuKafka.java src/test/java/lab/idp/checkout/
docker image inspect postgres:$PG_TAG > /dev/null 2>&1 || docker pull postgres:$PG_TAG
docker image inspect apache/kafka:$KAFKA_TAG > /dev/null 2>&1 || docker pull apache/kafka:$KAFKA_TAG
./mvnw -q -DskipTests test-compile
```
Initializr membuat dua kelas tes yang memakai image `latest`, jadi kita hapus. Hasil: tanpa `BUILD FAILURE`. Variabel dan fungsi
bantu, **di tiap terminal baru**, cukup `source` berkas ini (ia memeriksa folder yang dibutuhkan):
```
export REPO=<folder repo mentoring ini>   # hanya kalau belum terisi di terminal ini
export PG_TAG=<versi PostgreSQL> KAFKA_TAG=<versi Kafka>
source $REPO/modules/7-07-testing-kafka/aset/lab.env.sh && cd ~/labs/spring/7-07
```
`aset/app` adalah aplikasi checkout dari 7-06 yang sudah selesai (`PemrosesEvent` mode `unique`, `DedupRepo`, `KonfigurasiError`
dengan `DefaultErrorHandler`, `ExponentialBackOff`, `DeadLetterPublishingRecoverer`, `setCommitRecovered(true)`,
`PemrosesPesananRetry`). Properti `lab.retry` (`bawaan`, `blocking`, `dlq`, `topik`), `lab.gagal-order`, `lab.gagal-sampai`,
`lab.backoff-*` masih ada dan dipakai tes untuk membuat kegagalan. `aset/awal/BantuKafka.java` adalah alat bantu tes
(topik unik, consumer aplikasi per tes, kirim, baca balik, hitung offset ter-commit): baca sampai kamu paham tiap method.
`JejakLab` menulis `diproses.txt` di folder kerja: abaikan.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-peta-level-dan-unit-test.md`, `k2-broker-untuk-tes.md`, `k3-producer-dan-awaitility.md`, `k4-consumer-idempoten.md`, `k5-retry-dan-dlq.md`, `k6-isolasi-kecepatan-mutasi.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim menambah dedup, retry, dan DLQ di consumer, lalu menulis tesnya. Semua hijau. Dua minggu kemudian ada tiga laporan.
Order ganda lolos karena seseorang mengganti `lab.dedup`, dan tidak ada tes yang merah. DLQ bertambah satu tiap deploy
karena `setCommitRecovered(true)` hilang, dan tidak ada tes yang merah. Dan suite sendiri: kadang merah di CI tanpa
perubahan kode, hijau kalau dijalankan ulang, dan tiga menit lebih lambat dari bulan lalu.

Tes untuk kode Kafka punya masalah yang tidak ada di 5-05: hasilnya **asinkron** (tidak ada respons untuk dicek),
**stateful di luar JVM** (topik dan offset hidup di broker), dan "tidak terjadi apa-apa" sulit dibuktikan.

**Pertanyaan pemantik:** kalau consumer tidak punya respons HTTP, kapan tes boleh bilang "selesai", dan bagaimana kamu tahu
tesmu akan merah kalau fiturnya rusak?

## Gambaran besar

```
  level mana menguji apa, dan unit test logika tanpa broker                ← K1
      ▼
  broker untuk tes: Testcontainers atau EmbeddedKafka, dipilih dengan ukuran ← K2
      ▼
  producer: kirim lalu baca balik; menunggu asinkron dengan Awaitility       ← K3
      ▼
  consumer idempoten: event ganda, satu efek, PostgreSQL nyata               ← K4
      ▼
  retry dan DLQ: poison berakhir di .DLQ, record sehat tetap jalan           ← K5  (lab)
      ▼
  isolasi (topik dan group unik), kecepatan, dan mutasi                      ← K6
```

Tabel level Kafka (tambahan untuk tabel level Track 5):

| Level | Nyata | Di-mock | Menjawab | Kurang lebih |
|---|---|---|---|---|
| Unit logika consumer (K1) | cabang `if`, eventId | repository, `JdbcClient` | cabang logika benar? | milidetik |
| Integration producer (K3) | serializer, key, partisi, broker | tidak ada | isi record di topik benar? | 1 detik |
| Integration consumer (K4, K5) | broker, container, error handler, database | tidak ada | efek tepat sekali, poison ke DLQ? | 1 sampai 5 detik |
| Automation API (5-06) | service di Compose | tidak ada | rilisan memenuhi kontrak? | paling lambat |

## Catatan untuk Track 5 (jujur)
Roadmap menulis kolom di-mock integration test sebagai "outbound (HTTP, Kafka, email)". Tabel level di 5-01, 5-05, 5-06,
dan 5-99 hanya menulis "outbound", dan 5-05 hanya mengajarkan WireMock untuk HTTP. Tidak ada tempat di Track 5 untuk
outbound Kafka. Modul ini mengisinya, dengan keputusan yang berbeda dari HTTP: untuk Kafka kita **tidak mem-mock broker**
di integration test, kita memakai broker nyata. Mock `KafkaTemplate` hanya di level unit (K1) dan hanya membuktikan argumen.
Tinjau Track 5 (tabel level, 5-05 K1 dan K5, 5-99) agar sejalan.

## Catatan mentor
TODO(mentor): cerita insiden nyata (suite hijau tetapi dedup sudah rusak, atau tes consumer yang flaky karena `sleep`).

## Rujukan
- Dokumentasi Spring for Apache Kafka, bagian "Testing Applications" (`@EmbeddedKafka`, `KafkaTestUtils`). TODO(verify): URL
- Dokumentasi Spring Boot, bagian "Testcontainers" (`@ServiceConnection`, `@DynamicPropertySource`). TODO(verify): URL
- Dokumentasi Testcontainers, modul Kafka dan PostgreSQL. TODO(verify): URL
- Dokumentasi Awaitility. TODO(verify): URL
