#!/usr/bin/env bash
# Menyiapkan database insiden idpcheck dari idplab. Jalankan dari ~/labs/db: bash sql/siapkan.sh
# Aman diulang: database idpcheck dibangun ulang dari nol tiap kali.
set -euo pipefail
cd "$(dirname "$0")/.."
adm() { docker compose exec -T db psql -U idp -d postgres -v ON_ERROR_STOP=1 -q "$@"; }
chk() { docker compose exec -T db psql -U idp -d idpcheck -v ON_ERROR_STOP=1 -q "$@"; }
docker compose up -d --wait
n=$(docker compose exec -T db psql -U idp -d idplab -At -c "SELECT count(*) FROM transactions")
[ "$n" = "2000000" ] || { echo "idplab harus berisi 2.000.000 baris transactions (modul 3-01), ada: $n"; exit 1; }
# CREATE DATABASE ... TEMPLATE butuh idplab tanpa sesi lain: tutup psql yang masih terbuka di idplab.
adm -c "SET client_min_messages = warning" -c "DROP DATABASE IF EXISTS idpcheck WITH (FORCE)" -c "CREATE DATABASE idpcheck TEMPLATE idplab"
chk -f /sql/insiden.sql
# Sesi zombi: satu instance aplikasi membuka transaksi, mengunci satu baris, lalu macet.
docker compose exec -d -T db sh -c '(echo "BEGIN; UPDATE flash_items SET stock = stock WHERE id = 2;"; sleep 7200) | psql -U idp -d idpcheck -q'
sleep 2
echo "idpcheck siap. Sesi tertahan: $(chk -At -c "SELECT count(*) FROM pg_stat_activity WHERE datname='idpcheck' AND state LIKE 'idle in transaction%'")"
