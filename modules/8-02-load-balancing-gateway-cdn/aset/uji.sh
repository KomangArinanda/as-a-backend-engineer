#!/bin/sh
# Pemeriksa tugas mandiri. Jalankan dari folder lab: sh $A/uji.sh
G=http://127.0.0.1:58823
kode() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
kepala() { curl -s -D - -o /dev/null "$@" | tr -d '\r'; }
nilai() { grep -i "^$1:" | head -1 | cut -d' ' -f2-; }
siap() {
  for i in $(seq 120); do
    curl -sf -o /dev/null http://127.0.0.1:58820/api/produk/1 &&
      curl -sf -o /dev/null http://127.0.0.1:58821/api/produk/1 && return 0
    sleep 1
  done
  echo "app belum siap, lihat: docker compose logs app1 app2"; exit 1
}
muat() {
  docker compose exec -T web nginx -t -q || exit 1
  docker compose exec -T web nginx -s reload >/dev/null 2>&1; sleep 2
}
gagal() {
  n=0
  for i in $(seq 10); do [ "$(kode $G/api/produk/1)" = 200 ] || n=$((n + 1)); done
  echo $n
}
siap; muat

a=tidak; b=tidak
for i in $(seq 10); do
  case "$(kepala $G/api/produk/1 | nilai x-instance)" in app1) a=ya ;; app2) b=ya ;; esac
done
echo "sebaran   app1=$a app2=$b"

curl -s -o /dev/null -X POST 'http://127.0.0.1:58821/admin/sakit?nyala=true'
echo "sakit     gagal=$(gagal)"
curl -s -o /dev/null -X POST 'http://127.0.0.1:58821/admin/sakit?nyala=false'
muat

curl -s -o /dev/null -X POST http://127.0.0.1:58821/admin/mati; sleep 2
echo "mati      gagal=$(gagal)"
docker compose up -d --force-recreate app2 >/dev/null 2>&1; siap; muat

S="$G/statis/app.css?u=$$-$(date +%s)"
kepala "$S" >/dev/null
echo "statis    kedua=$(kepala "$S" | nilai x-cache)"

salah=0
for t in ani-$$ budi-$$ cici-$$; do
  curl -s -H "Authorization: $t" $G/api/akun | grep -q "\"$t\"" || salah=$((salah + 1))
done
echo "akun      salah-orang=$salah"

info=$(curl -s -H 'X-User: admin' -H 'X-Forwarded-For: 203.0.113.9' $G/api/info)
u=diteruskan; echo "$info" | grep -q '"X-User":"admin"' || u=dibuang
f=diteruskan; echo "$info" | grep -q '203\.0\.113\.9' || f=ditimpa
echo "header    x-user=$u xff=$f"

echo "admin     status=$(kode -X POST "$G/admin/tunda?ms=0")"

sleep 3
besar=$(head -c 2000 /dev/zero | tr '\0' a | kode -H 'Content-Type: text/plain' --data-binary @- $G/api/ulasan)
runtun=tidak
for i in $(seq 10); do
  [ "$(kode -H 'Content-Type: text/plain' -d bagus $G/api/ulasan)" = 429 ] && runtun=429
done
echo "batas     besar=$besar beruntun=$runtun"
