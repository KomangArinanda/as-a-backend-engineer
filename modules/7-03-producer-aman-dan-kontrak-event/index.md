---
id: 7-03
title: "Producer Aman dan Kontrak Event"
summary: Membuat producer yang tidak diam-diam kehilangan atau menggandakan event (acks, idempotence, batching, delivery semantics) dan menetapkan kontrak event (envelope, serializer JSON, ErrorHandlingDeserializer, trusted packages, evolusi skema).
track: 7
level: W
env: any
est_time: 300m
prereqs: [7-01, 7-02]
status: draft
---

# Producer Aman dan Kontrak Event

Folder modul: `modules/7-03-producer-aman-dan-kontrak-event/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan Docker Compose. Windows: pakai
WSL2. Butuh Kafka lab dari 7-01 di `~/labs/kafka` (listener `EXTERNAL` `localhost:59092`, topik
`order-events` 3 partisi, kosong). Aplikasi Spring lab membuka port `58081` (consumer uji di
`uji.sh` memakai `58082` sebentar). Belum ada database: dedup di consumer baru di 7-05. Kalau `order-events` belum ada (mis. sesudah `down -v`): `kc kafka-topics.sh --create --if-not-exists --topic order-events --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092`.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
`aset/solusi/` sebelum mentee mencoba. Partisi dan key sudah dibahas di 7-02, jangan diulang. Consumer
group, offset, dan ack dibahas di 7-04: `PenerimaLab` di sini hanya alat uji. Producer yang mem-publish
setelah commit database (outbox) dibahas di 7-09. Topik lab berawalan `latihan-` dan `lab-`, jangan
mengubah `order-events`. **Peringatan disk:** consumer tanpa `ErrorHandlingDeserializer` menulis
ratusan MB log dalam hitungan detik (Break-it 1). Pastikan mentee mematikan aplikasi segera dan
menghapus `app.log`. Koreksi terhadap draf slide Week 6: (1) draf menyiratkan `acks=all` dan idempotence
harus dinyalakan. Klien referensi sudah menyalakannya secara bawaan (K1, K2). (2) `min.insync.replicas`
tidak bisa diuji di node tunggal: nilai di atas jumlah replika tidak menolak apa pun (K1). (3) Spring Boot
referensi membawa Jackson 3, jadi serializer yang dipakai `JacksonJsonSerializer`, bukan `JsonSerializer`
(K4). `TODO(verify)`: alasan persis `min.insync.replicas=2` pada replication factor 1 tidak menolak
`acks=all`.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-03-producer-aman-dan-kontrak-event/aset
cd ~/labs/kafka && docker compose up -d --wait
mkdir -p ~/labs/spring/7-03 && cd ~/labs/spring/7-03
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=checkout -d packageName=lab.idp.checkout -d dependencies=web,kafka -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/checkout/CheckoutApplicationTests.java
S=src/main/java/lab/idp/checkout
cp $A/awal/*.java $S/
cat > src/main/resources/application.properties <<'EOF'
spring.application.name=checkout
spring.main.banner-mode=off
server.port=${APP_PORT:58081}

spring.kafka.bootstrap-servers=localhost:59092
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JacksonJsonSerializer
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):
```
cd ~/labs/spring/7-03
export A=$REPO/modules/7-03-producer-aman-dan-kontrak-event/aset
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
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
isi() { kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s+0}'; }
baca() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --max-messages "$2" --timeout-ms 15000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.headers=true 2>/dev/null; }
```
Sampai di sini producer sudah mengirim amplop v1 (`/kirim`). Consumer, versi 2, dan versi 3 belum ada:
itu bagian tugas mandiri (`TODO(lab)` di `EventEnvelope`). `nyala` hanya mematikan aplikasi dari terminal yang
sama: kalau perilaku aneh, cek `lsof -i :58081` untuk proses lama. `isi` menjumlahkan offset akhir
tiap partisi, jadi menghitung record yang masuk topik (bukan yang sudah dibaca consumer).

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-acks-dan-delivery.md`, `k2-idempotent-producer.md`, `k3-batching-dan-latensi.md`, `k4-envelope-dan-serializer.md`, `k5-error-handling-deserializer.md`, `k6-evolusi-skema.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Dashboard checkout bilang 100% event `OrderCreated` terkirim, tetapi laporan keuangan kurang
beberapa order. Pekan lalu broker restart dan laporan sempat memuat order dobel. Hari ini satu
pesan rusak di `order-events` membuat consumer berhenti dan disk penuh oleh log. Tim lain
menambahkan satu field di event dan layanan pembayaran jatuh. Tidak ada bug di logika bisnis.

**Pertanyaan pemantik:** apa yang sebenarnya dijanjikan `send()` yang sukses, dan apa yang harus
disepakati antara producer dan consumer supaya event tetap bisa dibaca saat salah satunya berubah?

## Gambaran besar

```
 OrderCreatedEvent ─► EventEnvelope ─► serializer ─► [batch: linger, batch.size] ─► broker
   (bisnis)            eventId, type,     JSON          K3                           acks     K1
                       version, occurredAt K4                                        idempotence K2
 broker ─► deserializer ─► ErrorHandlingDeserializer ─► listener ─► baca payload per version
            trusted packages (K5)                         evolusi skema: tambah field aman, ubah tipe tidak (K6)
```
Sisi producer menentukan apa yang hilang atau ganda (K1 sampai K3). Sisi kontrak menentukan apakah
pembaca tetap hidup saat bentuk event berubah (K4 sampai K6).

## Catatan mentor
TODO(mentor): cerita insiden nyata (event hilang karena `acks=0`, order dobel karena retry, atau
poison pill yang menghentikan consumer).

## Rujukan
- Dokumentasi Apache Kafka, bagian Producer Configs dan Design (message delivery semantics). TODO(verify): URL
- Dokumentasi Spring for Apache Kafka, bagian "Serialization, Deserialization, and Message Conversion"
  dan "Handling Exceptions". TODO(verify): URL
