#!/usr/bin/env bash
# Menyalin tabel promo dari s0 ke s1 lewat jaringan "repl". Jalankan sekali dari folder lab.
set -euo pipefail
docker compose exec -T s0 psql -q -v ON_ERROR_STOP=1 -U idp -d idplab -c "CREATE PUBLICATION terbitan_promo FOR TABLE promo"
docker compose exec -T s1 sh -c 'printf "CREATE SUBSCRIPTION salinan CONNECTION \047host=s0-repl user=idp dbname=idplab password=%s\047 PUBLICATION terbitan_promo;\n" "$POSTGRES_PASSWORD" | psql -q -v ON_ERROR_STOP=1 -U idp -d idplab'
echo "replikasi promo aktif: s0 -> s1"
