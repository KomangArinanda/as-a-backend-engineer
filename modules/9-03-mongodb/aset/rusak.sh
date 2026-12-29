#!/usr/bin/env bash
# Skrip Break-it modul 9-03. Jalankan dari ~/labs/track9/9-03. Jangan baca isinya sebelum diagnosis selesai.
#   bash rusak.sh 1      menerapkan skenario 1
#   bash rusak.sh 2      menerapkan skenario 2
#   bash rusak.sh pulih  mengembalikan keadaan lab
set -euo pipefail
q() { docker compose exec -T db mongosh --quiet "mongodb://localhost:27017/toko" "$@" < /dev/null; }
case "${1:-}" in
  1)
    base64 -d <<'DATA' | bash
c2V0IC1ldW8gcGlwZWZhaWwKbWtkaXIgLXAganMKY2F0ID4ganMvam9iLXJpd2F5YXQuanMgPDwn
Sk9CJwovLyBKb2IgcGVuY2F0YXQgc3RvayBndWRhbmcuIFNhdHUga2FsaSBqYWxhbiA9IGNhdGF0
YW4gc2F0dSBoYXJpIHVudHVrIHByb2R1ayA0Mi4KY29uc3QgdG9rbyA9IGRiLmdldFNpYmxpbmdE
QigndG9rbycpOwpjb25zdCBjYXRhdGFuID0gJ3Npbmtyb24gZ3VkYW5nICcucmVwZWF0KDYwKTsK
Y29uc3QgaXNpID0gW107CmZvciAobGV0IGkgPSAwOyBpIDwgNTAwOyBpKyspIGlzaS5wdXNoKHsg
d2FrdHU6IG5ldyBEYXRlKCksIHN0b2s6IGkgJSA1MCwgY2F0YXRhbjogY2F0YXRhbiB9KTsKdG9r
by5wcm9kdWsudXBkYXRlT25lKHsgX2lkOiA0MiB9LCB7ICRwdXNoOiB7IHJpd2F5YXRfc3Rvazog
eyAkZWFjaDogaXNpIH0gfSB9KTsKcHJpbnQoJ2pvYiByaXdheWF0IHNlbGVzYWknKTsKSk9CCnEo
KSB7IGRvY2tlciBjb21wb3NlIGV4ZWMgLVQgZGIgbW9uZ29zaCAtLXF1aWV0ICJtb25nb2RiOi8v
bG9jYWxob3N0OjI3MDE3L3Rva28iICIkQCIgPCAvZGV2L251bGw7IH0KcSAtLWV2YWwgJ2RiLnBy
b2R1ay5jb3VudERvY3VtZW50cyh7X2lkOiA0Mn0pJyB8IGdyZXAgLXF4IDEgfHwgeyBlY2hvICJk
YXRhIGxhYiBiZWx1bSBhZGEgKGphbGFua2FuIHNlZWQuanMpIiA+JjI7IGV4aXQgMTsgfQpxIC0t
ZXZhbCAnY29uc3QgYyA9ICJzaW5rcm9uIGd1ZGFuZyAiLnJlcGVhdCg2MCk7IGZvciAobGV0IGsg
PSAwOyBrIDwgNDsgaysrKSB7IGRiLnByb2R1ay51cGRhdGVPbmUoe19pZDogNDJ9LCB7JHB1c2g6
IHtyaXdheWF0X3N0b2s6IHskZWFjaDogQXJyYXkuZnJvbSh7bGVuZ3RoOiAyMDAwfSwgKHgsIGkp
ID0+ICh7d2FrdHU6IG5ldyBEYXRlKCksIHN0b2s6IGkgJSA1MCwgY2F0YXRhbjogY30pKX19fSkg
fScgPiAvZGV2L251bGwK
DATA
    echo "Skenario 1 diterapkan."
    ;;
  2)
    base64 -d <<'DATA' | bash
c2V0IC1ldW8gcGlwZWZhaWwKbWtkaXIgLXAganMKY2F0ID4ganMvam9iLWltcG9yLmpzIDw8J0pP
QicKLy8gSm9iIGltcG9yIGthdGFsb2cgbWFsYW06IG1lbnl1c3VuIHNhbGluYW4gYmFydSwgbGFs
dSBtZW51a2FybnlhIGRlbmdhbiBrb2xla3NpIGxhbWEuCmNvbnN0IHRva28gPSBkYi5nZXRTaWJs
aW5nREIoJ3Rva28nKTsKdG9rby5wcm9kdWsuYWdncmVnYXRlKFt7ICRzZXQ6IHsgZGlpbXBvcjog
bmV3IERhdGUoKSB9IH0sIHsgJG91dDogJ3Byb2R1a19iYXJ1JyB9XSk7CnRva28ucHJvZHVrX2Jh
cnUucmVuYW1lQ29sbGVjdGlvbigncHJvZHVrJywgdHJ1ZSk7CnByaW50KCdqb2IgaW1wb3Igc2Vs
ZXNhaTogJyArIHRva28ucHJvZHVrLmNvdW50RG9jdW1lbnRzKCkgKyAnIHByb2R1aycpOwpKT0IK
ZG9ja2VyIGNvbXBvc2UgZXhlYyAtVCBkYiBtb25nb3NoIC0tcXVpZXQgIm1vbmdvZGI6Ly9sb2Nh
bGhvc3Q6MjcwMTcvdG9rbyIgLS1maWxlIC9qcy9qb2ItaW1wb3IuanMgPCAvZGV2L251bGwK
DATA
    echo "Skenario 2 diterapkan."
    ;;
  pulih)
    q --eval 'db.produk.updateMany({$or: [{riwayat_stok: {$exists: true}}, {diimpor: {$exists: true}}]}, {$unset: {riwayat_stok: "", diimpor: ""}}); db.riwayat_stok.drop(); db.produk_baru.drop()' > /dev/null
    if [ -f js/index.js ]; then q --file /js/index.js > /dev/null; fi
    rm -f js/job-riwayat.js js/job-impor.js
    echo "Lab dipulihkan."
    ;;
  *)
    echo "pakai: bash rusak.sh 1|2|pulih" >&2
    exit 1
    ;;
esac
