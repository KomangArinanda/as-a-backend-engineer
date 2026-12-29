#!/bin/sh
# Menyiapkan latihan Break-it. Mentee tidak perlu membuka berkas ini.
# Pakai: sh rusak.sh 1|2|pulih
set -eu
asal=$(cd "$(dirname "$0")" && pwd)
dasar="$HOME/labs/deploy-vps"
case "${1:-}" in
  1|2)
    tujuan="$dasar/breakit/$1"
    mkdir -p "$tujuan/nginx"
    cp "$asal/App.java" "$asal/Dockerfile" "$tujuan/"
    base64 -d < "$asal/latihan-$1-a.dat" > "$tujuan/compose.yaml"
    base64 -d < "$asal/latihan-$1-b.dat" > "$tujuan/nginx/default.conf"
    ;;
  pulih)
    if [ -d "$dasar/breakit" ]; then
      mv "$dasar/breakit" "$dasar/breakit-selesai-$(date +%s)"
    fi
    ;;
  *)
    echo "pakai: sh rusak.sh 1|2|pulih" >&2
    exit 1
    ;;
esac
echo "siap"
