#!/bin/sh
# Pemeriksaan lab 7-03. Jalankan dari ~/labs/spring/7-03 dengan aplikasi lab berjalan (nyala, port APP_PORT, bawaan 58081)
# dan konfigurasi akhir lab (producer bawaan klien, consumer dengan ErrorHandlingDeserializer).
# Membuat topik uji-* lalu menghapusnya. Menyalakan satu aplikasi tambahan di port 58082 sebagai consumer (lalu mematikannya).
P=${APP_PORT:-58081}
S=$$
gagal=0
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1   (dapat: $(printf '%s' "$2" | head -c 70))"; gagal=1; fi
}
topik() { kc kafka-topics.sh --create --topic "$1" --partitions 3 --replication-factor 1 --config "${2:-segment.bytes=1073741824}" --bootstrap-server kafka:9092 > /dev/null; }
kirim() { curl -s -m 120 -X POST "localhost:$P/kirim?topik=$1&jumlah=$2&versi=${3:-1}"; }
total() { kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s+0}'; }

cek "app jalan" "$(curl -s -o /dev/null -w '%{http_code}' -X POST "localhost:$P/kirim?topik=uji-$S-x&jumlah=0")" '^200$'

topik uji-$S-env
kirim uji-$S-env 3 > /dev/null
cek "producer bawaan: acks=all dan idempotence" "$(grep -E '^\s+(acks = -1|enable.idempotence = true)' app.log | sort -u | tr -d '\t\n')" 'acks = -1.*enable.idempotence = true|enable.idempotence = true.*acks = -1'
amplop=$(kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic uji-$S-env --from-beginning --max-messages 3 --timeout-ms 15000 | head -1)
cek "amplop: eventId, type, version, occurredAt, payload" "$amplop" '"eventId":"[0-9a-f-]{36}","type":"OrderCreated","version":1,"occurredAt":"20[0-9-]+T[0-9:.]+Z","payload":\{"orderId"'
kirim uji-$S-env 3 > /dev/null
ids=$(kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic uji-$S-env --from-beginning --max-messages 6 --timeout-ms 15000 | sed -n 's/.*"eventId":"\([^"]*\)".*/\1/p' | sort -u | wc -l | tr -d ' ')
cek "eventId stabil: 6 record, 3 eventId" "$(total uji-$S-env) $ids" '^6 3$'

topik uji-$S-kecil max.message.bytes=200
cek "record ditolak broker terlapor gagal (bukan diam)" "$(kirim uji-$S-kecil 50 | head -1)" 'ok=0 gagal=50 galat=\{RecordTooLargeException=50\}'

# consumer di aplikasi kedua: 3 record v1, satu poison pill, 3 record v2, 3 record v3 (tipe totalAmount berubah)
topik uji-$S-ev
kirim uji-$S-ev 3 1 > /dev/null
echo 'bukan-json{' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic uji-$S-ev > /dev/null
kirim uji-$S-ev 3 2 > /dev/null; kirim uji-$S-ev 3 3 > /dev/null
java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=58082 --lab.consumer=true --lab.topik=uji-$S-ev --lab.group=uji-$S > uji-consumer.log 2>&1 &
C=$!
sleep 12
cek "consumer: poison pill dilewati, v1 dan v2 terbaca, v3 ditolak" "$(curl -s localhost:58082/terima)" 'perVersi=\{1=3, 2=3\}'
kill $C 2>/dev/null; wait $C 2>/dev/null; rm -f uji-consumer.log
cek "consumer: tanpa error trusted packages" "$(grep -c 'not in the trusted packages' app.log)" '^0$'

for t in env kecil ev; do kc kafka-topics.sh --delete --topic uji-$S-$t --bootstrap-server kafka:9092 > /dev/null; done
kc kafka-topics.sh --delete --topic uji-$S-x --bootstrap-server kafka:9092 > /dev/null
kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group uji-$S > /dev/null
exit $gagal
