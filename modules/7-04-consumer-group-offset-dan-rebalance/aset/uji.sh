#!/bin/sh
# Pemeriksaan lab 7-04. Jalankan dari ~/labs/spring/7-04 dengan konfigurasi akhir lab (application.properties dan ack di PemrosesPesanan)
# dan aplikasi sudah dikompilasi (nyala). Memakai port APP_PORT (bawaan 58081) untuk consumer uji, jadi matikan aplikasi dulu (mati).
# Membuat topik uji-*, grup uji-*, lalu menghapusnya. Lama kurang lebih dua menit.
P=${APP_PORT:-58081}
S=$$
gagal=0
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@" 2>/dev/null); }
cek() { # nama, isi keluaran, pola
  if printf '%s' "$2" | grep -Eq -- "$3"; then echo "ok     $1"; else echo "GAGAL  $1   (dapat: $(printf '%s' "$2" | head -c 90))"; gagal=1; fi
}
jalan() { java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$P "$@" > uji-app.log 2>&1 & JPID=$!; }
henti() { kill $JPID 2>/dev/null; wait $JPID 2>/dev/null; }
tunggu() { for i in $(seq 60); do curl -s -o /dev/null localhost:$P && return 0; sleep 1; done; return 1; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "$2" --replication-factor 1 --bootstrap-server kafka:9092 > /dev/null; }
kirim() { curl -s -X POST "localhost:$P/kirim?topik=$1&jumlah=$2" > /dev/null; }
hitung() { echo "total=$(wc -l < diproses.txt | tr -d ' ') unik=$(cut -d' ' -f1 diproses.txt | sort -u | wc -l | tr -d ' ') ganda=$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')"; }
K="--lab.konsumen=true --spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000"

buat uji-$S-a 3; buat uji-$S-b 1
jalan; tunggu; kirim uji-$S-a 30; kirim uji-$S-b 40; henti

# 1. commit manual: konfigurasi akhir di berkas, tanpa argumen ack
rm -f diproses.txt
jalan $K --lab.proses-ms=50 --lab.topik=uji-$S-a --lab.group=uji-$S-a --lab.concurrency=3; tunggu; sleep 8
cek "tiga thread untuk tiga partisi" "$(curl -s localhost:$P/konsumen | tail -1)" '0-0-C-1.*0-1-C-1.*0-2-C-1'
cek "semua record terbaca sekali" "$(hitung)" 'total=30 unik=30 ganda=0'
henti
cek "offset ter-commit lewat ack manual (lag 0)" "$(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group uji-$S-a | awk 'NR>1 && $1!="" {s+=$6} END {print "lag=" s+0}')" '^lag=0$'

# 2. mati paksa pada record ke-7: dengan ack manual per record hanya satu record ganda, tidak ada yang hilang
rm -f diproses.txt
jalan $K --lab.proses-ms=50 --lab.topik=uji-$S-b --lab.group=uji-$S-b --spring.kafka.consumer.max-poll-records=10 --lab.crash-setelah=7; sleep 14; henti
jalan $K --lab.proses-ms=50 --lab.topik=uji-$S-b --lab.group=uji-$S-b --spring.kafka.consumer.max-poll-records=10; sleep 14; henti
cek "mati paksa: 40 unik, paling banyak satu ganda" "$(hitung)" 'unik=40 ganda=[01]$'
cek "config: ack setelah proses" "$(grep -cE 'ack.acknowledge\(\)' src/main/java/lab/idp/checkout/PemrosesPesanan.java)" '^[2-9]$'

# 3. shutdown rapi: SIGTERM di tengah kiriman, tidak ada record ganda
buat uji-$S-c 1
jalan; tunggu; kirim uji-$S-c 40; henti
rm -f diproses.txt
jalan $K --lab.topik=uji-$S-c --lab.group=uji-$S-c --lab.proses-ms=200 --spring.kafka.consumer.max-poll-records=500; tunggu; sleep 3; kill -TERM $JPID; wait $JPID 2>/dev/null
cek "SIGTERM: berhenti di antara dua record" "$(wc -l < diproses.txt | tr -d ' ')" '^([1-9]|1[0-9]|2[0-5])$'
jalan $K --lab.proses-ms=50 --lab.topik=uji-$S-c --lab.group=uji-$S-c; sleep 14; henti
cek "SIGTERM: setelah restart tidak ada ganda" "$(hitung)" 'unik=40 ganda=0'
cek "config: cooperative dan immediate-stop" "$(grep -cE '^[^#]*(CooperativeStickyAssignor|immediate-stop=true)' src/main/resources/application.properties)" '^2$'

for t in a b c; do kc kafka-topics.sh --delete --topic uji-$S-$t --bootstrap-server kafka:9092 > /dev/null; kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group uji-$S-$t > /dev/null; done
rm -f uji-app.log diproses.txt
exit $gagal
