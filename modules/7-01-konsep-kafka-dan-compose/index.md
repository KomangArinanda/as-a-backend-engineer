---
id: 7-01
title: "Konsep Kafka, Compose KRaft, dan Keputusan Broker"
summary: Memahami Kafka sebagai commit log (topic, partisi, offset, broker), menjalankan satu node KRaft lewat Docker Compose dengan listener INTERNAL dan EXTERNAL, mendiagnosis advertised listeners yang salah, dan menulis ADR RabbitMQ vs Kafka.
track: 7
level: W
env: any
est_time: 300m
prereqs: [3-01]
status: draft
---

# Konsep Kafka, Compose KRaft, dan Keputusan Broker

Folder modul: `modules/7-01-konsep-kafka-dan-compose/`. Setiap berkas maksimal 200 baris.
Versi Kafka dan image UI mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan Docker Compose (dari 3-01), `curl`, dan `nc`.
Windows: pakai WSL2. Modul ini belum memakai Java atau database. Image pertama bisa makan beberapa
menit. Modul ini **menetapkan konvensi lab Track 7**, dan semua modul 7-xx memakainya:

| Hal | Nilai |
|---|---|
| Folder Compose | `~/labs/kafka`, project `idpkafka`, service `kafka` dan `kafka-ui` |
| Listener | `INTERNAL` `kafka:9092` (antar container), `EXTERNAL` `localhost:59092` (host, aplikasi Spring) |
| Kafka UI | `localhost:58085` |
| Topik lab | `order-events` (domain checkout: `OrderCreatedEvent`, `eventId`, `orderId`) |
| Database (7-05 dst.) | PostgreSQL dari 3-01 di `~/labs/db`, aplikasi Spring lab di port `58081` |

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi. Mentee menulis `compose.yaml` lab sendiri. Jangan beri `aset/compose.yaml` sebelum ia
mencoba (itu acuan mentor). Koreksi terhadap draf slide Week 6: (1) `ADVERTISED_LISTENERS=localhost`
tidak terjangkau dari container lain, termasuk Kafka UI (K4, Break-it 1). (2) Konfigurasi node
tunggal butuh controller quorum voters yang konsisten dan replication factor 1 untuk topik internal
(K3, Break-it 2). (3) `version: '3.8'` usang (K3). (4) Versi image pindah ke README, dan `latest`
tidak dipakai. (5) Slogan "dumb broker, smart consumer" dan "jutaan pesan per detik" bukan hasil
pengukuran (K1). `TODO(verify)`: README belum punya baris versi untuk image Kafka UI
(`ghcr.io/kafbat/kafka-ui`). Draf memakai `provectuslabs/kafka-ui`. Pilihan fork ini perlu
dikonfirmasi maintainer.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Latihan konsep (K1 sampai K4) memakai Compose kecil di
`~/labs/kafka-latihan`. Lab sesungguhnya nanti di `~/labs/kafka`.
```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/7-01-konsep-kafka-dan-compose/aset
export KAFKA_TAG=<isi dari README, baris Apache Kafka>
docker info > /dev/null && echo "docker siap"
mkdir -p ~/labs/kafka-latihan && cd ~/labs/kafka-latihan
cp $A/latihan.yaml compose.yaml
echo "KAFKA_TAG=$KAFKA_TAG" > .env
docker compose up -d --wait
```
Fungsi bantu. **Ketik ulang di tiap terminal baru** (`kc` menjalankan alat CLI Kafka di dalam
container `kafka`):
```
cd ~/labs/kafka-latihan
kc() { docker compose exec -T kafka /opt/kafka/bin/"$@"; }
```
Cek cepat: `kc kafka-topics.sh --list --bootstrap-server kafka:9092` tidak mencetak error (daftar
kosong itu wajar).

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-log-bukan-antrean.md`, `k2-topic-partisi-offset.md`, `k3-kraft-dan-compose.md`, `k4-listener-dan-advertised.md`, `k5-adr-rabbitmq-vs-kafka.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Checkout menyimpan order, lalu pembayaran, stok, dan notifikasi harus bereaksi. Memanggil tiga
service lewat HTTP berarti checkout ikut lambat atau gagal kalau salah satunya mati. Tim memilih
broker pesan. Satu orang bilang "pakai RabbitMQ, sudah dipakai di tim sebelah", yang lain bilang
"pakai Kafka, bisa diputar ulang". Kafka pun baru jalan di laptop setelah dua jam, dan aplikasinya
tetap "tidak bisa connect" padahal port-nya terbuka.

**Pertanyaan pemantik:** kalau pesan tidak hilang setelah dibaca, apa artinya buat cara kamu
membaca, mengulang, dan membuang pesan?

## Gambaran besar

```
 aplikasi di host ──► localhost:59092 (EXTERNAL) ─┐
                                                  ▼
 kafka-ui, container lain ──► kafka:9092 (INTERNAL) ──► broker + controller (satu node KRaft)
                                                          topic order-events: p0 | p1 | p2   (log)
   K1 log, bukan antrean · K2 topic, partisi, offset · K3 KRaft, Compose · K4 listener · K5 ADR
```
Satu node menjalankan broker dan controller. Data tiap topik berupa log per partisi. Klien
menjangkau node lewat listener yang cocok dengan jaringan mereka.

## Catatan mentor
TODO(mentor): cerita insiden nyata (klien tidak bisa connect karena advertised listeners, atau
keputusan broker yang disesali).

## Rujukan
- Dokumentasi Apache Kafka: "Documentation", bagian Design, KRaft, dan Configuration
  (`advertised.listeners`, `listeners`). TODO(verify): URL
- Dokumentasi RabbitMQ, bagian Concepts dan Streams. TODO(verify): URL
- Michael Nygard, "Documenting Architecture Decisions" (format ADR). TODO(verify): URL
