#!/usr/bin/env bash
# Uji kontrak lab 9-99. Jalankan dari folder proyek: bash $A/uji.sh
# Mencetak satu baris per janji di KONTRAK.md. Menambah data latihan di database lab.
[ -f compose.yaml ] && [ -f KONTRAK.md ] || { echo "jalankan dari folder proyek lab"; exit 1; }
S1=http://localhost:58990
S2=http://localhost:58991
pm() { docker compose exec -T primary psql -U idp -d idplab -tAc "$1" < /dev/null; }
rc() { docker compose exec -T redis redis-cli "$@" < /dev/null; }
get() { curl -s -m 15 "$@"; }
post() { curl -s -m 30 -X POST "$@"; }
hasil() { if [ "$2" = 0 ]; then echo "$1 lulus"; else echo "$1 gagal"; fi; }
hitung() { cat a.log b.log | grep -c "HITUNG produk $1\$"; }
T=$(mktemp -d)
bereskan() { post "$S1/admin/bayar?ms=200" >/dev/null; rm -f "$T"/*; rmdir "$T"; }
trap bereskan EXIT
trap 'exit 1' INT TERM
get -f -o /dev/null $S1/api/laporan && get -f -o /dev/null $S2/api/laporan || { echo "dua instance belum menjawab; jalankan: nyala"; exit 1; }
u=uji$$-$RANDOM

h=$((20000 + RANDOM % 9000))
get -o /dev/null $S1/api/produk/2
post "$S1/admin/harga/2?harga=$h"
get $S2/api/produk/2 | grep -qE "\"harga\" *: *$h[,}]"; hasil J1 $?

sleep 3
id=$(post -H "X-User: $u" "$S1/api/pesanan?produk=3" | sed -n 's/.*"id":\([0-9]*\).*/\1/p')
get -H "X-User: $u" $S2/api/pesanan | grep -qE "[[,]${id:-x}[],]"; hasil J2 $?

for i in $(seq 40); do
  s=$S1; [ $((i % 2)) = 0 ] && s=$S2
  curl -s -m 30 -o /dev/null -w '%{http_code}\n' -X POST -H "X-User: v$u" $s/api/voucher > "$T/v$i" &
done
wait
n=$(cat "$T"/v* | grep -c '^200$')
echo "   (voucher berhasil: $n dari 40)"
[ "$n" = 5 ]; hasil J3 $?

tgl=$(printf '%04d-%02d-%02d' $((2100 + RANDOM % 800)) $((1 + RANDOM % 12)) $((1 + RANDOM % 28)))
post -o /dev/null "$S1/admin/rekap?tanggal=$tgl" &
post -o /dev/null "$S2/admin/rekap?tanggal=$tgl" &
wait
n=$(pm "SELECT count(*) FROM rekap WHERE tanggal = '$tgl'")
echo "   (baris rekap: $n)"
[ "$n" = 1 ]; hasil J4 $?

post "$S1/admin/bayar?ms=3000"
for i in $(seq 8); do post -o /dev/null -H "X-User: b$u" "$S1/api/pesanan?produk=4" & done
sleep 1.5
diam=$(pm "SELECT count(*) FROM pg_stat_activity WHERE state = 'idle in transaction'")
r=$(curl -s -m 40 -o /dev/null -w '%{http_code} %{time_total}' $S1/api/produk/5/stok)
echo "   (koneksi menunggu dalam transaksi: $diam; halaman stok: $r detik)"
[ "$diam" = 0 ] && echo "$r" | awk '{exit !($1 == 200 && $2 < 1)}'; hasil J5 $?
wait
post "$S1/admin/bayar?ms=200"

rc DEL produk:6 >/dev/null
n0=$(hitung 6)
for i in $(seq 30); do
  s=$S1; [ $((i % 2)) = 0 ] && s=$S2
  curl -s -m 30 -o /dev/null -w '%{http_code}\n' $s/api/produk/6 > "$T/p$i" &
done
wait
sleep 1
n=$(( $(hitung 6) - n0 )); ok=$(cat "$T"/p* | grep -c '^200$')
echo "   (hitungan berat: $n; berhasil: $ok dari 30)"
[ "$ok" = 30 ] && [ "$n" -le 2 ]; hasil J6 $?

get -o /dev/null $S1/api/produk/7
sleep 1
n0=$(hitung 7)
get -o /dev/null $S1/api/produk/7; get -o /dev/null $S2/api/produk/7
sleep 1
[ "$(hitung 7)" = "$n0" ] && get $S1/api/laporan | grep -q '"dari":"replica"'; hasil J7 $?
