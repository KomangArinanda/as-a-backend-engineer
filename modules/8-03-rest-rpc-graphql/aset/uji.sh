#!/bin/sh
# Pemeriksa tugas mandiri (layar detail pesanan 101). Jalankan dari folder lab: sh $A/uji.sh
B=http://127.0.0.1:58830
G=http://127.0.0.1:58831/lab.idp.pesanan.PesananService/AmbilPesanan
T=$(mktemp -d) || exit 1
kirim_rpc() { # $1 = isi frame gRPC dalam notasi printf
  printf "$1" | curl -s --http2-prior-knowledge -H 'content-type: application/grpc' -H 'te: trailers' \
    --data-binary @- -D "$T/kepala" -o "$T/rpc" "$G"
}
status_rpc() { tr -d '\r' < "$T/kepala" | grep -i '^grpc-status:' | tail -1 | cut -d' ' -f2; }
gql() { curl -s -o "$T/gql" -H 'content-type: application/json' -d "{\"query\":\"$1\"}" "$B/graphql"; }
lengkap() {
  for s in DIBAYAR 'Jalan Melati 1' 'Sari Utami' 'Kopi Arabika' 'Teh Melati' 'Gula Aren'; do
    grep -aq "$s" "$1" || { echo "kurang($s)"; return; }
  done
  echo lengkap
}
kecil() { [ -s "$1" ] && [ "$(wc -c < "$1")" -lt "$byte" ] && echo ya || echo tidak; }

panggilan=0; byte=0
for u in pesanan/101 pelanggan/1 produk/1 produk/2 produk/3; do
  n=$(curl -sf -o "$T/rest" -w '%{size_download}' "$B/api/$u") || { echo "REST gagal, aplikasi jalan?"; exit 1; }
  panggilan=$((panggilan + 1)); byte=$((byte + n))
done
echo "rest     panggilan=$panggilan byte=$byte"

kirim_rpc '\0\0\0\0\2\010\145'
echo "grpc     status=$(status_rpc) isi=$(lengkap "$T/rpc") lebih-kecil=$(kecil "$T/rpc") byte=$(wc -c < "$T/rpc" | tr -d ' ')"

gql '{ pesanan(id: 101) { status total alamatKirim pelanggan { nama } item { qty harga produk { nama } } } }'
echo "graphql  isi=$(lengkap "$T/gql") lebih-kecil=$(kecil "$T/gql") byte=$(wc -c < "$T/gql" | tr -d ' ')"

kirim_rpc '\0\0\0\0\3\010\347\007'
gql '{ pesanan(id: 999) { status } }'
echo "tak-ada  grpc-status=$(status_rpc) graphql=$(cat "$T/gql")"
rm "$T"/* && rmdir "$T"
