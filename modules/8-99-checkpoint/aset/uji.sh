#!/usr/bin/env bash
# Uji kontrak lab 8-99. Jalankan dari folder proyek: bash $A/uji.sh
# Mencetak satu baris per janji di KONTRAK.md. Membuat beberapa pesanan baru di database lab.
[ -f compose.yaml ] && [ -f KONTRAK.md ] || { echo "jalankan dari folder proyek lab"; exit 1; }
G=http://127.0.0.1:58893
S2=http://127.0.0.1:58891
RINA='Authorization: kunci-rina'
BUDI='Authorization: kunci-budi'
KURIR='Authorization: kunci-kurir'
T=$(mktemp -d)
pulih() { curl -s -m 3 -o /dev/null -X POST "$S2/admin/sakit?nyala=false"; kill $(jobs -p) 2>/dev/null; rm -f "$T"/*; rmdir "$T"; }
trap pulih EXIT
trap 'exit 1' INT TERM
kode() { curl -s -m 10 -o /dev/null -w '%{http_code}' "$@"; }
hasil() { if [ "$2" = 0 ]; then echo "$1 lulus"; else echo "$1 gagal"; fi; }
baru() { curl -s -m 10 -X POST -H "$RINA" $G/api/pesanan | sed -n 's/.*"id":\([0-9]*\).*/\1/p'; }
curl -sf -m 5 -o /dev/null $G/api/katalog || { echo "pintu depan tidak menjawab; jalankan: siap && muat"; exit 1; }

id=$(baru)
a=$(kode -H "$RINA" $G/api/pesanan/$id); b=$(kode -H "$BUDI" $G/api/pesanan/$id)
[ -n "$id" ] && [ "$a" = 200 ] && { [ "$b" = 404 ] || [ "$b" = 403 ]; }; hasil J1 $?

[ "$(kode -X POST "$G/admin/tunda?ms=0")" = 404 ]; hasil J2 $?

sleep 11
curl -s -m 3 -o /dev/null -X POST "$S2/admin/sakit?nyala=true"
gagal=0
for i in $(seq 8); do
  [ "$(kode "$G/api/katalog?u=$RANDOM$i")" = 200 ] || gagal=1
  [ "$(kode -H "$RINA" "$G/api/pesanan/1?u=$RANDOM$i")" = 200 ] || gagal=1
done
curl -s -m 3 -o /dev/null -X POST "$S2/admin/sakit?nyala=false"
hasil J3 $gagal
sleep 11

id=$(baru)
for i in 1 2 3 4; do
  curl -s -N -m 4 -H "$RINA" $G/api/pesanan/$id/alir > "$T/s$i" &
done
sleep 2
curl -s -m 3 -o /dev/null -X POST -H "$KURIR" "$G/api/pesanan/$id/status?s=DIKIRIM"
sleep 3
[ "$(grep -lE 'data: ?DIKIRIM' "$T"/s? | wc -l)" -eq 4 ]; hasil J4 $?

curl -s -N -m 20 -H "$RINA" $G/api/pesanan/$id/alir > "$T/diam" &
P=$!
sleep 12
kill -0 $P 2>/dev/null && grep -q 'data:' "$T/diam"; hasil J5 $?
kill $P 2>/dev/null

sql() { docker compose logs --no-log-prefix app1 app2 < /dev/null | grep -c ' SQL '; }
sleep 1; n0=$(sql)
curl -s -m 20 -H "$RINA" -H 'Content-Type: application/json' \
  -d '{"query":"{ pesananSaya { id status alamat item { nama qty } } }"}' $G/graphql > "$T/gql"
sleep 1; n=$(( $(sql) - n0 ))
grep -q '"Roti Gandum"' "$T/gql" && [ $n -ge 1 ] && [ $n -le 3 ]; hasil J6 $?

c=$(curl -s -m 10 -o /dev/null -o /dev/null -w '%{num_connects}\n' "$G/api/katalog" "$G/api/katalog" | awk '{s+=$1} END {print s}')
[ "$c" = 1 ]; hasil J7 $?

curl -s -m 5 -o /dev/null $G/api/katalog
curl -s -m 5 -o /dev/null -D - $G/api/katalog | grep -qi '^x-cache: HIT'; hasil J8 $?
