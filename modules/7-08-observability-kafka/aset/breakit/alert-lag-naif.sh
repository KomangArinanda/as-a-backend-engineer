#!/bin/sh
# Versi naif untuk Break-it. Pakai: sh alert-lag-naif.sh <group> <ambang>
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
total=$(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1" 2>/dev/null | awk 'NR>1 && NF {s += $6} END {print s+0}')
if [ "$total" -gt "$2" ]; then echo "ALERT lag=$total"; exit 1; fi
echo "OK lag=$total"
