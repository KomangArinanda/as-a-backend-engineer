#!/bin/sh
# Pemeriksaan lab 7-09. Jalankan dari ~/labs/spring/7-09 dengan konfigurasi akhir lab (TODO(lab) sudah terisi) dan aplikasi
# sudah dikompilasi (nyala). DB_PORT dan DB_PASSWORD harus sudah diekspor (Persiapan). Memakai port APP_PORT (bawaan 58081),
# jadi matikan aplikasi dulu (mati). MENGHAPUS isi tabel lab dan topik lab-*, grup g-*. Lama kurang lebih satu setengah menit.
P=${APP_PORT:-58081}
gagal=0
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
pq() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpsaga -qtA -v ON_ERROR_STOP=1 "$@" 2>/dev/null); }
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1   (dapat: $(printf '%s' "$2" | head -c 90))"; gagal=1; fi
}
jalan() { java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$P "$@" > uji-app.log 2>&1 & JPID=$!; }
henti() { kill $JPID 2>/dev/null; wait $JPID 2>/dev/null; }
tunggu() { for i in $(seq 60); do curl -s -o /dev/null localhost:$P && return 0; sleep 1; done; return 1; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null; }
jumlah() { kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s+0}'; }
pesan() { curl -s -X POST "localhost:$P/pesan?$1" > /dev/null; }
n() { pq -c "SELECT count(*) FROM $1"; }
urutan() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --timeout-ms 5000 --formatter-property print.partition=true | awk '{ match($0, /"orderId":"o-[0-9]+"/); o = substr($0, RSTART + 11, RLENGTH - 12); match($0, /"seq":[0-9]+/); print o, "p" substr($1, 11, 1), "seq" substr($0, RSTART + 6, RLENGTH - 6) }' | sort -s -k1,1; }
ulang() {
  pq < src/main/resources/schema.sql > /dev/null
  pq -c "TRUNCATE orders, outbox, processed_event, pembayaran, reservasi RESTART IDENTITY" > /dev/null
  kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092 > /dev/null
  for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep '^g-'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g > /dev/null; done
  while kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep -q '^lab-'; do sleep 1; done
  for t in order payment inventory; do buat lab-saga-$t; done
}

# 1-3. outbox: rollback bersama order, event selamat dari JVM yang mati, poller menerbitkan lalu menandai
ulang
jalan; tunggu
pesan "id=u-1&mode=outbox&gagal=true"
cek "outbox ikut rollback bersama order" "$(n orders)/$(n outbox)" '^0/0$'
pesan "id=u-2&mode=outbox&crash=true"; wait $JPID 2>/dev/null
cek "JVM mati sesudah commit: order dan outbox sama-sama ada" "$(n orders)/$(pq -c 'SELECT count(*) FROM outbox WHERE sent_at IS NULL')" '^1/1$'
jalan --lab.poller=true; tunggu; sleep 3
cek "poller menerbitkan event yang tertahan, lalu menandainya" "$(jumlah lab-saga-order)/$(pq -c 'SELECT count(*) FROM outbox WHERE sent_at IS NULL')" '^1/0$'
henti

# 4-6. saga dan kompensasi, dengan satu kegagalan menandai (event terbit dua kali)
ulang
jalan --lab.poller=true --lab.saga=true --lab.gagal-tandai=1; tunggu
pesan "id=u-3&pelanggan=c-1"; sleep 4
pesan "id=u-4&pelanggan=c-gagal"; pesan "id=u-5&pelanggan=c-habis"; sleep 12
cek "saga berhasil: order CONFIRMED" "$(curl -s localhost:$P/order/u-3)" '^CONFIRMED$'
cek "pembayaran gagal: order CANCELLED (kompensasi)" "$(curl -s localhost:$P/order/u-4)" '^CANCELLED$'
cek "stok habis: refund, lalu order CANCELLED" "$(curl -s localhost:$P/order/u-5)/$(pq -c "SELECT status FROM pembayaran WHERE order_id = 'u-5'")/$(pq -c "SELECT count(*) FROM reservasi WHERE order_id = 'u-5'")" '^CANCELLED/REFUND/0$'
cek "gagal menandai: event terbit ganda, efek bisnis satu kali" "$(jumlah lab-saga-order)/$(pq -c "SELECT count(*) FROM pembayaran WHERE order_id = 'u-3'")" '^[3-9]/1$'
henti

# 9. retensi: baris terkirim yang tua dihapus, baris belum terkirim tidak pernah
ulang
pq -c "INSERT INTO outbox (aggregate_id, topic, event_type, payload, sent_at) VALUES ('r-1', 'lab-saga-order', 'X', '{}', now() - interval '10 seconds'), ('r-2', 'lab-saga-order', 'X', '{}', NULL)" > /dev/null
jalan --lab.retensi-detik=2 --lab.retensi-ms=500; tunggu; sleep 4; henti
cek "retensi: hanya baris terkirim yang tua dihapus" "$(pq -c 'SELECT string_agg(aggregate_id, $$,$$) FROM outbox')" '^r-2$'

# 10-11. urutan per agregat: satu partisi per order, seq naik
ulang; buat lab-urut
jalan; tunggu; curl -s -X POST "localhost:$P/urut?topik=lab-urut&agregat=3&per=5" > /dev/null; henti
jalan --lab.poller=true --lab.poller-batch=100; tunggu; sleep 3; henti
cek "setiap order hanya di satu partisi" "$(urutan lab-urut | awk '{print $1, $2}' | sort -u | cut -d' ' -f1 | uniq -c | awk '$1 != 1' | wc -l | tr -d ' ')" '^0$'
cek "seq naik per order (15 event)" "$(urutan lab-urut | awk '{s = substr($3, 4) + 0; if (s <= u[$1]) b++; u[$1] = s; t++} END {print "salah=" b + 0 " total=" t}')" '^salah=0 total=15$'

kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092 > /dev/null
for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep '^g-'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g > /dev/null; done
rm -f uji-app.log
exit $gagal
