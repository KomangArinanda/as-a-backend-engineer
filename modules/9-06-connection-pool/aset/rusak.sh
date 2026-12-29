#!/usr/bin/env bash
# Skrip Break-it modul 9-06. Jalankan dari ~/labs/track9/9-06. Jangan baca isinya sebelum diagnosis selesai.
#   bash rusak.sh 1|2    menerapkan skenario
#   bash rusak.sh pulih  mengembalikan kode yang diubah skenario
set -euo pipefail
J=src/main/java/lab/idp/kasir
P=src/main/resources/application.properties
[ -f "$J/BayarService.java" ] || { echo "jalankan dari folder ~/labs/track9/9-06" >&2; exit 1; }
simpan() {
  mkdir -p .cadangan
  [ -f ".cadangan/$(basename "$1")" ] || cp "$1" .cadangan/
}
case "${1:-}" in
  1)
    simpan "$J/BayarService.java"
    base64 -d > "$J/BayarService.java" <<'DATA'
cGFja2FnZSBsYWIuaWRwLmthc2lyOwoKaW1wb3J0IG9yZy5zcHJpbmdmcmFtZXdvcmsuamRiYy5j
b3JlLkpkYmNUZW1wbGF0ZTsKaW1wb3J0IG9yZy5zcHJpbmdmcmFtZXdvcmsuc3RlcmVvdHlwZS5T
ZXJ2aWNlOwppbXBvcnQgb3JnLnNwcmluZ2ZyYW1ld29yay50cmFuc2FjdGlvbi5hbm5vdGF0aW9u
LlRyYW5zYWN0aW9uYWw7CgovLyBEaXNlZGVyaGFuYWthbjogc2F0dSBhbm90YXNpIHN1ZGFoIGN1
a3VwLCBzZW11YW55YSBqYWRpIHNhdHUga2VzYXR1YW4uCkBTZXJ2aWNlCnB1YmxpYyBjbGFzcyBC
YXlhclNlcnZpY2UgewoKICAgIHByaXZhdGUgZmluYWwgR2F0ZXdheSBnYXRld2F5OwogICAgcHJp
dmF0ZSBmaW5hbCBKZGJjVGVtcGxhdGUgamRiYzsKCiAgICBwdWJsaWMgQmF5YXJTZXJ2aWNlKEdh
dGV3YXkgZ2F0ZXdheSwgSmRiY1RlbXBsYXRlIGpkYmMpIHsKICAgICAgICB0aGlzLmdhdGV3YXkg
PSBnYXRld2F5OwogICAgICAgIHRoaXMuamRiYyA9IGpkYmM7CiAgICB9CgogICAgQFRyYW5zYWN0
aW9uYWwKICAgIHB1YmxpYyB2b2lkIGJheWFyKGludCBqdW1sYWgpIHsKICAgICAgICBqZGJjLnVw
ZGF0ZSgiSU5TRVJUIElOVE8gcGVtYmF5YXJhbiAoanVtbGFoKSBWQUxVRVMgKD8pIiwganVtbGFo
KTsKICAgICAgICBnYXRld2F5LnRhZ2loKGp1bWxhaCk7CiAgICB9Cn0K
DATA
    echo "Skenario 1 diterapkan. Jalankan nyala lagi agar perubahan dipakai."
    ;;
  2)
    simpan "$P"
    sed -i.bak 's/^spring.datasource.hikari.maximum-pool-size=.*/spring.datasource.hikari.maximum-pool-size=${POOL:20}/' "$P"
    rm -f "$P.bak"
    echo "Skenario 2 diterapkan. Jalankan nyala2."
    ;;
  pulih)
    if [ -f .cadangan/BayarService.java ]; then
      cp .cadangan/BayarService.java "$J/"
      rm .cadangan/BayarService.java
    fi
    if [ -f .cadangan/application.properties ]; then
      cp .cadangan/application.properties "$P"
      rm .cadangan/application.properties
    fi
    rmdir .cadangan 2>/dev/null || true
    echo "Lab dipulihkan."
    ;;
  *)
    echo "pakai: bash rusak.sh 1|2|pulih" >&2
    exit 1
    ;;
esac
