---
id: 7-04
title: "Consumer: Group, Offset, Rebalance, dan Shutdown Rapi"
summary: Membangun consumer Spring Kafka yang tahu kapan offset di-commit (auto vs manual, AckMode), berbagi partisi lewat consumer group dan concurrency, selamat dari rebalance dan max.poll.interval.ms, dan berhenti tanpa menggandakan atau menghilangkan record.
track: 7
level: W
env: any
est_time: 300m
prereqs: [7-02, 7-03]
status: draft
---

# Consumer: Group, Offset, Rebalance, dan Shutdown Rapi

Folder modul: `modules/7-04-consumer-group-offset-dan-rebalance/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan Docker Compose. Windows: pakai
WSL2. Butuh Kafka lab dari 7-01 di `~/labs/kafka` (listener `EXTERNAL` `localhost:59092`, topik
`order-events` 3 partisi, kosong). Aplikasi Spring lab membuka port `58081` (instance kedua di K4 dan K5
memakai `58082`). Belum ada database: dedup consumer baru di 7-05, retry dan DLQ di 7-06, lag dan metrik di 7-08.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
`aset/solusi/` sebelum mentee mencoba. Partisi dan key sudah dibahas di 7-02, producer di 7-03: jangan
diulang. Semua percobaan memakai topik berawalan `lab-`, jangan mengubah `order-events`. Percobaan K2 sampai
K6 memakai `JejakLab` (alat ukur: mencatat tiap record yang selesai ke `diproses.txt` dan bisa mematikan JVM
paksa). Ini alat uji, bukan pola produksi. Angka referensi (kurang lebih): `concurrency` 1/3/5 pada 3 partisi
dan 60 record x 100 ms menghabiskan 6400/2600/2600 ms; mati paksa pada record ke-7 menghasilkan 7 record
ganda (`BATCH`, `MANUAL`, auto-commit) atau 1 (`RECORD`, `MANUAL_IMMEDIATE`); `ack` sebelum proses menghilangkan
1 record; `max.poll.interval.ms` terlampaui membuat consumer berputar di 5 record yang sama; `SIGTERM` tanpa
`immediate-stop` menunggu seluruh batch (kurang lebih 18 detik untuk 80 record x 250 ms). `TODO(verify)`:
klien referensi memakai `group.protocol=classic` secara bawaan (terlihat di `app.log`). Kapan protokol
`consumer` (KIP-848) layak dipakai belum diuji.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-04-consumer-group-offset-dan-rebalance/aset
cd ~/labs/kafka && docker compose up -d --wait
mkdir -p ~/labs/spring/7-04 && cd ~/labs/spring/7-04
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=checkout -d packageName=lab.idp.checkout -d dependencies=web,kafka -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/checkout/CheckoutApplicationTests.java
cp $A/awal/*.java src/main/java/lab/idp/checkout/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=checkout
spring.main.banner-mode=off
server.port=${APP_PORT:58081}

spring.kafka.bootstrap-servers=localhost:59092
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JacksonJsonSerializer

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
Blok properti consumer sama dengan konfigurasi akhir 7-03 (`ErrorHandlingDeserializer`, tipe tetap, trusted
packages sendiri). Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):
```
cd ~/labs/spring/7-04
export A=$REPO/modules/7-04-consumer-group-offset-dan-rebalance/aset
export APP_PORT=58081
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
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
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "${2:-1}" --replication-factor 1 --bootstrap-server kafka:9092; }
kirim() { api "/kirim?topik=$1&jumlah=$2" -X POST | head -1; }
grup() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1"; }
hitung() { echo "total=$(wc -l < diproses.txt | tr -d ' ') unik=$(cut -d' ' -f1 diproses.txt | sort -u | wc -l | tr -d ' ') ganda=$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')"; }
```
Pola tiap percobaan: `nyala` (tanpa consumer) lalu `kirim <topik> <jumlah>` mengisi topik, lalu
`nyala --lab.konsumen=true --lab.topik=... --lab.group=...` menjalankan consumer di aplikasi yang sama.
`lagi` menyalakan instance kedua di port `58082` tanpa kompilasi ulang, jadi `nyala` harus sudah pernah jalan.
Sampai di sini consumer belum meng-commit apa pun saat `ack-mode` manual: ada `TODO(lab)` di `PemrosesPesanan`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-consumer-group-dan-concurrency.md`, `k2-offset-dan-commit.md`, `k3-ack-mode-dan-ack-manual.md`, `k4-rebalance.md`, `k5-poll-loop-dan-timeout.md`, `k6-shutdown-rapi.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Layanan `pembayaran` membaca `order-events`. Setelah deploy, beberapa order dibayar dua kali dan satu order
tidak pernah dibayar. Malamnya consumer terus berputar di lima order yang sama tanpa maju, tanpa error yang
menyolok. Saat tim memasang instance kedua, pembayaran berhenti beberapa detik. Saat orkestrator
menghentikan container, sebagian order diproses ulang.

**Pertanyaan pemantik:** kapan tepatnya Kafka tahu sebuah record "sudah selesai diproses", siapa yang
memberi tahu, dan apa yang terjadi di antara kedua momen itu kalau consumer mati, lambat, atau diganti?

## Gambaran besar

```
 topik (3 partisi)      consumer group "pembayaran"          siklus tiap consumer
 p0 ──────────────►  consumer A, thread 1  ┐   poll() -> proses -> commit offset      K2, K3
 p1 ──────────────►  consumer A, thread 2  ├─  satu partisi hanya dipegang satu       K1
 p2 ──────────────►  consumer B            ┘   consumer per group
                      consumer masuk, mati, atau terlalu lama di luar poll() -> rebalance   K4, K5
                      berhenti dengan rapi: selesaikan record, commit, keluar dari group    K6
```
Offset yang ter-commit adalah satu-satunya ingatan Kafka tentang kemajuan sebuah group. Semua kasus ganda
atau hilang lahir dari jarak antara "selesai diproses" dan "ter-commit".

## Catatan mentor
TODO(mentor): cerita insiden nyata (order dobel setelah rolling deploy, atau consumer berputar karena
`max.poll.interval.ms`).

## Rujukan
- Dokumentasi Apache Kafka, bagian Consumer Configs dan Design (consumer position, rebalance). TODO(verify): URL
- Dokumentasi Spring for Apache Kafka, bagian "Message Listener Containers" dan "Committing Offsets". TODO(verify): URL
