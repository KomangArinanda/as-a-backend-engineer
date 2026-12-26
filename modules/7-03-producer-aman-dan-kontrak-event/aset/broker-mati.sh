#!/bin/sh
# Matikan broker di tengah pengiriman, lalu hidupkan lagi, dan bandingkan laporan producer dengan isi topik.
# Pakai: sh $A/broker-mati.sh <topik> <detik broker mati>   (aplikasi lab harus jalan; Kafka dari ~/labs/kafka)
# Membuat topik <topik> (3 partisi). Mengirim 3000 event dengan jeda 3 ms (sekitar 10-15 detik).
P=${APP_PORT:-58081}
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
kc kafka-topics.sh --create --topic "$1" --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null
(sleep 3; cd ~/labs/kafka && docker compose stop -t 1 kafka > /dev/null 2>&1; sleep "$2"; docker compose start kafka > /dev/null 2>&1) &
curl -s -m 180 -X POST "localhost:$P/kirim?topik=$1&jumlah=3000&jeda=3" | head -2
wait
for i in $(seq 40); do kc kafka-topics.sh --list --bootstrap-server kafka:9092 > /dev/null && break; sleep 2; done
sleep 3
echo "di_broker=$(kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s}')"
