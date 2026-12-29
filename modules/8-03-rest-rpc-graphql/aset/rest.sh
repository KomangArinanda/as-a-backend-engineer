#!/bin/sh
# Mengumpulkan data layar "daftar pesanan pelanggan 1" lewat REST, seperti yang dilakukan klien:
# daftar pesanan, pelanggan, detail tiap pesanan, lalu tiap produk yang berbeda.
B=http://127.0.0.1:58830/api
T=$(mktemp) && P=$(mktemp) || exit 1
panggilan=0; byte=0
ambil() {
  n=$(curl -sf -o "$T" -w '%{size_download}' "$1") || { echo "gagal: $1" >&2; exit 1; }
  panggilan=$((panggilan + 1)); byte=$((byte + n))
}
ambil "$B/pesanan?pelangganId=1"
ids=$(grep -o '"id":[0-9]*' "$T" | cut -d: -f2)
ambil "$B/pelanggan/1"
for id in $ids; do
  ambil "$B/pesanan/$id"
  grep -o '"produkId":[0-9]*' "$T" | cut -d: -f2 >> "$P"
done
for id in $(sort -un "$P"); do ambil "$B/produk/$id"; done
rm "$T" "$P"
echo "rest     panggilan=$panggilan byte=$byte"
