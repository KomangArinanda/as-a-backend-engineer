#!/bin/sh
# Pemeriksaan read-only untuk lab 7-01. Jalankan dari ~/labs/kafka: sh $A/uji.sh
B=/opt/kafka/bin
gagal=0
kc() { docker compose exec -T kafka "$B/$@" 2>/dev/null; }
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1"; gagal=1; fi
}
cek "kafka healthy" "$(docker compose ps --format '{{.Service}} {{.Health}}')" '^kafka healthy'
cek "kafka-ui jalan" "$(docker compose ps --format '{{.Service}} {{.State}}')" '^kafka-ui running'
cek "listener diiklankan" "$(kc kafka-configs.sh --bootstrap-server kafka:9092 --describe --entity-type brokers --entity-name 1 --all | grep '^  advertised.listeners=')" "INTERNAL://kafka:9092,EXTERNAL://localhost:${KAFKA_PORT:-59092}"
cek "data di volume" "$(kc kafka-log-dirs.sh --bootstrap-server kafka:9092 --describe | grep -o '"logDir":"[^"]*"' | head -1)" '/var/lib/kafka/data'
cek "replika topik internal = 1" "$(kc kafka-configs.sh --bootstrap-server kafka:9092 --describe --entity-type brokers --entity-name 1 --all | grep '^  offsets.topic.replication.factor=')" 'factor=1 '
cek "order-events 3 partisi" "$(kc kafka-topics.sh --bootstrap-server kafka:9092 --describe --topic order-events | head -1)" 'PartitionCount: 3'
cek "port Kafka terbuka di host" "$(nc -z -w2 127.0.0.1 ${KAFKA_PORT:-59092} >/dev/null 2>&1 && echo buka)" 'buka'
cek "kafka ui online" "$(curl -s localhost:58085/api/clusters)" '"status":"ONLINE"'
exit $gagal
