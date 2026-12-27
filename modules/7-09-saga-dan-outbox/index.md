---
id: 7-09
title: "Saga dan Transactional Outbox"
summary: Menerbitkan event ke Kafka tanpa dual-write yang bisa hilang atau bohong, lewat tabel outbox satu transaksi dengan data bisnis dan poller yang at-least-once, lalu merangkai checkout Order, Payment, Inventory sebagai saga koreografi dengan kompensasi.
track: 7
level: S
env: any
est_time: 300m
prereqs: [3-01, 4-08, 6-05, 7-03, 7-04, 7-05]
status: draft
---

# Saga dan Transactional Outbox

Folder modul: `modules/7-09-saga-dan-outbox/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, PostgreSQL, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan Docker Compose. Windows: pakai WSL2. Butuh Kafka
lab dari 7-01 (`~/labs/kafka`, listener `EXTERNAL` `localhost:59092`) dan PostgreSQL dari 3-01 (`~/labs/db`, port
`55432`). Aplikasi Spring lab membuka port `58081` (instance kedua di K4 memakai `58082`).

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi,
terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan `aset/solusi/` sebelum
mentee mencoba. Transaksi Spring sudah dibahas di 4-08 (K6 menyebut outbox: mulai dari sana), producer di 7-03,
consumer di 7-04, `processed_event` penuh di 7-05: jangan diulang. Aplikasi lab memuat versi minimal `processed_event`
supaya saga bisa jalan. Semua percobaan memakai topik berawalan `lab-` dan grup `g-`, jangan mengubah `order-events`.
`Outbox`, `SagaService`, dan alat uji (`--lab.dedup`, `--lab.gagal-tandai`, `--lab.lock`, `--lab.kunci`, `halt(137)`)
bukan pola produksi penuh. Angka referensi (kurang lebih): mode `langsung` gagal meninggalkan 1 event untuk order
yang tidak ada; `setelah` plus mati paksa meninggalkan order tanpa event; `outbox` selamat di keduanya; satu
kegagalan menandai menerbitkan 2 salinan dan `processed_event` menahan efeknya jadi 1 (tanpa itu 2 pembayaran);
dua poller tanpa lock menerbitkan 350 sampai 500 untuk 300 baris, dengan `SKIP LOCKED` tepat 300. `@Scheduled`
pada multi-instance dan ShedLock sudah diajarkan di 6-05 (K1, K5, K6); lab ini memakai `SKIP LOCKED` sebagai
alternatif yang dibandingkan (K4).

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-09-saga-dan-outbox/aset
cd ~/labs/kafka && docker compose up -d --wait
cd ~/labs/db && docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "DROP DATABASE IF EXISTS idpsaga WITH (FORCE)" -c "CREATE DATABASE idpsaga"
mkdir -p ~/labs/spring/7-09 && cd ~/labs/spring/7-09
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=checkout -d packageName=lab.idp.checkout -d dependencies=web,jdbc,kafka,postgresql -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/checkout/CheckoutApplicationTests.java
cp $A/awal/*.java src/main/java/lab/idp/checkout/
cp $A/awal/schema.sql src/main/resources/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=checkout
spring.main.banner-mode=off
server.port=${APP_PORT:58081}

spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT}/idpsaga
spring.datasource.username=${DB_USER:idp}
spring.datasource.password=${DB_PASSWORD}
spring.sql.init.mode=always

spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP:localhost:59092}
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JacksonJsonSerializer

spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JacksonJsonDeserializer
spring.kafka.consumer.properties.spring.json.value.default.type=lab.idp.checkout.EventEnvelope
spring.kafka.consumer.properties.spring.json.use.type.headers=false
spring.kafka.consumer.properties.spring.json.trusted.packages=lab.idp.checkout
spring.kafka.listener.ack-mode=manual_immediate
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Konfigurasi consumer sama dengan akhir 7-04 (commit manual per record). `schema.sql` membuat enam tabel saat aplikasi
start. Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga; `DB_PORT` kosong di `.env`
berarti bawaan `55432`):
```
cd ~/labs/spring/7-09
export A=$REPO/modules/7-09-saga-dan-outbox/aset
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
export APP_PORT=58081
S=src/main/java/lab/idp/checkout
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpsaga -qtA -v ON_ERROR_STOP=1 "$@"); }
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
mati2() { [ -n "$APP2" ] && kill $APP2 2>/dev/null && wait $APP2 2>/dev/null; APP2=; }
lagi() { mati2; java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=58082 "$@" > app2.log 2>&1 & APP2=$!; }
api() { local p=$1; shift; curl -s "$@" "localhost:$APP_PORT$p"; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "${2:-3}" --replication-factor 1 --bootstrap-server kafka:9092; }
jumlah() { kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s+0}'; }
urutan() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --timeout-ms 5000 --formatter-property print.partition=true 2>/dev/null | awk '{ match($0, /"orderId":"o-[0-9]+"/); o = substr($0, RSTART + 11, RLENGTH - 12); match($0, /"seq":[0-9]+/); print o, "p" substr($1, 11, 1), "seq" substr($0, RSTART + 6, RLENGTH - 6) }' | sort -s -k1,1; }
ulang() {
  mati; mati2
  pm < src/main/resources/schema.sql > /dev/null 2>&1
  pm -c "TRUNCATE orders, outbox, processed_event, pembayaran, reservasi RESTART IDENTITY" > /dev/null
  kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092 > /dev/null 2>&1
  for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep '^g-'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g > /dev/null; done
  while kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep -q '^lab-'; do sleep 1; done
  for t in order payment inventory; do buat lab-saga-$t > /dev/null; done
}
```
`ulang` mengosongkan tabel, menghapus topik `lab-*` dan grup `g-*`, lalu membuat tiga topik saga (`lab-saga-order`,
`lab-saga-payment`, `lab-saga-inventory`, masing-masing 3 partisi). `nyala` tanpa argumen menyalakan aplikasi tanpa
poller dan tanpa consumer. `--lab.poller=true` menyalakan poller outbox, `--lab.saga=true` menyalakan tiga consumer
saga. `/pesan` membuat order, `/ringkas` menghitung baris tabel. Ada `TODO(lab)` di `OrderService`, `OutboxPoller`,
dan `SagaService`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-dual-write.md`, `k2-transactional-outbox.md`, `k3-poller-dan-at-least-once.md`, `k4-poller-ganda.md`, `k5-urutan-per-agregat.md`, `k6-saga-koreografi.md` (semua [S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Checkout menyimpan order ke database lalu mengirim `OrderCreated` ke Kafka. Suatu malam database lambat dan
commit gagal: pembayaran tetap menerima event untuk order yang tidak ada. Minggu depan deploy mematikan aplikasi
tepat sesudah commit: order ada, event tidak pernah terbit, dan pelanggan menunggu selamanya. Tim menambah
retry di mana-mana, dan sekarang pembayaran kadang dobel. Lalu pembayaran ditolak bank, dan order harus
dibatalkan tanpa transaksi database yang membentang di tiga layanan.

**Pertanyaan pemantik:** database dan Kafka tidak bisa commit bersama. Kalau salah satu berhasil dan yang lain
gagal, apa yang harus tertulis di mana supaya tidak ada order tanpa event dan tidak ada event tanpa order?

## Gambaran besar

```
 layanan order                          Kafka                     layanan lain
 +--------------------------+  poller   +-------------+           +-----------------------+
 | satu transaksi lokal     |  (K3, K4) | lab-saga-   |  key      | consumer:             |
 |  INSERT orders           |---------->| order       |---------->|  processed_event      |
 |  INSERT outbox   (K2)    | baca,     | payment     |  (K5)     |  + efek bisnis        |
 +--------------------------+ kirim,    | inventory   |           |  + outbox berikutnya  |
  dual-write tanpa outbox     tandai    +-------------+           +-----------------------+
  rusak (K1)                                  saga: PaymentFailed -> order CANCELLED  (K6)
```
Kafka tidak ikut transaksi database. Outbox memindahkan masalah: yang atomik hanya dua tulisan ke database yang
sama. Mengirim ke Kafka menjadi pekerjaan terpisah yang boleh gagal dan diulang. Harganya: event bisa terbit lebih
dari sekali, jadi consumer harus idempotent.

## Catatan mentor
TODO(mentor): cerita insiden nyata (order tanpa event setelah deploy, atau outbox macet karena satu baris racun).

## Rujukan
- Pola "Transactional outbox" dan "Saga" (microservices.io). TODO(verify): URL
- Dokumentasi Apache Kafka, bagian Design (message delivery semantics). TODO(verify): URL
- Dokumentasi PostgreSQL, `SELECT ... FOR UPDATE ... SKIP LOCKED` (bagian "The Locking Clause"). TODO(verify): URL
- [B] Debezium (change data capture dari WAL) sebagai pengganti poller. TODO(verify): URL
