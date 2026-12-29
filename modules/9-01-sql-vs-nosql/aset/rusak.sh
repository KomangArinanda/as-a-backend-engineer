#!/usr/bin/env bash
# Skrip Break-it modul 9-01. Jalankan dari ~/labs/track9/9-01. Jangan baca isinya sebelum diagnosis selesai.
#   bash rusak.sh 1      menerapkan skenario
#   bash rusak.sh pulih  mengembalikan keadaan lab
set -euo pipefail
pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q "$@"; }
case "${1:-}" in
  1)
    base64 -d <<'DATA' | pm
QkVHSU47CkRST1AgVEFCTEUgSUYgRVhJU1RTIHBlbGFuZ2dhbl9kb2M7ClVQREFURSB0b2tvIFNF
VCBuYW1hID0gJ1Rva28gNycgV0hFUkUgaWQgPSA3OwpDUkVBVEUgVEFCTEUgcGVsYW5nZ2FuX2Rv
YyAoaWQgYmlnaW50IFBSSU1BUlkgS0VZLCBkb2MganNvbmIgTk9UIE5VTEwpOwpJTlNFUlQgSU5U
TyBwZWxhbmdnYW5fZG9jClNFTEVDVCBwbC5pZCwganNvbmJfYnVpbGRfb2JqZWN0KCduYW1hJywg
cGwubmFtYSwgJ3Blc2FuYW4nLAogIChTRUxFQ1QganNvbmJfYWdnKGpzb25iX2J1aWxkX29iamVj
dCgna29kZScsIHAua29kZSwgJ2RpYnVhdF9wYWRhJywgcC5kaWJ1YXRfcGFkYSwgJ3N0YXR1cycs
IHAuc3RhdHVzLCAndG90YWwnLCBwLnRvdGFsLAogICAgICAgICAgICAndG9rbycsIGpzb25iX2J1
aWxkX29iamVjdCgnaWQnLCB0LmlkLCAnbmFtYScsIHQubmFtYSwgJ2tvdGEnLCB0LmtvdGEpKSBP
UkRFUiBCWSBwLmRpYnVhdF9wYWRhIERFU0MpCiAgIEZST00gcGVzYW5hbiBwIEpPSU4gdG9rbyB0
IE9OIHQuaWQgPSBwLnRva29faWQgV0hFUkUgcC5wZWxhbmdnYW5faWQgPSBwbC5pZCkpCkZST00g
cGVsYW5nZ2FuIHBsOwpVUERBVEUgdG9rbyBTRVQgbmFtYSA9ICdUb2tvIFR1anVoIEpheWEnIFdI
RVJFIGlkID0gNzsKVVBEQVRFIHBlbGFuZ2dhbl9kb2MgU0VUIGRvYyA9IGpzb25iX3NldChkb2Ms
ICd7cGVzYW5hbiwwLHRva28sbmFtYX0nLCAnIlRva28gVHVqdWggSmF5YSInKQpXSEVSRSBkb2Mg
Iz4+ICd7cGVzYW5hbiwwLHRva28saWR9JyA9ICc3JzsKQ09NTUlUOwpBTkFMWVpFIHBlbGFuZ2dh
bl9kb2M7Cg==
DATA
    echo "Skenario 1 diterapkan."
    ;;
  pulih)
    pm -c "DROP TABLE IF EXISTS pelanggan_doc" -c "UPDATE toko SET nama = 'Toko 7' WHERE id = 7"
    echo "Lab dipulihkan."
    ;;
  *)
    echo "pakai: bash rusak.sh 1|pulih" >&2
    exit 1
    ;;
esac
