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
    curl -sf -o /dev/null "http://127.0.0.1:$1/api/pesanan/1" && return 0
    sleep 1
  done
  echo "app di port $1 belum siap"; exit 1
}
buka() { echo "$1" | base64 -d > "$2"; }
case "$1" in
  1) simpan
     siap 58840
     buka c2VydmVyIHsKICAgIGxpc3RlbiA4MDsKICAgIGFjY2Vzc19sb2cgL3Zhci9sb2cvbmdpbngvYWNjZXNzLmxvZyBqZWphazsKCiAgICBwcm94eV9odHRwX3ZlcnNpb24gMS4wOwogICAgcHJveHlfc2V0X2hlYWRlciBIb3N0ICRodHRwX2hvc3Q7CiAgICBwcm94eV9pZ25vcmVfaGVhZGVycyBYLUFjY2VsLUJ1ZmZlcmluZzsKICAgIHByb3h5X3JlYWRfdGltZW91dCAyczsKCiAgICBsb2NhdGlvbiAvIHsKICAgICAgICBwcm94eV9wYXNzIGh0dHA6Ly9hcGxpa2FzaTsKICAgIH0KICAgIGxvY2F0aW9uIC93cy8gewogICAgICAgIHByb3h5X2h0dHBfdmVyc2lvbiAxLjE7CiAgICAgICAgcHJveHlfc2V0X2hlYWRlciBIb3N0ICRodHRwX2hvc3Q7CiAgICAgICAgcHJveHlfc2V0X2hlYWRlciBVcGdyYWRlICRodHRwX3VwZ3JhZGU7CiAgICAgICAgcHJveHlfc2V0X2hlYWRlciBDb25uZWN0aW9uICJ1cGdyYWRlIjsKICAgICAgICBwcm94eV9wYXNzIGh0dHA6Ly9hcGxpa2FzaTsKICAgIH0KfQo= $D/toko.conf
     muat ;;
  2) simpan
     siap 58840
     docker compose --profile dua up -d app2 >/dev/null 2>&1; siap 58841
     buka dXBzdHJlYW0gYXBsaWthc2kgewogICAgem9uZSBhcGxpa2FzaSA2NGs7CiAgICBzZXJ2ZXIgYXBwMTo4MDgwOwogICAgc2VydmVyIGFwcDI6ODA4MDsKfQo= $D/upstream.conf
     muat ;;
  pulih)
     [ -f cadangan/toko.conf ] && mv cadangan/toko.conf $D/toko.conf
     [ -f cadangan/upstream.conf ] && mv cadangan/upstream.conf $D/upstream.conf
     muat ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
echo "selesai"
