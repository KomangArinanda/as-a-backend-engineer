---
id: 7-06
title: "Retry dan DLQ: Backoff, Dead Letter, Triage, dan Replay"
summary: Menangani record yang gagal di consumer Kafka dengan backoff terukur (DefaultErrorHandler, ExponentialBackOff), memilah kegagalan sementara dan permanen, memindahkan record yang menyerah ke topik .DLQ dengan header galat, memakai @RetryableTopic tanpa memblokir partisi, lalu triage, redrive aman, dan reset offset untuk replay.
track: 7
level: W
env: any
est_time: 300m
prereqs: [7-03, 7-04, 7-05]
status: draft
---

# Retry dan DLQ: Backoff, Dead Letter, Triage, dan Replay

Folder modul: `modules/7-06-retry-dan-dlq/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, PostgreSQL, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan Docker Compose. Windows: pakai WSL2. Butuh
Kafka lab dari 7-01 di `~/labs/kafka` (listener `EXTERNAL` `localhost:59092`) dan PostgreSQL dari 3-01 di `~/labs/db`
(port `55432`). Aplikasi Spring lab membuka port `58081`. Database khusus modul ini bernama `idpevent` (skema 7-05).
Semua percobaan memakai topik berawalan `lab-` dan group berawalan `g-`, jangan mengubah `order-events`.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi, terutama
blok `cat > ... <<'EOF'`. Jangan membocorkan `aset/solusi/` sebelum mentee mencoba. Dedup (7-05) dan offset (7-04)
sudah dibahas: rujuk, jangan diulang. Di 7-04 dan 7-05 record yang gagal diulang sepuluh kali lalu dilewati dengan satu
`ERROR ... exhausted`. Penyebab "kurang lebih lima detik" (terukur di modul ini, K1): 10 percobaan kali kurang lebih
500 ms, dan 500 ms itu `fetch.max.wait.ms`, bukan jeda backoff (bawaan `FixedBackOff(0, 9)`). Angka referensi (kurang
lebih): satu poison di partisi tunggal menahan record sehat di belakangnya 4 sampai 5 detik (bawaan) atau 7 sampai 8
detik (backoff 1, 2, 4 detik). `@RetryableTopic` menahannya kurang dari satu detik, tetapi poison selesai paling akhir.
`JejakLab`, `HasilController`, `ProduserController`, dan `DlqController` adalah alat ukur, bukan pola produksi.
`TODO(verify)`: klaim bahwa seluruh thread consumer tertahan oleh backoff (bukan hanya satu partisi) diuji sebagian
(K1, bagian Pendalaman).

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-06-retry-dan-dlq/aset
cd ~/labs/kafka && docker compose up -d --wait
cd ~/labs/db && docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "DROP DATABASE IF EXISTS idpevent WITH (FORCE)" -c "CREATE DATABASE idpevent"
docker compose exec -T db psql -U idp -d idpevent -v ON_ERROR_STOP=1 < $A/schema.sql
mkdir -p ~/labs/spring/7-06 && cd ~/labs/spring/7-06
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=checkout -d packageName=lab.idp.checkout -d dependencies=web,kafka,jdbc,postgresql -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/checkout/CheckoutApplicationTests.java
cp $A/awal/*.java src/main/java/lab/idp/checkout/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=checkout
spring.main.banner-mode=off
server.port=${APP_PORT:58081}

spring.kafka.bootstrap-servers=localhost:59092
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JacksonJsonSerializer

spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT}/idpevent
spring.datasource.username=${DB_USER:idp}
spring.datasource.password=${DB_PASSWORD}

spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JacksonJsonDeserializer
spring.kafka.consumer.properties.spring.json.value.default.type=lab.idp.checkout.EventEnvelope
spring.kafka.consumer.properties.spring.json.use.type.headers=false
spring.kafka.consumer.properties.spring.json.trusted.packages=lab.idp.checkout

spring.kafka.listener.ack-mode=manual_immediate
spring.kafka.listener.immediate-stop=true
spring.kafka.consumer.properties.partition.assignment.strategy=org.apache.kafka.clients.consumer.CooperativeStickyAssignor
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Properti sama dengan konfigurasi akhir 7-05 (dedup `unique` sudah bawaan di `PemrosesEvent`). Variabel dan fungsi bantu.
**Ketik ulang di tiap terminal baru** (`REPO` juga; `DB_PORT` kosong di `.env` berarti bawaan `55432`):
```
cd ~/labs/spring/7-06
export A=$REPO/modules/7-06-retry-dan-dlq/aset
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
export APP_PORT=58081
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
pe() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpevent -v ON_ERROR_STOP=1 "$@"); }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    curl -s -o /dev/null localhost:$APP_PORT && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "${2:-1}" --replication-factor 1 --bootstrap-server kafka:9092; }
kirim() { api "/kirim?topik=$1&jumlah=$2" -X POST | head -1; }
rusak() { echo 'k1|{bukan json' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic "$1" --reader-property parse.key=true --reader-property key.separator='|'; }
grup() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1"; }
dlq() { api "/dlq?topik=$1"; }
telat() { awk -v a="$1" -v b="$2" '$2==a {x=$4} $2==b {y=$4} END {print a "->" b " selisih_ms=" y-x}' diproses.txt; }
hasil() { pe -At -c "SELECT 'fulfillment='||count(*)||' order_unik='||count(DISTINCT order_id)||' dedup='||(SELECT count(*) FROM processed_event) FROM fulfillment"; }
kosong() { pe -q -c "TRUNCATE fulfillment, processed_event, status_pesanan RESTART IDENTITY"; rm -f diproses.txt; }
```
Pola tiap percobaan: `nyala` (tanpa consumer) menyalakan endpoint producer, `kirim` mengisi topik, lalu `nyala --lab.konsumen=true
--lab.topik=... --lab.group=... --lab.retry=...` menjalankan consumer di aplikasi yang sama. **Jangan** menjalankan `nyala`
di dalam pipa (`nyala | tail`): `mati` tidak akan menemukan prosesnya. `lab.retry` memilih penanganan error: `bawaan`
(tanpa bean), `blocking`, `dlq`, `topik`. `lab.gagal-order=o-00003` membuat order itu gagal (koma untuk beberapa),
`lab.gagal-sampai=N` membuatnya gagal N kali saja, `lab.gagal-jenis=permanen` mengganti jenis exception. Pakai nama
topik dan group baru tiap percobaan. Aplikasi butuh database hidup, bahkan sebagai producer.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-blocking-retry-dan-head-of-line.md`, `k2-backoff-dan-klasifikasi-exception.md`, `k3-dead-letter-publishing-recoverer.md`, `k4-retryable-topic-non-blocking.md`, `k5-triage-dlq-dan-redrive.md`, `k6-reset-offset-dan-replay.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Satu order di `order-events` selalu gagal karena data pelanggannya kosong. Consumer mengulangnya sepuluh kali, lalu
melewatinya. Di log hanya ada satu baris `ERROR`, dan order itu tidak pernah dipenuhi. Sebulan kemudian tim memperpanjang
jeda ulang supaya "lebih aman". Sejak itu satu order buruk menahan semua pesanan lain di partisinya selama menit-menit,
dashboard menunjukkan lag naik, dan tidak ada yang tahu record mana penyebabnya.

**Pertanyaan pemantik:** kalau satu record tidak bisa diproses, berapa lama ia boleh menahan record lain, ke mana
record itu pergi supaya tidak hilang diam-diam, dan bagaimana kamu memprosesnya lagi dengan aman sesudah penyebabnya
diperbaiki?

## Gambaran besar

```
 record ──► listener ──► gagal ──► DefaultErrorHandler: backoff 1s, 2s, 4s (partisi MENUNGGU)        K1, K2
                                       │ menyerah                    │ tidak-retryable: langsung       K2
                                       ▼                             ▼
                         DeadLetterPublishingRecoverer ──► <topik>.DLQ + header galat                K3
 alternatif: @RetryableTopic ──► <topik>-retry-1000, -2000, -4000 ──► .DLQ (partisi TIDAK menunggu)  K4
 operator: baca DLQ, kelompokkan per exception, perbaiki, redrive ke topik asal (dedup 7-05)         K5
 replay: reset offset group (tidak aktif) ke offset atau waktu tertentu                              K6
```
Retry tidak gratis. Retry blocking membayar dengan keterlambatan record lain, retry topic membayar dengan urutan, dan DLQ
membayar dengan pekerjaan operasional: seseorang harus membacanya. Modul ini mengukur harga ketiganya.

## Catatan mentor
TODO(mentor): cerita insiden nyata (satu poison pill menahan satu partisi berjam-jam, atau DLQ yang tidak pernah dibaca).

## Rujukan
- Dokumentasi Spring for Apache Kafka, bagian "Handling Exceptions" dan "Non-Blocking Retries". TODO(verify): URL
- Dokumentasi Kafka, tool `kafka-consumer-groups` (`--reset-offsets`). TODO(verify): URL
- Pola Dead Letter Channel (Enterprise Integration Patterns). TODO(verify): URL
