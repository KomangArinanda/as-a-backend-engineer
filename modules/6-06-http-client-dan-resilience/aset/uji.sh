#!/bin/sh
# Uji lab 6-06. Jalankan dari folder proyek: sh $A/uji.sh
# Menyalakan stub (58662) dan aplikasi (58660) sendiri, dan hanya mematikan proses itu.
APP_URL=http://localhost:58660
STUB_URL=http://localhost:58662
[ -f Stub.java ] && [ -f cp.txt ] || { echo "jalankan dari folder proyek lab"; exit 1; }
for u in $APP_URL/ping $STUB_URL/_admin/stats; do
  curl -s -m 1 -o /dev/null $u && { echo "port masih dipakai ($u). Matikan app dan stub lab dulu."; exit 1; }
done
./mvnw -q -DskipTests compile || exit 1
export SPRING_DATASOURCE_PASSWORD="$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)"
APP=; STUB=; P=u$(date +%s)
tutup() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
trap 'tutup; [ -n "$STUB" ] && kill $STUB 2>/dev/null' EXIT
trap 'exit 1' INT TERM
java -Xmx48m Stub.java 58662 > uji-stub.log 2>&1 &
STUB=$!
for i in $(seq 30); do curl -s -m 1 -o /dev/null $STUB_URL/_admin/stats && break; sleep 1; done
# app baru untuk tiap kelompok, supaya circuit breaker mulai dari tertutup
mulai() {
  tutup
  curl -s -o /dev/null $STUB_URL/_admin/reset
  : > uji-app.log
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.bayar.BayarApplication \
    --server.port=58660 --spring.datasource.hikari.maximum-pool-size=2 > uji-app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started BayarApplication' uji-app.log && return 0
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat uji-app.log"; exit 1
}
atur() { curl -s -o /dev/null "$STUB_URL/_admin/set?$1"; }
stat() { curl -s "$STUB_URL/_admin/stats?orderId=$2" | tr ' ' '\n' | sed -n "s/^$1=//p"; }
bayar() { curl -s -m 20 -o /dev/null -w '%{http_code}' -X POST "$APP_URL/orders/$1/pay?amount=${2:-100}"; }
cek() { curl -s -m 1 -o /dev/null -w '%{http_code}' "$APP_URL$1"; }

mulai
a=$(bayar $P-1); b=$(bayar $P-1)
echo "normal         bayar=$a ulang=$b tagihan=$(stat tagihan $P-1) panggilan=$(stat panggilan)"

mulai
a=$(bayar $P-2 13)
echo "ditolak        status=$a panggilan=$(stat panggilan)"

mulai
atur fail=1; a=$(bayar $P-3)
echo "gangguan       status=$a panggilan=$(stat panggilan) tagihan=$(stat tagihan $P-3)"

mulai
atur lose=1; a=$(bayar $P-4)
echo "jawaban-hilang status=$a tagihan=$(stat tagihan $P-4)"

mulai
atur delayMs=10000
T=$(date +%s)
bayar $P-5 > uji-macet.txt & B=$!
for n in 1 2 3; do bayar $P-5-$n > /dev/null & done
sleep 1; ping=$(cek /ping); db=$(cek /orders/$P-1)
wait $B
cepat=tidak; [ $(( $(date +%s) - T )) -le 8 ] && cepat=ya
echo "macet          status=$(cat uji-macet.txt) cepat=$cepat ping=$ping db=$db"

mulai
a=$(bayar $P-6); curl -s -o /dev/null $STUB_URL/_admin/reset
atur lose=-1; b=$(bayar $P-7)
atur lose=0; c=$(bayar $P-7)
echo "pulih          hilang=$b diulang=$c tagihan=$(stat tagihan $P-7)"

mulai
atur delayMs=700
PIDS=; for n in $(seq 20); do bayar $P-8-$n > /dev/null & PIDS="$PIDS $!"; done
sleep 0.3; ping=$(cek /ping)
for x in $PIDS; do wait $x; done
batas=tidak; [ "$(stat maxSerentak)" -le 8 ] && batas=ya
echo "banjir         ping=$ping serentak-maks-8=$batas"

mulai
atur fail=-1
n=0; for i in $(seq 20); do [ "$(bayar $P-9-$i)" = 202 ] && n=$((n+1)); done
s=tertutup; [ "$(stat panggilan)" -le 15 ] && s=terbuka
echo "mati           pending=$n/20 sirkuit=$s"
atur fail=0; sleep 6
echo "sembuh         status=$(bayar $P-10)"
rm uji-macet.txt
