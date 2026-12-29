#!/usr/bin/env bash
# Skrip Break-it modul 9-07. Jalankan dari ~/labs/track9/9-07. Jangan baca isinya sebelum diagnosis selesai.
#   bash rusak.sh 1|2    menerapkan skenario
#   bash rusak.sh pulih  membatalkan setelan yang diubah skenario 1
set -euo pipefail
[ -f compose.yaml ] && [ -f replica.sh ] || { echo "jalankan dari folder ~/labs/track9/9-07" >&2; exit 1; }
kirim() { docker compose exec -T replica psql -q -v ON_ERROR_STOP=1 >/dev/null; }
case "${1:-}" in
  1)
    base64 -d <<'DATA' | kirim
QUxURVIgU1lTVEVNIFNFVCByZWNvdmVyeV9taW5fYXBwbHlfZGVsYXkgPSAnMTBzJzsKU0VMRUNU
IHBnX3JlbG9hZF9jb25mKCk7Cg==
DATA
    sleep 1
    echo "Skenario 1 diterapkan."
    ;;
  2)
    eval "$(echo ZG9ja2VyIGNvbXBvc2Ugc3RvcCBwcmltYXJ5Cg== | base64 -d)" >/dev/null 2>&1
    echo "Skenario 2 diterapkan."
    ;;
  pulih)
    base64 -d <<'DATA' | kirim
QUxURVIgU1lTVEVNIFJFU0VUIHJlY292ZXJ5X21pbl9hcHBseV9kZWxheTsKU0VMRUNUIHBnX3Jl
bG9hZF9jb25mKCk7Cg==
DATA
    echo "Setelan replica dikembalikan."
    ;;
  *)
    echo "pakai: bash rusak.sh 1|2|pulih" >&2
    exit 1
    ;;
esac
