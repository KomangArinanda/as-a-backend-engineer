#!/usr/bin/env bash
# Skrip Break-it modul 9-02. Jalankan dari ~/labs/track9/9-02. Jangan baca isinya sebelum diagnosis selesai.
#   bash rusak.sh 1      menerapkan skenario 1 (aplikasi harus sedang jalan)
#   bash rusak.sh pulih  mengembalikan keadaan lab
set -euo pipefail
case "${1:-}" in
  1)
    base64 -d <<'DATA' | bash
cG9ydD0ke0FQUF9QT1JUOi01ODkyMH0KY3VybCAtc2YgLW8gL2Rldi9udWxsICJsb2NhbGhvc3Q6
JHBvcnQvYXBpL3Byb2R1ay8xIiB8fCB7IGVjaG8gImFwbGlrYXNpIGJlbHVtIGphbGFuIChqYWxh
bmthbiBueWFsYSBkdWx1KSIgPiYyOyBleGl0IDE7IH0KbWtkaXIgLXAgam9iCmNhdCA+IGpvYi9q
b2ItcHJvbW8uc2ggPDwnSk9CJwojIS91c3IvYmluL2VudiBiYXNoCiMgSm9iIHByb21vOiBwb3Rv
bmdhbiAxMCBwZXJzZW4gdW50dWsgcHJvZHVrIDEgc2FtcGFpIDEwLiBKYWxhbmthbiBkYXJpIH4v
bGFicy90cmFjazkvOS0wMi4Kc2V0IC1ldW8gcGlwZWZhaWwKZG9ja2VyIGNvbXBvc2UgZXhlYyAt
VCBkYiBwc3FsIC1VIGlkcCAtZCBpZHBsYWIgLXYgT05fRVJST1JfU1RPUD0xIC1xIC1jICJVUERB
VEUgcHJvZHVrIFNFVCBoYXJnYSA9IHJvdW5kKCgxMDAwMCArIGlkICogMTAwKSAqIDAuOSwgMikg
V0hFUkUgaWQgPD0gMTAiCmVjaG8gImpvYiBwcm9tbyBzZWxlc2FpIgpKT0IKZm9yIGkgaW4gMSAy
IDMgNCA1IDYgNyA4IDkgMTA7IGRvIGN1cmwgLXNmIC1vIC9kZXYvbnVsbCAibG9jYWxob3N0OiRw
b3J0L2FwaS9wcm9kdWsvJGkiOyBkb25lCmJhc2ggam9iL2pvYi1wcm9tby5zaAo=
DATA
    echo "Skenario 1 diterapkan."
    ;;
  pulih)
    docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q -c "UPDATE produk SET harga = 10000 + id * 100 WHERE id <= 10"
    for i in 1 2 3 4 5 6 7 8 9 10; do docker compose exec -T redis redis-cli DEL "produk:v1:$i" < /dev/null > /dev/null; done
    rm -f job/job-promo.sh
    if [ -d job ]; then rmdir job 2>/dev/null || true; fi
    echo "Lab dipulihkan."
    ;;
  *)
    echo "pakai: bash rusak.sh 1|pulih" >&2
    exit 1
    ;;
esac
