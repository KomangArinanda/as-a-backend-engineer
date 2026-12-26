---
id: 7-08
title: "Observability Kafka"
summary: Membaca dan memantau kesehatan consumer Kafka (consumer lag per partisi lewat CLI dan Kafka UI, metrik Micrometer lewat Actuator, alert ambang lag tanpa Prometheus) dan melacak satu event dari producer ke consumer dengan correlation id di header record dan MDC.
track: 7
level: W
env: any
est_time: 270m
prereqs: [6-04, 7-03, 7-04]
status: draft
---

# Observability Kafka

Folder modul: `modules/7-08-observability-kafka/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan Docker Compose. Windows: pakai
WSL2. Butuh Kafka lab dari 7-01 di `~/labs/kafka` (listener `EXTERNAL` `localhost:59092`, Kafka UI di
`localhost:58085`). Aplikasi Spring lab membuka port `58081` (producer) dan `58082` (consumer). Belum ada
database. Semua topik lab berawalan `lab-`, jangan menyentuh `order-events`.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
`aset/solusi/` sebelum mentee mencoba. Mentee dianggap sudah paham consumer group, offset, dan commit
dari 7-04 (ack manual, rebalance, `max.poll.interval.ms` tidak diulang di sini). `Penerima` hanya alat
uji. Mentee dianggap sudah lulus 6-04: Actuator dan `exposure.include` (K1), MDC dan filter `traceId` (K3),
log terstruktur (K4), Micrometer counter/timer dan kardinalitas tag (K5), alert (K6). Modul ini tidak
mengulangnya, hanya menambah sisi Kafka. Temuan nyata saat modul diuji
(jadikan bahan cek pemahaman): (1) grup yang belum pernah commit menampilkan `-` di `CURRENT-OFFSET`
dan `LAG`, bukan `0` (K1). (2) `records.lag.max` bertahan di nilai puncak kurang lebih satu menit
setelah lag habis, lalu `NaN` (K3). (3) satu thread listener membaca partisi bergantian, jadi lag
antarpartisi berbeda walau trafik rata (K2). `TODO(verify)`: nama menu Kafka UI hanya diuji lewat
API-nya, bukan lewat layar.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-08-observability-kafka/aset
cd ~/labs/kafka && docker compose up -d --wait
mkdir -p ~/labs/spring/7-08 && cd ~/labs/spring/7-08
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=checkout -d packageName=lab.idp.checkout -d dependencies=web,kafka,actuator -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/checkout/CheckoutApplicationTests.java
cp $A/awal/*.java src/main/java/lab/idp/checkout/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=checkout
spring.main.banner-mode=off
server.port=${APP_PORT:58081}

spring.kafka.bootstrap-servers=localhost:59092
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JacksonJsonSerializer
# commit lebih sering (tiap 20 record) supaya lag di CLI bergerak halus, lihat K1
spring.kafka.consumer.max-poll-records=20
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JacksonJsonDeserializer
spring.kafka.consumer.properties.spring.json.value.default.type=lab.idp.checkout.EventEnvelope
spring.kafka.consumer.properties.spring.json.use.type.headers=false
spring.kafka.consumer.properties.spring.json.trusted.packages=lab.idp.checkout
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):
```
cd ~/labs/spring/7-08
export A=$REPO/modules/7-08-observability-kafka/aset
export APP_PORT=58081 APP_PORT_C=58082
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
bangun() { ./mvnw -q -DskipTests compile; }
tunggu() { for i in $(seq 90); do curl -s -o /dev/null localhost:$1 && return 0; sleep 1; done; return 1; }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
matiC() { [ -n "$APPC" ] && kill $APPC 2>/dev/null && wait $APPC 2>/dev/null; APPC=; }
nyala() { mati; java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication "$@" > app.log 2>&1 & APP=$!; tunggu $APP_PORT && echo "producer siap" || echo "gagal, lihat app.log"; }
nyalaC() { matiC; java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$APP_PORT_C --lab.consumer=true "$@" > consumer.log 2>&1 & APPC=$!; tunggu $APP_PORT_C && echo "consumer siap" || echo "gagal, lihat consumer.log"; }
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
apiC() { local p=$1; shift; curl -s "$@" "localhost:$APP_PORT_C$p"; }
lag() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1"; }
baca() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --max-messages "$2" --timeout-ms 15000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.headers=true 2>/dev/null; }
```
Ada dua aplikasi dari kode yang sama: **producer** (port 58081, `app.log`) dan **consumer** (port 58082,
`consumer.log`, aktif karena `--lab.consumer=true`). Kamu bisa mematikan consumer sementara producer
tetap mengirim, dan log keduanya terpisah (itu yang dilacak di K5). `nyala` dan `nyalaC` meneruskan argumen
ke Spring (mis. `nyalaC --lab.topik=lab-lag --lab.group=pemroses`). Kalau kamu mengubah kode, jalankan
`bangun` dulu, lalu nyalakan ulang. `mati` hanya mematikan aplikasi dari terminal yang sama: kalau perilaku
aneh, cek `lsof -i :58081 -i :58082` untuk proses lama.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-consumer-lag.md`, `k2-lag-per-partisi.md`, `k3-metrik-micrometer.md`, `k4-alert-lag.md`, `k5-correlation-id-header-mdc.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim support bilang konfirmasi order terlambat sekitar dua puluh menit. Dashboard aplikasi hijau, tidak
ada error di log consumer, CPU normal. Satu jam kemudian konfirmasi tiba sekaligus. Tidak ada yang tahu
sejak kapan consumer tertinggal, partisi mana yang tertinggal, atau event mana yang berasal dari request
yang mana. Log producer dan log consumer tidak punya satu pun kata yang sama.

**Pertanyaan pemantik:** dari mana kamu tahu consumer tertinggal sebelum pelanggan yang memberi tahu,
dan bagaimana kamu mengikuti satu event dari request yang membuatnya sampai baris log yang memprosesnya?

## Gambaran besar

```
 request ─► producer ─► topic (3 partisi) ─► consumer group ─► efek bisnis
   │  X-Correlation-Id     LOG-END-OFFSET        CURRENT-OFFSET (commit)
   │  header record ───────────────────────────────► MDC ► log consumer        (K5)
   └─ log producer                          lag = LOG-END − CURRENT per partisi (K1, K2)
 broker   ─► kafka-consumer-groups, Kafka UI     (sisi broker: tetap ada walau consumer mati)
 aplikasi ─► Micrometer ─► /actuator/metrics     (sisi aplikasi: hilang bersama aplikasi)  (K3)
 skrip    ─► ambang + tren + "tidak tahu" ─► alert                                         (K4)
```
Lag adalah selisih dua angka yang sudah ada di broker. Metrik dan alert hanya cara membacanya
terus-menerus. Trace adalah cara membaca perjalanan satu event, bukan satu angka.

## Catatan mentor
TODO(mentor): cerita insiden nyata (consumer macet diam-diam, alert yang tidak pernah bunyi, atau event
yang tidak bisa dilacak karena log kedua sisi tidak punya id bersama).

## Rujukan
- Dokumentasi Apache Kafka, bagian Monitoring dan alat `kafka-consumer-groups`. TODO(verify): URL
- Dokumentasi Spring for Apache Kafka, bagian "Monitoring" dan "Micrometer Native Metrics". TODO(verify): URL
- Dokumentasi Spring Boot, bagian Actuator Metrics. TODO(verify): URL
