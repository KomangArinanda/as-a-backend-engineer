# Review hasil

Dijalankan pada folder `~/labs/kafka` (laptop atau VPS). Semua perintah **hanya membaca**
konfigurasi, status, dan berkas yang sudah kamu simpan. Keadaan akhir lab: tugas mandiri selesai
(langkah 9 sudah jalan), Break-it sudah dipulihkan. `A` dan `kc` dari Persiapan harus terdefinisi
(`kc` di folder `~/labs/kafka`: `cd ~/labs/kafka` lalu definisi fungsinya).

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Tanpa `version:` | `grep -c '^version:' compose.yaml` | `0` |
| Project `idpkafka` | `docker compose config \| grep -m1 '^name:'` | `name: idpkafka` |
| Versi dari `.env`, bukan `latest` | `grep -cE 'image: .*\$\{(KAFKA\|UI)_TAG' compose.yaml; grep -c ':latest' compose.yaml` | `2` lalu `0` |
| Rahasia tidak masuk git | `grep -c '^\.env$' .gitignore` | `1` |
| Port hanya ke localhost | `docker compose ps --format '{{.Service}} {{.Ports}}'` | `kafka 127.0.0.1:59092->59092/tcp`, `kafka-ui 127.0.0.1:58085->8080/tcp` |
| Data di volume | `docker compose config --format json \| python3 -c 'import sys,json; c=json.load(sys.stdin); print(list(c["volumes"]), c["services"]["kafka"]["environment"]["KAFKA_LOG_DIRS"])'` | `['kafkadata'] /var/lib/kafka/data` |
| UI menunggu broker | `docker compose config \| grep -c 'condition: service_healthy'` | `1` |
| Listener benar | `kc kafka-configs.sh --bootstrap-server kafka:9092 --describe --entity-type brokers --entity-name 1 --all \| grep '^  advertised.listeners=' \| cut -d' ' -f3` | `advertised.listeners=INTERNAL://kafka:9092,EXTERNAL://localhost:59092` |
| Topik lab | `kc kafka-topics.sh --list --bootstrap-server kafka:9092 \| grep -v '^__'` | `order-events` |
| Kafka siap | `sh $A/uji.sh \| grep -c '^ok'` | `8` (kalau `7`, topik `order-events` belum ada: buat ulang seperti langkah 6 lab) |
| ADR lengkap | `grep -cE '^## (Status\|Konteks\|Keputusan\|Alternatif\|Konsekuensi\|Bukti dari lab\|Kapan keputusan ini salah)' ADR-001-broker.md` | `7` |
| Dokumen | `grep -cE '^## (Listener\|Data\|Konfigurasi)' HASIL.md` | `3` |

Reviewer juga membaca `HASIL.md` dan `ADR-001-broker.md`, lalu bertanya: kenapa bootstrap `kafka:59092`
dari container lain bisa tersambung tetapi tidak bisa dipakai; apa yang selamat saat `down` dan
saat `down -v`; apa bukti dari lab yang dipakai ADR (dan apa yang hanya klaim dari dokumentasi);
dan kondisi apa yang membuat keputusan broker itu salah.
