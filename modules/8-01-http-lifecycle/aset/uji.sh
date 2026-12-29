#!/bin/sh
# Pemeriksa tugas mandiri. Jalankan dari folder lab: sh $A/uji.sh
k() { docker compose exec -T klien curl -s --cacert /certs/toko.crt "$@"; }
U=https://toko.lab/api/produk/1
kepala() { k -D - -o /dev/null "$@" | tr -d '\r'; }
nilai() { grep -i "^$1:" | head -1 | cut -d' ' -f2-; }
status() { k -o /dev/null -w '%{http_code}' "$@"; }

h=$(kepala $U); e1=$(echo "$h" | nilai etag); cc=$(echo "$h" | nilai cache-control)
ada=tidak; [ -n "$e1" ] && ada=ya
echo "awal      status=$(status $U) etag=$ada cache-control=$cc"

cocok=$(k -o /dev/null -w '%{http_code} byte-body=%{size_download}' -H "If-None-Match: ${e1:-kosong}" $U)
echo "cocok     status=$cocok"

H=$((90000 + $$ % 9000))
k -o /dev/null -X PUT "$U/harga?nilai=$H"
e2=$(kepala $U | nilai etag)
ubah=tetap; [ -n "$e2" ] && [ "$e1" != "$e2" ] && ubah=berubah
echo "ubah      etag=$ubah"
echo "etag-lama status=$(status -H "If-None-Match: ${e1:-kosong}" $U)"

K=https://toko.lab/katalog/1
k -o /dev/null $K
k -o /dev/null -X PUT "$U/harga?nilai=$((H + 1))"
harga=basi; k $K | grep -q "\"harga\":$((H + 1))," && harga=baru
echo "katalog   harga=$harga"
