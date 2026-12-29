#!/usr/bin/env bash
# Skrip Break-it modul 9-08. Jalankan dari ~/labs/track9/9-08. Jangan baca isinya sebelum diagnosis selesai.
#   bash rusak.sh 1|2    menerapkan skenario
#   bash rusak.sh pulih  membatalkan skenario
set -euo pipefail
J=src/main/java/lab/idp/toko/KunciShard.java
[ -f compose.yaml ] && [ -f "$J" ] || { echo "jalankan dari folder ~/labs/track9/9-08" >&2; exit 1; }
sql() { docker compose exec -T s0 psql -q -v ON_ERROR_STOP=1 -U idp -d idplab >/dev/null; }
jaringan=idp-lab-9-08_repl
case "${1:-}" in
  1)
    [ -f .cadangan-kunci ] || cp "$J" .cadangan-kunci
    sed -e 's/NAMA = "pembeli_id"/NAMA = "toko_id"/' -e 's/return pembeliId;/return tokoId;/' .cadangan-kunci > "$J"
    echo "Skenario 1 diterapkan."
    ;;
  2)
    base64 -d <<'DATA' | sql
QUxURVIgU1lTVEVNIFNFVCBzeW5jaHJvbm91c19zdGFuZGJ5X25hbWVzID0gJ3NhbGluYW4nOwpT
RUxFQ1QgcGdfcmVsb2FkX2NvbmYoKTsK
DATA
    docker network disconnect "$jaringan" "$(docker compose ps -q s1)"
    echo "Skenario 2 diterapkan."
    ;;
  pulih)
    if [ -f .cadangan-kunci ]; then cp .cadangan-kunci "$J"; fi
    printf 'ALTER SYSTEM RESET synchronous_standby_names;\nSELECT pg_reload_conf();\n' | sql
    docker network connect "$jaringan" "$(docker compose ps -q s1)" 2>/dev/null || true
    echo "Lab dipulihkan."
    ;;
  *)
    echo "pakai: bash rusak.sh 1|2|pulih" >&2
    exit 1
    ;;
esac
