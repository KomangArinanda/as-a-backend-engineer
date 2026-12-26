#!/usr/bin/env bash
# Uji perilaku lab 6-99. Jalankan dari folder proyek: bash $A/uji.sh
# Menyalakan stub (58692) dan dua aplikasi (58690, 58691), dan hanya mematikan proses itu.
A=$(cd "$(dirname "$0")" && pwd)
[ -f Stub.java ] && [ -f cp.txt ] || { echo "jalankan dari folder proyek lab"; exit 1; }
for p in 58690 58691 58692; do
  curl -s -m 1 -o /dev/null localhost:$p && { echo "port $p masih dipakai. Matikan app dan stub lab dulu."; exit 1; }
done
./mvnw -q -DskipTests clean compile || exit 1
export JWT_SECRET="$(cat .jwt-secret)"
export DB_PASSWORD="$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)"
APP=; APP2=; STUB=
henti() { [ -n "$1" ] && kill $1 2>/dev/null && wait $1 2>/dev/null; }
trap 'henti "$APP"; henti "$APP2"; henti "$STUB"' EXIT
trap 'exit 1' INT TERM
jalankan() { # port berkas-log
  : > $2
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.order.OrderServiceApplication --server.port=$1 > $2 2>&1 &
  BARU=$!
  for i in $(seq 90); do
    grep -q 'Started OrderServiceApplication' $2 && return 0
    kill -0 $BARU 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat $2"; henti $BARU; exit 1
}
java -Xmx48m Stub.java 58692 > uji-stub.log 2>&1 &
STUB=$!
for i in $(seq 30); do curl -s -m 1 -o /dev/null localhost:58692/_admin/stats && break; sleep 1; done

U=localhost:58690
SATU="Authorization: Bearer $(sh "$A/token.sh" 1)"
DUA="Authorization: Bearer $(sh "$A/token.sh" 2)"
kode() { curl -s -m 20 -o /dev/null -w '%{http_code}' "$@"; }
buat() { curl -s -m 20 -H "$SATU" -H 'Content-Type: application/json' \
  -d '{"total":100,"email":"budi@contoh.id","nomorKartu":"4111111111111111"}' $U/orders | sed -n 's/.*"id":\([0-9]*\).*/\1/p'; }
psqlq() { docker compose exec -T db psql -U idp -d idpspring -tAc "$1" < /dev/null; }

jalankan 58690 uji-app.log
APP=$BARU
pemanasan=$(buat)
kode -H "$SATU" $U/orders/$pemanasan > /dev/null

id=$(buat)
lain=$(kode -H "$DUA" $U/orders/$id)
case $lain in 403|404) lain=ditolak ;; esac
echo "pemilik      sendiri=$(kode -H "$SATU" $U/orders/$id) orang-lain=$lain tanpa-token=$(kode $U/orders/$id)"
echo "bayar-lain   status=$(kode -X POST -H "$DUA" $U/orders/$id/bayar | sed 's/40[34]/ditolak/')"

env=tertutup; [ "$(kode $U/actuator/env)" = 200 ] && env=terbuka
echo "actuator     health=$(kode $U/actuator/health) env=$env"

T=$(date +%s)
printf '\211PNG\r\n\032\nisi' > uji-bukti.png
printf 'bukan gambar' > uji-teks.png
unggah() { kode -H "$1" -F "file=@$2;filename=$3" $U/orders/$id/bukti; }
sah=$(unggah "$SATU" uji-bukti.png bukti-$T.png)
unggah "$SATU" uji-bukti.png ../kabur-$T.png > /dev/null
keluar=tidak; [ -e kabur-$T.png ] && keluar=ya
echo "upload       sah=$sah keluar-folder=$keluar bukan-png=$(unggah "$SATU" uji-teks.png palsu-$T.png) milik-orang=$(unggah "$DUA" uji-bukti.png lain-$T.png | sed 's/40[34]/ditolak/')"

m=$(date +%s%N)
id=$(buat)
ms=$(( ($(date +%s%N) - m) / 1000000 ))
cepat=tidak; [ $ms -lt 1000 ] && cepat=ya
henti $APP; APP=
email=hilang; grep -q "email terkirim order=$id\$" uji-app.log && email=terkirim
echo "async        respons-cepat=$cepat email-sesudah-shutdown=$email"
bocor=$(grep -cE '4111111111111111|budi@contoh\.id' uji-app.log)
echo "log          baris-berisi-rahasia=$([ "$bocor" = 0 ] && echo 0 || echo ada)"

jalankan 58690 uji-app.log
APP=$BARU
id=$(buat)
a=$(kode -X POST -H "$SATU" $U/orders/$id/bayar)
echo "bayar        normal=$a db=$(psqlq "SELECT status FROM orders WHERE id=$id")"

curl -s -o /dev/null "localhost:58692/_admin/set?delayMs=12000"
x=$(buat); y=$(buat); z=$(buat)
m=$(date +%s)
kode -X POST -H "$SATU" $U/orders/$x/bayar > uji-macet.txt & B1=$!
kode -X POST -H "$SATU" $U/orders/$y/bayar > /dev/null & B2=$!
sleep 1
lihat=$(kode -m 5 -H "$SATU" $U/orders/$z)
wait $B1
cepat=tidak; [ $(( $(date +%s) - m )) -le 6 ] && cepat=ya
wait $B2
echo "gateway-macet status=$(cat uji-macet.txt) cepat=$cepat baca-order=$lihat db=$(psqlq "SELECT status FROM orders WHERE id=$x")"
curl -s -o /dev/null "localhost:58692/_admin/set?delayMs=0"

jalankan 58691 uji-app2.log
APP2=$BARU
ids=$(psqlq "WITH b AS (INSERT INTO orders (pemilik, total, perlu_pengingat) SELECT '1', 100, true FROM generate_series(1, 8) RETURNING id) SELECT string_agg(id::text, ',') FROM b")
for i in $(seq 30); do
  [ "$(psqlq "SELECT count(DISTINCT order_id) FROM pengingat WHERE order_id IN ($ids)")" = 8 ] && break
  sleep 1
done
sleep 5
echo "pengingat    order=$(psqlq "SELECT count(DISTINCT order_id) FROM pengingat WHERE order_id IN ($ids)") ganda=$(psqlq "SELECT count(*) - count(DISTINCT order_id) > 0 FROM pengingat WHERE order_id IN ($ids)" | sed 's/^t$/ya/;s/^f$/tidak/')"
rm uji-bukti.png uji-teks.png uji-macet.txt
