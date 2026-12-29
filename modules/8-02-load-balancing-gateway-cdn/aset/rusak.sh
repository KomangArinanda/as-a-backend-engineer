#!/bin/sh
# Sabotase Break-it. Jalankan dari folder lab: sh $A/rusak.sh 1|2|pulih
[ -f compose.yaml ] || { echo "jalankan dari folder lab"; exit 1; }
D=nginx/conf.d
simpan() {
  mkdir -p cadangan
  for f in toko upstream; do [ -f cadangan/$f.conf ] || cp $D/$f.conf cadangan/$f.conf; done
}
muat() {
  docker compose exec -T web nginx -t -q || exit 1
  docker compose exec -T web nginx -s reload >/dev/null 2>&1; sleep 2
}
siap() {
  for i in $(seq 120); do
    curl -sf -o /dev/null http://127.0.0.1:58820/api/produk/1 &&
      curl -sf -o /dev/null http://127.0.0.1:58821/api/produk/1 && return 0
    sleep 1
  done
  echo "app belum siap"; exit 1
}
buka() { echo "$1" | base64 -d > "$2"; }
DASAR=bG9nX2Zvcm1hdCBqZWphayAnJHJlcXVlc3RfaWQgIiRyZXF1ZXN0IiAkc3RhdHVzIHVwc3RyZWFtPSR1cHN0cmVhbV9hZGRyICcKICAgICAgICAgICAgICAgICAndXN0YXR1cz0kdXBzdHJlYW1fc3RhdHVzIHVydD0kdXBzdHJlYW1fcmVzcG9uc2VfdGltZSc7CgpzZXJ2ZXIgewogICAgbGlzdGVuIDgwOwogICAgYWNjZXNzX2xvZyAvdmFyL2xvZy9uZ2lueC9hY2Nlc3MubG9nIGplamFrOwogICAgcHJveHlfc2V0X2hlYWRlciBIb3N0ICRob3N0OwogICAgbG9jYXRpb24gLyB7CiAgICAgICAgcHJveHlfcGFzcyBodHRwOi8vYXBsaWthc2k7CiAgICB9Cn0K
case "$1" in
  1) simpan
     docker compose up -d app1 app2 >/dev/null 2>&1; siap
     buka $DASAR $D/toko.conf
     buka dXBzdHJlYW0gYXBsaWthc2kgewogICAgc2VydmVyIGFwcDE6ODA4MDsKICAgIHNlcnZlciBhcHAyOjgwODA7Cn0K $D/upstream.conf
     muat ;;
  2) simpan
     siap
     buka $DASAR $D/toko.conf
     buka dXBzdHJlYW0gYXBsaWthc2kgewogICAgc2VydmVyIGFwcDE6ODA4MCBtYXhfZmFpbHM9MDsKICAgIHNlcnZlciBhcHAyOjgwODAgbWF4X2ZhaWxzPTA7Cn0KcHJveHlfbmV4dF91cHN0cmVhbSBvZmY7CnByb3h5X2Nvbm5lY3RfdGltZW91dCAxczsK $D/upstream.conf
     muat
     curl -s -o /dev/null -X POST http://127.0.0.1:58821/admin/mati; sleep 2 ;;
  pulih)
     [ -f cadangan/toko.conf ] && mv cadangan/toko.conf $D/toko.conf
     [ -f cadangan/upstream.conf ] && mv cadangan/upstream.conf $D/upstream.conf
     docker compose up -d --force-recreate app1 app2 >/dev/null 2>&1; siap; muat ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
echo "selesai"
