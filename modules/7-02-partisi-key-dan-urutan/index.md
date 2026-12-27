---
id: 7-02
title: "Partisi, Key, Jaminan Urutan, dan Hot Partition"
summary: Memahami bagaimana key menjadi nomor partisi (murmur2), kenapa urutan hanya terjaga dalam satu partisi, apa dampak menambah partisi, cara memilih key dan mendeteksi hot partition, serta hubungan jumlah partisi dengan paralelisme consumer.
track: 7
level: W
env: any
est_time: 300m
prereqs: [7-01]
status: draft
---

# Partisi, Key, Jaminan Urutan, dan Hot Partition

Folder modul: `modules/7-02-partisi-key-dan-urutan/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan Kafka mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, dan Docker Compose. Windows:
pakai WSL2. Butuh Kafka lab dari 7-01 yang hidup di `~/labs/kafka` (listener `EXTERNAL`
`localhost:59092`, topik `order-events` 3 partisi). Aplikasi Spring lab membuka port `58081`. Kalau `order-events` belum ada (mis. sesudah `down -v`): `kc kafka-topics.sh --create --if-not-exists --topic order-events --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092`.
Modul ini belum memakai database. Unduhan Maven pertama bisa makan beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
`aset/solusi/` dan `aset/breakit/` sebelum mentee mencoba. Producer penuh (`acks`, idempotence,
serializer) dibahas di 7-03: di sini `KafkaTemplate` dipakai seminimal mungkin. Topik lab
berawalan `latihan-` dan `lab-`, jangan mengubah `order-events`. Koreksi terhadap draf slide
Week 6: (1) draf bilang key yang sama "pasti" satu partisi. Itu benar hanya selama jumlah
partisi tetap (K3). (2) Draf menyebut "lebih banyak partisi = lebih cepat" tanpa batas dan biaya
(K5). (3) Producer yang sedang jalan baru melihat partisi baru setelah `metadata.max.age.ms`
(K3, Break-it 1). `TODO(verify)`: rincian partitioner untuk key `null` (sticky dan adaptive) di
versi referensi.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi dua variabel versi dari tabel README.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-02-partisi-key-dan-urutan/aset
cd ~/labs/kafka && docker compose up -d --wait
mkdir -p ~/labs/spring/7-02 && cd ~/labs/spring/7-02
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
EOF
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):
```
cd ~/labs/spring/7-02
export A=$REPO/modules/7-02-partisi-key-dan-urutan/aset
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
partisi() { curl -s "localhost:$APP_PORT/partisi?key=$1&n=$2"; echo; }
baca() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --max-messages "$2" --timeout-ms 15000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true 2>/dev/null; }
```
Cek cepat: `nyala && partisi o1 3` mencetak `key=o1 murmur2=-1005388381 partisi=1`, lalu `mati`.
Kalau `app siap` muncul tetapi perilaku aneh, pastikan tidak ada aplikasi lama di port `58081`
(`lsof -i :58081`): `nyala` tidak tahu soal proses dari terminal lain.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-key-ke-partisi.md`, `k2-urutan-satu-partisi.md`, `k3-menambah-partisi.md`, `k4-memilih-key-dan-hot-partition.md`, `k5-partisi-dan-paralelisme.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Event order `CREATED`, `PAID`, `SHIPPED` harus diproses berurutan. Tim menaikkan partisi dari 3 ke
6 karena consumer kewalahan, dan sejak itu `SHIPPED` sesekali diproses sebelum `PAID`. Di sisi
lain, satu partisi selalu penuh sementara dua lainnya santai, padahal "key-nya sudah benar".
Tidak ada error di Kafka.

**Pertanyaan pemantik:** kalau Kafka hanya menjamin urutan di satu partisi, apa yang sebenarnya
menentukan record mana masuk partisi mana, dan apa yang berubah saat jumlah partisi berubah?

## Gambaran besar

```
 event ─► key ─► murmur2(bytes) ─► toPositive ─► % jumlahPartisi ─► partisi p     K1
                                                      │ K3: pembagi berubah, key pindah
   key null: tersebar per batch (K2)          p0 | p1 | p2 ...  urutan hanya di dalam satu partisi (K2)
   kelompok key terlalu besar: hot partition (K4)   1 partisi : 1 consumer per group (K5)
```
Satu rumus menghubungkan key ke partisi. Semua jaminan urutan, sebaran beban, dan paralelisme
turun dari rumus itu dan dari jumlah partisi.

## Catatan mentor
TODO(mentor): cerita insiden nyata (partisi dinaikkan lalu urutan kacau, atau satu partisi
penuh karena key yang salah).

## Rujukan
- Dokumentasi Apache Kafka, "Documentation", bagian Design (partitioning, producer) dan
  Operations (menambah partisi). TODO(verify): URL
- Dokumentasi Spring for Apache Kafka, bagian "Sending Messages". TODO(verify): URL
