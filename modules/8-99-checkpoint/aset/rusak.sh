#!/bin/sh
# Perusak lab 8-99. Jangan dibaca sebelum selesai mendiagnosis. Pakai: sh $A/rusak.sh 1|pulih
[ -f compose.yaml ] && [ -d nginx/tambahan ] || { echo "jalankan dari folder proyek lab"; exit 1; }
muat() { docker compose exec -T web nginx -t -q && docker compose exec -T web nginx -s reload >/dev/null 2>&1; sleep 2; }
case "$1" in
  1)
    echo bG9jYXRpb24gPSAvYXBpL3Blc2FuYW4gewogICAgcHJveHlfcmVhZF90aW1lb3V0IDJzOwogICAgcHJveHlfbmV4dF91cHN0cmVhbSBlcnJvciB0aW1lb3V0IG5vbl9pZGVtcG90ZW50OwogICAgcHJveHlfcGFzcyBodHRwOi8vYXBsaWthc2k7Cn0K | base64 -d > nginx/tambahan/tambahan.conf
    muat || { echo "konfigurasi ditolak Nginx; tunjukkan pesan di atas kepada mentor"; rm nginx/tambahan/tambahan.conf; exit 1; }
    curl -s -m 3 -o /dev/null -X POST 'http://127.0.0.1:58891/admin/tunda?ms=3000'
    echo "perubahan 1 terpasang"
    ;;
  pulih)
    rm -f nginx/tambahan/tambahan.conf
    curl -s -m 3 -o /dev/null -X POST 'http://127.0.0.1:58891/admin/tunda?ms=0'
    muat && echo "lab dipulihkan"
    ;;
  *) echo "pakai: sh \$A/rusak.sh 1|pulih"; exit 1 ;;
esac
