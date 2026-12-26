#!/bin/sh
# Pemeriksaan lab 7-08. Jalankan dari ~/labs/spring/7-08 dengan producer berjalan (nyala, port APP_PORT, bawaan 58081),
# konfigurasi akhir lab di application.properties (exposure metrics, pola log), Jejak.java terisi, dan alert-lag.sh
# buatanmu di folder ini. Membuat topik uji-*, lalu menghapusnya. Menyalakan satu consumer di port 58082 (lalu mematikannya).
P=${APP_PORT:-58081}
PC=${APP_PORT_C:-58082}
S=$$
gagal=0
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | tr '\n' ' ' | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1   (dapat: $(printf '%s' "$2" | tr '\n' ' ' | tail -c 70))"; gagal=1; fi
}
total() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1" | awk -v g="$1" '$1==g && $3 ~ /^[0-9]+$/ {s += ($6 ~ /^[0-9]+$/ ? $6 : $5)} END {print s+0}'; }
nyalaC() {
  java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$PC --lab.consumer=true --lab.topik=uji-$S-t --lab.group=uji-$S > uji-consumer.log 2>&1 &
  C=$!
  for i in $(seq 90); do curl -s -o /dev/null localhost:$PC && return 0; sleep 1; done
  return 1
}

cek "producer jalan" "$(curl -s -o /dev/null -w '%{http_code}' -X POST "localhost:$P/kirim?topik=uji-$S-x&jumlah=0")" '^200$'
kc kafka-topics.sh --create --topic uji-$S-t --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null
nyalaC
curl -s -X POST "localhost:$PC/lab/jeda?ms=100" > /dev/null
curl -s -X POST -H "X-Correlation-Id: uji-cid-$S" "localhost:$P/kirim?topik=uji-$S-t&jumlah=300&kunci=satu" > /dev/null
sleep 5
l=$(total uji-$S)
cek "lag naik saat consumer lambat (lag > 100)" "$([ "$l" -gt 100 ] && echo ya || echo "tidak, lag=$l")" '^ya$'
cek "metrik lag consumer ada di /actuator/metrics" "$(curl -s localhost:$PC/actuator/metrics | grep -o 'kafka.consumer.fetch.manager.records.lag.max')" 'records.lag.max'
cek "header correlation-id dan traceparent di record" "$(kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic uji-$S-t --from-beginning --max-messages 1 --timeout-ms 15000 --formatter-property print.headers=true)" "correlation-id:uji-cid-$S,traceparent:00-[0-9a-f]{32}-[0-9a-f]{16}-01"
cek "log consumer memuat id dari request producer" "$(grep -m1 'proses eventId' uji-consumer.log)" "cid=uji-cid-$S "
cek "log producer memuat id yang sama" "$(grep "kirim selesai topik=uji-$S-t" app.log)" "cid=uji-cid-$S"

kill $C 2>/dev/null; wait $C 2>/dev/null
sleep 2
cek "alert: consumer mati dengan backlog, kode keluar 1" "$(sh alert-lag.sh uji-$S 50 2 1 2>&1; echo "kode=$?")" 'ALERT.*kode=1 *$'
cek "alert: grup tidak terbaca, kode keluar 3 (bukan OK)" "$(sh alert-lag.sh uji-tidak-ada-$S 50 2 1 2>&1; echo "kode=$?")" 'kode=3 *$'
nyalaC
for i in $(seq 40); do [ "$(total uji-$S)" = 0 ] && break; sleep 2; done
cek "lag kembali 0 setelah consumer pulih" "$(total uji-$S)" '^0$'
cek "alert: sehat, kode keluar 0" "$(sh alert-lag.sh uji-$S 50 2 1 2>&1; echo "kode=$?")" 'OK.*kode=0 *$'

kill $C 2>/dev/null; wait $C 2>/dev/null
rm -f uji-consumer.log
kc kafka-topics.sh --delete --topic uji-$S-t --bootstrap-server kafka:9092 > /dev/null
kc kafka-topics.sh --delete --topic uji-$S-x --bootstrap-server kafka:9092 > /dev/null
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group uji-$S > /dev/null
exit $gagal
