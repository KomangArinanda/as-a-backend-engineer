#!/bin/sh
# Sabotase Break-it. Jalankan dari folder lab: sh $A/rusak.sh 1|2|pulih
[ -f compose.yaml ] || { echo "jalankan dari folder lab"; exit 1; }
tunggu() {
  for i in $(seq 90); do
    docker compose exec -T klien curl -sf --cacert /certs/toko.crt -o /dev/null https://toko.lab/api/produk/1 && return 0
    sleep 1
  done
  echo "app belum siap"; return 1
}
muat() { docker compose exec -T web nginx -s reload >/dev/null 2>&1; sleep 1; }
case "$1" in
  1) echo a2VlcGFsaXZlX3RpbWVvdXQgMDsK | base64 -d > nginx/lab/koneksi.conf; muat ;;
  2) echo c2VydmljZXM6CiAgYXBwOgogICAgZW52aXJvbm1lbnQ6CiAgICAgIFRPS09fQ0FDSEVfQ09OVFJPTDogInB1YmxpYywgbWF4LWFnZT0zMDAiCg== | base64 -d > compose.override.yaml
     docker compose up -d app >/dev/null 2>&1; muat; tunggu || exit 1 ;;
  pulih)
     echo 'keepalive_timeout 65s;' > nginx/lab/koneksi.conf
     [ -f compose.override.yaml ] && mv compose.override.yaml override.lama
     docker compose up -d --force-recreate app web >/dev/null 2>&1; tunggu || exit 1 ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
echo "selesai"
