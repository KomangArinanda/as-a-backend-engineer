---
id: 7-05
title: "Idempotent Consumer: Dedup di Transaksi yang Sama"
summary: Membuat consumer Kafka aman terhadap duplikat at-least-once dengan tabel processed_event yang UNIQUE, ditulis dalam transaksi database yang sama dengan efek bisnis dan di-ack sesudah commit, lalu membuktikan celahnya (race, dedup terpisah, retensi) dan kapan idempotensi alami cukup.
track: 7
level: W
env: any
est_time: 300m
prereqs: [3-01, 4-08, 7-03, 7-04]
status: draft
---

# Idempotent Consumer: Dedup di Transaksi yang Sama

Folder modul: `modules/7-05-idempotent-consumer/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, PostgreSQL, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan Docker Compose. Windows: pakai WSL2. Butuh
Kafka lab dari 7-01 di `~/labs/kafka` (listener `EXTERNAL` `localhost:59092`) dan PostgreSQL dari 3-01 di `~/labs/db`
(port `55432`). Aplikasi Spring lab membuka port `58081`. Database khusus modul ini bernama `idpevent`. Semua
percobaan memakai topik berawalan `lab-` dan group berawalan `g-`, jangan mengubah `order-events`.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa indentasi,
terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan `aset/solusi/` sebelum mentee
mencoba. Consumer group, offset, dan `acknowledge()` sudah dibahas di 7-04, transaksi dan propagation di 4-08: jangan
diulang, rujuk. `JejakLab` adalah alat ukur (mencatat pengiriman ke `diproses.txt`, bisa mematikan JVM paksa), bukan
pola produksi. Angka referensi (kurang lebih): mati paksa pada record ke-7 sesudah commit tanpa dedup menghasilkan
`fulfillment=21` dan `total_amount=427000` (seharusnya 410000), dengan dedup `fulfillment=20`. Dedup terpisah dengan
satu order yang selalu gagal menghasilkan `fulfillment=4 dedup=5` (satu event hilang), satu transaksi menghasilkan `4`
dan `4`. Satu baris `ERROR ... exhausted` per order gagal dan percobaan ulang tanpa jeda berasal dari
`DefaultErrorHandler` bawaan (7-04 K3), yang diganti di 7-06. `TODO(verify)`: apa persisnya yang ditunggu
`INSERT ... ON CONFLICT` pada transaksi kedua (di lab terlihat `wait_event=transactionid`).

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-05-idempotent-consumer/aset
cd ~/labs/kafka && docker compose up -d --wait
cd ~/labs/db && docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "DROP DATABASE IF EXISTS idpevent WITH (FORCE)" -c "CREATE DATABASE idpevent"
docker compose exec -T db psql -U idp -d idpevent -v ON_ERROR_STOP=1 < $A/schema.sql
mkdir -p ~/labs/spring/7-05 && cd ~/labs/spring/7-05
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
Blok properti Kafka sama dengan konfigurasi akhir 7-04. Properti `lab.dedup` belum ada: nilai bawaannya `tanpa`
sampai langkah 7 tugas mandiri. Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga;
`DB_PORT` kosong di `.env` berarti bawaan `55432`):
```
cd ~/labs/spring/7-05
export A=$REPO/modules/7-05-idempotent-consumer/aset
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
ganda() { api "/kirim-ganda?topik=$1&jumlah=$2&salinan=${3:-2}" -X POST | head -1; }
grup() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1"; }
hitung() { echo "total=$(wc -l < diproses.txt | tr -d ' ') unik=$(cut -d' ' -f1 diproses.txt | sort -u | wc -l | tr -d ' ') ganda=$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')"; }
hasil() { pe -At -c "SELECT 'fulfillment='||count(*)||' order_unik='||count(DISTINCT order_id)||' total_amount='||coalesce(sum(amount),0)||' dedup='||(SELECT count(*) FROM processed_event)||' status='||(SELECT count(*) FROM status_pesanan) FROM fulfillment"; }
kosong() { pe -q -c "TRUNCATE fulfillment, processed_event, status_pesanan RESTART IDENTITY"; rm -f diproses.txt; }
```
Pola tiap percobaan: `nyala` (tanpa consumer) menyalakan endpoint producer, `kirim` atau `ganda` mengisi topik, lalu
`nyala --lab.konsumen=true --lab.topik=... --lab.group=... --lab.dedup=...` menjalankan consumer di aplikasi yang sama.
`hasil` membaca efek dari database: ia sumber kebenaran, `hitung` hanya menghitung pengiriman. Selalu pakai nama topik
dan group baru: nama topik yang baru dihapus belum bisa dibuat lagi selama beberapa detik. Aplikasi butuh database
hidup, bahkan sebagai producer.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-duplikasi-dan-efek-ganda.md`, `k2-kunci-dedup-dan-processed-event.md`, `k3-satu-transaksi-dan-ack-sesudah-commit.md`, `k4-race-antar-consumer.md`, `k5-retensi-dan-pembersihan-tabel-dedup.md`, `k6-idempotensi-alami.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Setelah satu pod `fulfillment` restart, finance menemukan tiga order dengan dua baris pengiriman dan tagihan ganda.
Tim menambah pengecekan "sudah diproses?" di Redis. Sebulan kemudian satu order tidak pernah dipenuhi dan tidak ada
error di log. Saat dua pod menerima salinan event yang sama dalam selisih milidetik, kedua pod mengirim barang.

**Pertanyaan pemantik:** kalau pesan bisa datang lebih dari sekali, di mana tepatnya "sudah pernah" dicatat supaya
efek terjadi sekali, tidak hilang, dan tidak ganda, dan apa yang harus commit bersama apa?

## Gambaran besar

```
 record dari Kafka ──► BEGIN ──► INSERT processed_event ON CONFLICT DO NOTHING ──► 0 baris? lewati   K2
                         │                                   │ 1 baris (baru)
                         │                                   ▼
                         │                        tulis efek bisnis (fulfillment)                    K3
                         ▼                                   │
                      COMMIT ◄───────────────────────────────┘ ──► acknowledge()
 dua transaksi untuk event sama: UNIQUE membuat yang kedua menunggu atau lewat                       K4
 baris dedup dihapus berkala, retensinya lebih panjang dari jendela replay                           K5
 efek absolut dan berkunci alami tidak perlu tabel dedup                                             K6
```
Kafka menjamin record tidak hilang, bukan tidak ganda. Jaminan "efek sekali" dibangun di consumer, dari tiga bahan:
kunci peristiwa yang stabil (`eventId`), batasan `UNIQUE` di database, dan satu transaksi untuk catatan dan efek.

## Catatan mentor
TODO(mentor): cerita insiden nyata (order dikirim dua kali setelah deploy, atau event hilang karena dedup di Redis).

## Rujukan
- Dokumentasi PostgreSQL, bagian `INSERT` (`ON CONFLICT`) dan Concurrency Control. TODO(verify): URL
- Dokumentasi Spring for Apache Kafka, bagian "Committing Offsets" dan "Handling Exceptions". TODO(verify): URL
- Pola Idempotent Receiver (Enterprise Integration Patterns). TODO(verify): URL
