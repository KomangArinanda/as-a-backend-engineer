#!/bin/bash
# Uji perilaku untuk review (mentor). MENULIS data lab, lalu mengembalikannya ke awal.
# Jalankan dari folder proyek sesudah ". $A/bantu.sh" dan "nyala": bash $A/uji.sh
B="localhost:${APP_PORT:-58990}/api"
pq() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -qtA -F ' ' -v ON_ERROR_STOP=1 -c "$1"); }
reset() {
  pq "DELETE FROM order_items WHERE order_id > 200; DELETE FROM orders WHERE id > 200;
      UPDATE stok SET sisa = 100 WHERE sisa <> 100; DELETE FROM audit_log WHERE id > 0" > /dev/null
}
reset || exit 1
T=$(mktemp -d)

# 200 request ringkasan, 20 bersamaan: ada yang menjawab data pelanggan lain?
seq 200 | xargs -P 20 -I{} sh -c 'i=$(( {} % 20 + 1 ))
  curl -s -m 30 "$0/pelanggan/$i/ringkasan" | grep -q "\"pelangganId\":$i," || echo salah' "$B" > $T/salah
[ -s $T/salah ] && echo "ringkasan-paralel salah=ada" || echo "ringkasan-paralel salah=0"

q() {
  a=$(grep -c 'org.hibernate.SQL' app.log); k=$(curl -s -o /dev/null -w '%{http_code}' "$B/orders?size=$1")
  b=$(grep -c 'org.hibernate.SQL' app.log)
  if [ "$k" = 200 ] && [ $((b - a)) -le 4 ]; then echo hemat; else echo boros; fi
}
echo "daftar query-10=$(q 10) query-50=$(q 50)"

kode() { curl -s -m 30 -o $T/body -w '%{http_code}' -H 'Content-Type: application/json' "$@"; }
bersih() { grep -qiE 'exception|org\.|java\.|select |insert |constraint|violates|RAHASIA|internalNote' $T/body && echo bocor || echo bersih; }
k=$(kode "$B/orders/1"); echo "detail $k $(bersih)"
k=$(kode "$B/orders/999999"); echo "order-tak-ada $k $(bersih)"
k=$(kode "$B/pelanggan/999999/ringkasan"); echo "pelanggan-tak-ada $k $(bersih)"
k=$(kode "$B/orders?size=1000"); echo "size-berlebihan $k $(bersih)"

potret() { pq "SELECT (SELECT count(*) FROM orders), (SELECT count(*) FROM order_items),
  (SELECT sum(sisa) FROM stok), (SELECT count(*) FROM audit_log)"; }
kirim() { # nama body
  read -r o i s a <<<"$(potret)"
  k=$(kode -d "$2" "$B/orders")
  read -r o2 i2 s2 a2 <<<"$(potret)"
  printf '%s %s %s orders=%+d items=%+d stok=%+d audit=%+d\n' "$1" "$k" "$(bersih)" \
    $((o2 - o)) $((i2 - i)) $((s2 - s)) $((a2 - a))
}
kopi='{"produk":"Kopi Susu","jumlah":2}'
kirim sukses "{\"customerId\":1,\"catatan\":\"tanpa gula\",\"items\":[$kopi,{\"produk\":\"Teh Tarik\",\"jumlah\":1}]}"
echo "total-sukses $(pq 'SELECT total_amount FROM orders ORDER BY id DESC LIMIT 1')"
kirim stok-habis "{\"customerId\":2,\"items\":[$kopi,{\"produk\":\"Roti Bakar\",\"jumlah\":999}]}"
kirim jumlah-minus '{"customerId":1,"items":[{"produk":"Kopi Susu","jumlah":-5}]}'
kirim items-kosong '{"customerId":1,"items":[]}'
kirim tanpa-customer "{\"items\":[$kopi]}"
kirim produk-asing '{"customerId":1,"items":[{"produk":"Pizza","jumlah":1}]}'
kirim pelanggan-asing "{\"customerId\":999999,\"items\":[$kopi]}"

# 40 order, 20 bersamaan, stok cukup: semuanya harus 201.
reset
seq 40 | xargs -P 20 -I{} curl -s -m 60 -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' \
  -d '{"customerId":1,"items":[{"produk":"Kopi Susu","jumlah":1}]}' "$B/orders" > $T/paralel
[ "$(grep -c '^201$' $T/paralel)" = 40 ] && echo "order-paralel gagal=0" || echo "order-paralel gagal=ada"
reset
