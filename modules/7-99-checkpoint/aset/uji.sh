#!/bin/sh
# Penilai lab 7-99. Jalankan dari ~/labs/spring/7-99 dengan aplikasimu (target/classes dikompilasi ulang di sini) dan
# DB_PORT, DB_PASSWORD sudah diekspor (. $A/bantu.sh). Matikan aplikasi dulu (mati): ia memakai APP_PORT (bawaan 58081).
# MENGHAPUS isi tabel lab dan topik lab-cp-*, grup g-cp. Kurang lebih tiga menit.
# Laporan L1 sampai L4 WAJIB (ganda, hilang, bohong, menyumbat) dan menentukan hasil. L5 sampai L7 (urutan, producer, metrik)
# SARAN: dilaporkan `BELUM` tetapi tidak menggagalkan. Kalau kamu menunda, ADR harus menjelaskan alasannya.
P=${APP_PORT:-58081}
gagal=0; saran=0
S6="--spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000"
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
pq() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpcheckpoint -qtA -v ON_ERROR_STOP=1 "$@" 2>/dev/null); }
cek() { # wajib|saran, nama, isi keluaran, pola
  if printf '%s' "$3" | grep -Eq -- "$4"; then echo "ok     [$1] $2"
  elif [ "$1" = saran ]; then echo "BELUM  [$1] $2   (dapat: $(printf '%s' "$3" | head -c 80))"; saran=$((saran + 1))
  else echo "GAGAL  [$1] $2   (dapat: $(printf '%s' "$3" | head -c 80))"; gagal=1; fi
}
jalan() { java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$P "$@" > uji-app.log 2>&1 & JPID=$!; }
henti() { kill $JPID 2>/dev/null; wait $JPID 2>/dev/null; }
tunggu() { for i in $(seq 90); do curl -s -o /dev/null localhost:$P && return 0; kill -0 $JPID 2>/dev/null || return 1; sleep 1; done; return 1; }
api() { curl -s -X POST "localhost:$P$1" > /dev/null; }
jumlah() { kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s+0}'; }
n() { pq -c "SELECT count(*) FROM $1"; }
urutan() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --timeout-ms 5000 --formatter-property print.partition=true | awk '{ match($0, /"orderId":"o-[0-9]+"/); o = substr($0, RSTART + 11, RLENGTH - 12); match($0, /"seq":[0-9]+/); print o, "p" substr($1, 11, 1), "seq" substr($0, RSTART + 6, RLENGTH - 6) }' | sort -s -k1,1; }
ulang() {
  pq < src/main/resources/schema.sql > /dev/null
  pq -c "TRUNCATE orders, outbox, processed_event, fulfillment RESTART IDENTITY" > /dev/null
  kc kafka-topics.sh --delete --topic 'lab-cp-.*' --bootstrap-server kafka:9092 > /dev/null
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-cp > /dev/null
  for i in $(seq 60); do kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep -q '^lab-cp-' || break; sleep 1; done
  kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep -q '^lab-cp-' && { echo "STOP: topik lab-cp-* belum hilang. Aplikasi lab masih jalan? Jalankan: mati"; exit 2; }
  for t in lab-cp-orders lab-cp-orders.DLQ lab-cp-urut; do kc kafka-topics.sh --create --topic $t --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null; done
}
./mvnw -q -DskipTests clean compile || { echo "kompilasi gagal"; exit 2; }
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime || exit 2

# 1. producer: konfigurasi (L6), urutan per key (L5), metrik (L7)
ulang; jalan; tunggu || { echo "app gagal start: uji-app.log"; exit 2; }
api "/urut?topik=lab-cp-urut&agregat=3&per=5"; sleep 2
cek saran "L6 producer: acks=all dan idempotence aktif" "$(grep -E '[[:space:]](acks|enable.idempotence) =' uji-app.log | sort -u | tr -d '\t\n')" '^ *acks = (all|-1) *enable.idempotence = true *$'
cek saran "L5 urutan: tiap order di satu partisi" "$(urutan lab-cp-urut | awk '{print $1, $2}' | sort -u | cut -d' ' -f1 | uniq -c | awk '$1 != 1' | wc -l | tr -d ' ')" '^0$'
cek saran "L5 urutan: seq naik per order (15 event)" "$(urutan lab-cp-urut | awk '{s = substr($3, 4) + 0; if (s <= u[$1]) b++; u[$1] = s; t++} END {print "salah=" b + 0 " total=" t}')" '^salah=0 total=15$'
cek saran "L7 metrik: lag consumer terbaca di /actuator/metrics" "$(curl -s localhost:$P/actuator/metrics | grep -o 'kafka.consumer.fetch.manager.records.lag.max')" 'records.lag.max'

# 2. alur normal dan dual-write (L3)
api "/pesan?id=n-1"; sleep 5
cek wajib "alur normal: order n-1 sampai ke fulfillment" "$(pq -c "SELECT count(*) FROM fulfillment WHERE order_id = 'n-1'")" '^1$'
api "/pesan?id=x-1&gagal=true"; sleep 4
cek wajib "L3 bohong: commit gagal tidak meninggalkan event (order=0, event hanya n-1)" "$(n orders)/$(jumlah lab-cp-orders)/$(pq -c "SELECT count(*) FROM fulfillment WHERE order_id = 'x-1'")" '^1/1/0$'
henti

# 3. duplikat (L1)
ulang; jalan; tunggu
api "/kirim-ganda?topik=lab-cp-orders&id=g-1&salinan=2"; sleep 5
cek wajib "L1 ganda: dua salinan eventId sama, satu baris fulfillment" "$(pq -c "SELECT count(*) FROM fulfillment WHERE order_id = 'g-1'")" '^1$'
henti

# 4. racun di tengah partisi (L4)
ulang; jalan; tunggu
api "/kirim-racun?topik=lab-cp-orders&sehat=3"; sleep 15
cek wajib "L4 menyumbat: tiga order sehat di belakang record racun diproses" "$(pq -c "SELECT count(*) FROM fulfillment WHERE order_id LIKE 'sehat-%'")" '^3$'
cek wajib "L4 menyumbat: record racun berakhir di lab-cp-orders.DLQ" "$(jumlah lab-cp-orders.DLQ)" '^1$'
henti

# 5. mati paksa di tengah pemrosesan (L2)
ulang; jalan --lab.mati-saat-proses=c-1 $S6; tunggu
api "/pesan?id=c-1"; wait $JPID 2>/dev/null
jalan $S6; tunggu; sleep 14
cek wajib "L2 hilang: JVM mati sebelum commit, order c-1 tetap diproses sesudah restart" "$(pq -c "SELECT count(*) FROM fulfillment WHERE order_id = 'c-1'")" '^1$'
henti

kc kafka-topics.sh --delete --topic 'lab-cp-.*' --bootstrap-server kafka:9092 > /dev/null
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-cp > /dev/null
if [ $gagal -eq 0 ]; then echo "UJI LOLOS: keempat laporan wajib (L1 sampai L4) tertutup, pemeriksaan saran yang belum: $saran"; rm -f uji-app.log
else echo "UJI BELUM LOLOS. Log aplikasi uji terakhir: uji-app.log"; fi
exit $gagal
