#!/bin/sh
# Matikan consumer paksa di tengah pemrosesan, hidupkan lagi, hitung record ganda dan efek bisnis di database.
# Pakai: sh $A/crash.sh <nama> [argumen aplikasi...]   (dari ~/labs/spring/7-05; Kafka di ~/labs/kafka, PostgreSQL di ~/labs/db; target/classes sudah dikompilasi oleh nyala; aplikasi lain di APP_PORT harus sudah mati: mati; DB_PORT dan DB_PASSWORD harus sudah diekspor)
# Mengosongkan fulfillment, processed_event, dan status_pesanan. Membuat topik lab-<nama> (1 partisi), mengirim 20 event,
# menjalankan consumer (max.poll.records=10, 50 ms per record) yang dimatikan paksa pada record ke-7, lalu menjalankannya lagi.
# Titik mati: --lab.crash-titik=sesudah (bawaan: sesudah commit, sebelum ack) atau sebelum (di dalam transaksi, sebelum commit).
# Argumen tambahan masuk ke KEDUA run (mis. --lab.dedup=unique). session.timeout.ms=6000 supaya run kedua tidak menunggu 45 detik.
# Satu run kurang lebih 40 detik.
N=$1; shift
[ -d ~/labs/kafka ] && [ -f cp.txt ] || { echo "STOP: jalankan dari ~/labs/spring/7-05 setelah nyala (butuh cp.txt), dan ~/labs/kafka harus ada"; exit 1; }
P=${APP_PORT:-58081}
T=lab-$N
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
pe() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpevent -v ON_ERROR_STOP=1 "$@"); }
jalan() { java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$P "$@" > app.log 2>&1 & JPID=$!; }
henti() { kill $JPID 2>/dev/null; wait $JPID 2>/dev/null; }
tunggu() { for i in $(seq 60); do curl -s -o /dev/null localhost:$P && return 0; sleep 1; done; return 1; }
K="--lab.konsumen=true --lab.topik=$T --lab.group=g-$N --lab.proses-ms=50 --spring.kafka.consumer.max-poll-records=10 --spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000"
pe -q -c "TRUNCATE fulfillment, processed_event, status_pesanan RESTART IDENTITY"
kc kafka-topics.sh --create --topic $T --partitions 1 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null
jalan; tunggu; curl -s -X POST "localhost:$P/kirim?topik=$T&jumlah=20" | head -1; henti
rm -f diproses.txt
jalan --lab.crash-setelah=7 $K "$@"; for i in $(seq 30); do grep -q 'JVM dimatikan' app.log 2>/dev/null && break; sleep 1; done; sleep 1
echo "setelah crash: diproses=$(wc -l < diproses.txt 2>/dev/null | tr -d ' ') mati_paksa=$(grep -c 'JVM dimatikan' app.log)"
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group g-$N | awk '$1!="" && $1!="GROUP" {print "offset ter-commit:", $4, "dari", $5}'
henti
jalan $K "$@"; sleep 14; henti
echo "total=$(wc -l < diproses.txt | tr -d ' ') unik=$(cut -d' ' -f1 diproses.txt | sort -u | wc -l | tr -d ' ') ganda=$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')"
pe -At -c "SELECT 'fulfillment='||count(*)||' order_unik='||count(DISTINCT order_id)||' total_amount='||coalesce(sum(amount),0)||' dedup='||(SELECT count(*) FROM processed_event) FROM fulfillment"
