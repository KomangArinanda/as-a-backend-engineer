#!/bin/sh
# Alert lag sederhana tanpa Prometheus. Pakai: sh alert-lag.sh <group> <ambang> [jumlah-cek=3] [jeda-detik=5]
# Keluar 0 = sehat, 1 = ALERT (lag di atas ambang pada semua cek dan tidak turun), 2 = PERINGATAN (di atas ambang
# tetapi turun: consumer sedang mengejar), 3 = TIDAK TAHU (grup tidak terbaca).
G=${1:?pakai: alert-lag.sh <group> <ambang> [jumlah-cek] [jeda-detik]}; T=${2:?ambang}; N=${3:-3}; D=${4:-5}
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }

# Total lag semua partisi. Kolom: GROUP TOPIC PARTITION CURRENT-OFFSET LOG-END-OFFSET LAG ...
# "-" di LAG berarti belum ada commit pada partisi itu: pakai LOG-END-OFFSET (asumsi auto.offset.reset=earliest).
lag() {
  out=$(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$G" 2>/dev/null) || return 1
  printf '%s\n' "$out" | awk -v g="$G" '$1==g && $3 ~ /^[0-9]+$/ {n++; s += ($6 ~ /^[0-9]+$/ ? $6 : $5)} END {if (n==0) exit 1; print s}'
}

pertama=; terakhir=; semua_atas=1
for i in $(seq "$N"); do
  l=$(lag) || { echo "TIDAK TAHU: grup $G tidak terbaca (tidak ada, atau broker tidak menjawab)"; exit 3; }
  echo "cek $i/$N lag=$l ambang=$T"
  [ -z "$pertama" ] && pertama=$l
  terakhir=$l
  [ "$l" -le "$T" ] && semua_atas=0
  [ "$i" -lt "$N" ] && sleep "$D"
done
if [ "$semua_atas" = 1 ]; then
  if [ "$terakhir" -ge "$pertama" ]; then echo "ALERT: lag $G di atas $T dan tidak turun ($pertama -> $terakhir)"; exit 1; fi
  echo "PERINGATAN: lag $G di atas $T tetapi turun ($pertama -> $terakhir)"; exit 2
fi
echo "OK lag=$terakhir"
