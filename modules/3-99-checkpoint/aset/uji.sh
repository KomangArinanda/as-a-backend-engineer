# Perkakas tim QA. Muat di tiap terminal: source sql/uji.sh  (dari ~/labs/db)
pc() { docker compose exec -T -e PGOPTIONS='-c lock_timeout=5s' db psql -U idp -d idpcheck -v ON_ERROR_STOP=1 -q "$@"; }
# flash <skrip> <jeda>: reset item 2 (stok 100), 12 pembeli membeli 10 unit bersamaan, cetak stok dan terjual.
flash() {
  pc -c "UPDATE flash_items SET stock = 100 WHERE id = 2" -c "DELETE FROM flash_orders WHERE item_id = 2" || return 1
  for n in $(seq 1 12); do pc -v item=2 -v buyer=P$n -v qty=10 -v jeda=$2 -f /sql/$1.sql & done
  wait
  pc -At -c "SELECT 'stok=' || stock FROM flash_items WHERE id = 2" \
         -c "SELECT 'terjual=' || coalesce(sum(qty), 0) || ' order=' || count(*) FROM flash_orders WHERE item_id = 2"
}
# xq <nama> [awalan]: jalankan sql/<nama>.sql dengan variabel jam dan batas terisi (seperti \gset di sql/lama).
# Argumen ketiga dan seterusnya diteruskan ke psql (mis. -At). Contoh: xq q_jam "EXPLAIN (ANALYZE, COSTS OFF)"   atau   xq q_jam
xq() {
  { echo "SELECT date_trunc('hour', max(created_at)) - interval '1 hour' AS jam, max(created_at) - interval '30 days' AS batas FROM transactions \\gset"
    echo "$2"; cat sql/$1.sql; echo ";"; } | pc "${@:3}"
}
