#!/usr/bin/env sh
# Uji keamanan API order. Jalankan pada aplikasi yang BARU start (data masih awal).
# pakai: JWT_SECRET=... sh uji.sh
A=$(dirname "$0")
U=localhost:${APP_PORT:-58630}
tok() { sh "$A/token.sh" "$@"; }
# cek <nama> <path> [argumen curl...]
cek() {
  nama=$1; path=$2; shift 2
  set -- $(curl -s -o /dev/null -w '%{http_code} %{content_type}' "$@" "$U$path")
  case "$2" in *problem+json*) bentuk=problem ;; '') bentuk=- ;; *) bentuk=json ;; esac
  printf '%-18s %s %s\n' "$nama" "$1" "$bentuk"
}
auth() { echo "Authorization: Bearer $1"; }
USER_A=$(tok 1); ADMIN=$(tok 9 ADMIN)
J='Content-Type: application/json'
BARU='{"customerId":2,"item":"Es Teh","total":8000}'

cek katalog-publik   /api/v1/katalog
cek tanpa-token      /api/v1/orders/101
cek token-rusak      /api/v1/orders/101 -H "$(auth abc.def.ghi)"
cek alg-none         /api/v1/orders/101 -H "$(auth "$(ALG=none tok 1)")"
cek kunci-salah      /api/v1/orders/101 -H "$(auth "$(JWT_SECRET=kunci-lain-yang-panjangnya-cukup-32 tok 1)")"
cek kedaluwarsa      /api/v1/orders/101 -H "$(auth "$(UMUR=-300 tok 1)")"
cek tanpa-exp        /api/v1/orders/101 -H "$(auth "$(TANPA_EXP=1 tok 1)")"
cek iss-salah        /api/v1/orders/101 -H "$(auth "$(ISS=https://jahat.example tok 1)")"
cek aud-salah        /api/v1/orders/101 -H "$(auth "$(AUD=gudang-api tok 1)")"
cek milik-sendiri    /api/v1/orders/101 -H "$(auth "$USER_A")"
cek milik-orang-lain /api/v1/orders/102 -H "$(auth "$USER_A")"
cek admin-baca       /api/v1/orders/102 -H "$(auth "$ADMIN")"
cek user-hapus       /api/v1/orders/101 -H "$(auth "$USER_A")" -X DELETE
cek admin-hapus      /api/v1/orders/103 -H "$(auth "$ADMIN")" -X DELETE
cek path-tak-dikenal /internal/apa-saja
# pemilik order baru harus diambil dari token, bukan dari body
baru=$(curl -s -H "$(auth "$USER_A")" -H "$J" -d "$BARU" "$U/api/v1/orders")
echo "buat-pemilik       $(echo "$baru" | grep -o '"customerId":[0-9]*' | cut -d: -f2)"
echo "daftar-user-A      $(curl -s -H "$(auth "$USER_A")" "$U/api/v1/orders" | grep -o '"customerId":[0-9]*' | cut -d: -f2 | sort -u | tr '\n' ' ')"
