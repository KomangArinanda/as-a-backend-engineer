#!/bin/sh
# Dipakai untuk menyiapkan latihan Break-it. Mentee tidak perlu membuka berkas ini.
# Pakai: sh rusak.sh 1|2|pulih
set -eu
asal=$(cd "$(dirname "$0")" && pwd)
dasar="$HOME/labs/docker-dasar"
case "${1:-}" in
  1|2)
    tujuan="$dasar/breakit/$1"
    mkdir -p "$tujuan"
    cp "$asal/App.java" "$tujuan/App.java"
    base64 -d < "$asal/latihan-$1-a.dat" > "$tujuan/Dockerfile"
    base64 -d < "$asal/latihan-$1-b.dat" > "$tujuan/compose.yaml"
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
