#!/bin/sh
# Matikan consumer paksa di tengah pemrosesan, hidupkan lagi, hitung record ganda dan hilang.
# Pakai: sh $A/crash.sh <nama> [argumen aplikasi...]   (jalankan dari ~/labs/spring/7-04; Kafka dari ~/labs/kafka; target/classes sudah dikompilasi oleh nyala; aplikasi lain di APP_PORT harus sudah mati: mati)
# Membuat topik lab-<nama> (1 partisi), mengirim 20 event, menjalankan consumer (max.poll.records=10, 50 ms per record)
# yang dimatikan paksa pada record ke-7, lalu menjalankannya lagi. Argumen tambahan masuk ke KEDUA run (mis. --spring.kafka.listener.ack-mode=RECORD).
# session.timeout.ms=6000 supaya run kedua tidak menunggu 45 detik. Hasil ada di diproses.txt. Satu run kurang lebih 40 detik.
N=$1; shift
[ -d ~/labs/kafka ] && [ -f cp.txt ] || { echo "STOP: jalankan dari ~/labs/spring/7-04 setelah nyala (butuh cp.txt), dan ~/labs/kafka harus ada"; exit 1; }
P=${APP_PORT:-58081}
T=lab-$N
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
jalan() { java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$P "$@" > app.log 2>&1 & JPID=$!; }
henti() { kill $JPID 2>/dev/null; wait $JPID 2>/dev/null; }
tunggu() { for i in $(seq 60); do curl -s -o /dev/null localhost:$P && return 0; sleep 1; done; return 1; }
K="--lab.konsumen=true --lab.topik=$T --lab.group=g-$N --lab.proses-ms=50 --spring.kafka.consumer.max-poll-records=10 --spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000"
kc kafka-topics.sh --create --topic $T --partitions 1 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null
jalan; tunggu; curl -s -X POST "localhost:$P/kirim?topik=$T&jumlah=20" | head -1; henti
rm -f diproses.txt
jalan --lab.crash-setelah=7 $K "$@"; for i in $(seq 30); do grep -q 'JVM dimatikan' app.log 2>/dev/null && break; sleep 1; done; sleep 1
echo "setelah crash: diproses=$(wc -l < diproses.txt | tr -d ' ') mati_paksa=$(grep -c 'JVM dimatikan' app.log)"
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group g-$N | awk '$1!="" && $1!="GROUP" {print "offset ter-commit:", $4, "dari", $5}'
henti
jalan $K "$@"; sleep 14; henti
echo "total=$(wc -l < diproses.txt | tr -d ' ') unik=$(cut -d' ' -f1 diproses.txt | sort -u | wc -l | tr -d ' ') ganda=$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')"
