#!/bin/sh
# Kasus GAGAL untuk API order. Tiap baris: nama kasus, status, tipe isi, field di "errors".
# Implementasi yang benar tidak menyimpan apa pun. Aplikasi harus sedang berjalan.
B="localhost:${APP_PORT:-58070}/api/v1/orders"

uji() { # nama path [argumen curl]
  nama=$1; path=$2; shift 2
  curl -s -w '\n%{http_code} %{content_type}' "$@" "$B$path" | python3 -c '
import json, sys
*isi, ekor = sys.stdin.read().split("\n")
kode, _, tipe = ekor.partition(" ")
try:
    e = json.loads("\n".join(isi)).get("errors", [])
except Exception:
    e = []
tipe = tipe.split("/")[-1]
print("%-16s %s %-13s" % (sys.argv[1], kode, tipe), ",".join(sorted(x["field"] for x in e)))
' "$nama"
}
pos() { uji "$1" "" -H 'Content-Type: application/json' -d "$2"; }
item='{"productName":"Kopi Susu","quantity":1,"unitPrice":18000}'

pos body-kosong     '{}'
pos item-kosong     '{"customerId":1,"items":[]}'
pos field-buruk     '{"customerId":-1,"items":[{"productName":" ","quantity":0,"unitPrice":-5}]}'
pos angka-hilang    '{"customerId":1,"items":[{"productName":"Kopi Susu","unitPrice":18000}]}'
pos produk-kembar   "{\"customerId\":1,\"items\":[$item,$item]}"
pos json-rusak      '{"customerId":'
pos tipe-salah      '{"customerId":"satu","items":[]}'
pos di-atas-batas   '{"customerId":1,"items":[{"productName":"Kopi Susu","quantity":100,"unitPrice":18000}]}'
pos pelanggan-hilang "{\"customerId\":999999,\"items\":[$item]}"
uji order-hilang    /999999
uji id-bukan-angka  /abc
uji nomor-ngawur    /nomor/abc
uji sort-ngawur     '?sort=tidakAda'
uji status-ngawur   /3/status -X PUT -H 'Content-Type: application/json' -d '{"status":"LUNAS"}'
uji status-mundur   /3/status -X PUT -H 'Content-Type: application/json' -d '{"status":"PENDING"}'
uji metode-salah    /1 -X DELETE
