#!/bin/sh
# Uji checkout. MENULIS data: tiap dijalankan, data lab dikembalikan dulu ke awal.
# Tiap baris: kasus, status HTTP, lalu PERUBAHAN di database. Aplikasi harus sedang berjalan.
B="localhost:${APP_PORT:-58080}/checkout"
pq() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -qtA -F ' ' -v ON_ERROR_STOP=1 -c "$1"); }

pq "DELETE FROM order_items WHERE order_id > 50; DELETE FROM orders WHERE id > 50;
    UPDATE stok SET sisa = 100; DELETE FROM audit_log; DELETE FROM poin" > /dev/null || exit 1

potret() {
  pq "SELECT (SELECT count(*) FROM orders), (SELECT count(*) FROM order_items),
             (SELECT sum(sisa) FROM stok), (SELECT count(*) FROM audit_log),
             (SELECT coalesce(sum(total), 0) FROM poin)"
}
uji() { # nama path body
  set -- "$1" "$2" "$3" $(potret)
  nama=$1; path=$2; body=$3; o=$4; i=$5; s=$6; a=$7; p=$8
  kode=$(curl -s -m 30 -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' -d "$body" "$B$path")
  set -- $(potret)
  printf '%-14s %s orders=%+d items=%+d stok=%+d audit=%+d poin=%+d\n' \
    "$nama" "$kode" $(($1 - o)) $(($2 - i)) $(($3 - s)) $(($4 - a)) $(($5 - p))
}
kopi='{"produk":"Kopi Susu","jumlah":2,"harga":18000}'
habis='{"produk":"Roti Bakar","jumlah":999,"harga":15500}'
mahal='{"produk":"Nasi Goreng","jumlah":40,"harga":28000}'

uji sukses        ""       "{\"customerId\":1,\"items\":[$kopi]}"
uji stok-habis    ""       "{\"customerId\":2,\"items\":[$kopi,$habis]}"
uji bayar-ditolak ""       "{\"customerId\":1,\"items\":[$mahal]}"
uji poin-gagal    ""       "{\"customerId\":3,\"items\":[$kopi]}"
uji banyak        /banyak  "[{\"customerId\":1,\"items\":[$kopi]},{\"customerId\":2,\"items\":[$kopi,$habis]}]"
