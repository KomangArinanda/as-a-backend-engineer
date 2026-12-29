#!/usr/bin/env bash
# Skrip Break-it modul 9-05. Jalankan dari ~/labs/track9/9-05. Jangan baca isinya sebelum diagnosis selesai.
#   bash rusak.sh 1|2    menerapkan skenario (skenario 2: kedua instance harus sedang jalan)
#   bash rusak.sh pulih  mengembalikan keadaan lab
set -euo pipefail
J=src/main/java/lab/idp/kuota
[ -f "$J/PembatasService.java" ] || { echo "jalankan dari folder ~/labs/track9/9-05" >&2; exit 1; }
q() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q -c "$1" < /dev/null; }
bersih() {
  q "DELETE FROM penjualan WHERE id > 100"
  q "UPDATE rekap SET total = 0, oleh = '-', fence = 0 WHERE id = 1"
  docker compose exec -T redis redis-cli DEL lock:rekap fence:rekap < /dev/null > /dev/null
}
case "${1:-}" in
  1)
    mkdir -p .cadangan
    [ -f .cadangan/PembatasService.java ] || cp "$J/PembatasService.java" .cadangan/
    base64 -d > "$J/PembatasService.java" <<'DATA'
cGFja2FnZSBsYWIuaWRwLmt1b3RhOwoKaW1wb3J0IGphdmEudGltZS5EdXJhdGlvbjsKaW1wb3J0
IGphdmEudXRpbC5MaXN0OwppbXBvcnQgamF2YS51dGlsLk1hcDsKCmltcG9ydCBvcmcuc3ByaW5n
ZnJhbWV3b3JrLmJlYW5zLmZhY3RvcnkuYW5ub3RhdGlvbi5WYWx1ZTsKaW1wb3J0IG9yZy5zcHJp
bmdmcmFtZXdvcmsuZGF0YS5yZWRpcy5jb3JlLlN0cmluZ1JlZGlzVGVtcGxhdGU7CmltcG9ydCBv
cmcuc3ByaW5nZnJhbWV3b3JrLnN0ZXJlb3R5cGUuU2VydmljZTsKCi8vIERpc2VkZXJoYW5ha2Fu
OiBoaXR1bmdhbiBkaXBpbmRhaGthbiBrZSBKYXZhIHN1cGF5YSBtdWRhaCBkaWJhY2EuCkBTZXJ2
aWNlCnB1YmxpYyBjbGFzcyBQZW1iYXRhc1NlcnZpY2UgewoKICAgIHByaXZhdGUgZmluYWwgU3Ry
aW5nUmVkaXNUZW1wbGF0ZSByZWRpczsKICAgIHByaXZhdGUgZmluYWwgaW50IGthcGFzaXRhczsK
ICAgIHByaXZhdGUgZmluYWwgRHVyYXRpb24gamVkYTsKCiAgICBwdWJsaWMgUGVtYmF0YXNTZXJ2
aWNlKFN0cmluZ1JlZGlzVGVtcGxhdGUgcmVkaXMsCiAgICAgICAgICAgIEBWYWx1ZSgiJHtsYWIu
a3VvdGEua2FwYXNpdGFzfSIpIGludCBrYXBhc2l0YXMsCiAgICAgICAgICAgIEBWYWx1ZSgiJHts
YWIua3VvdGEuamVkYX0iKSBEdXJhdGlvbiBqZWRhKSB7CiAgICAgICAgdGhpcy5yZWRpcyA9IHJl
ZGlzOwogICAgICAgIHRoaXMua2FwYXNpdGFzID0ga2FwYXNpdGFzOwogICAgICAgIHRoaXMuamVk
YSA9IGplZGE7CiAgICB9CgogICAgcHVibGljIGJvb2xlYW4gaXppbmthbihTdHJpbmcgdXNlcikg
ewogICAgICAgIFN0cmluZyBrZXkgPSAia3VvdGE6IiArIHVzZXI7CiAgICAgICAgbG9uZyBraW5p
ID0gU3lzdGVtLmN1cnJlbnRUaW1lTWlsbGlzKCk7CiAgICAgICAgTGlzdDxPYmplY3Q+IGRhdGEg
PSByZWRpcy5vcHNGb3JIYXNoKCkubXVsdGlHZXQoa2V5LCBMaXN0Lm9mKCJ0b2tlbiIsICJ3YWt0
dSIpKTsKICAgICAgICBkb3VibGUgdG9rZW4gPSBkYXRhLmdldCgwKSA9PSBudWxsID8ga2FwYXNp
dGFzIDogRG91YmxlLnBhcnNlRG91YmxlKChTdHJpbmcpIGRhdGEuZ2V0KDApKTsKICAgICAgICBs
b25nIHdha3R1ID0gZGF0YS5nZXQoMSkgPT0gbnVsbCA/IGtpbmkgOiBMb25nLnBhcnNlTG9uZygo
U3RyaW5nKSBkYXRhLmdldCgxKSk7CiAgICAgICAgdG9rZW4gPSBNYXRoLm1pbihrYXBhc2l0YXMs
IHRva2VuICsgTWF0aC5tYXgoMCwga2luaSAtIHdha3R1KSAvIChkb3VibGUpIGplZGEudG9NaWxs
aXMoKSk7CiAgICAgICAgYm9vbGVhbiBpemluID0gdG9rZW4gPj0gMTsKICAgICAgICBpZiAoaXpp
bikgewogICAgICAgICAgICB0b2tlbiA9IHRva2VuIC0gMTsKICAgICAgICB9CiAgICAgICAgcmVk
aXMub3BzRm9ySGFzaCgpLnB1dEFsbChrZXksIE1hcC5vZigidG9rZW4iLCBTdHJpbmcudmFsdWVP
Zih0b2tlbiksICJ3YWt0dSIsIFN0cmluZy52YWx1ZU9mKGtpbmkpKSk7CiAgICAgICAgcmVkaXMu
ZXhwaXJlKGtleSwgamVkYS5tdWx0aXBsaWVkQnkoa2FwYXNpdGFzKSk7CiAgICAgICAgcmV0dXJu
IGl6aW47CiAgICB9Cn0K
DATA
    echo "Skenario 1 diterapkan. Jalankan nyala lagi agar perubahan dipakai."
    ;;
  2)
    for p in 58950 58951; do
      curl -s -o /dev/null "localhost:$p" || { echo "instance di port $p belum jalan (jalankan nyala dulu)" >&2; exit 1; }
    done
    bersih
    echo "Job rekap pertama dikirim ke instance 58950 (kali ini lambat)..."
    curl -s -X POST "localhost:58950/api/job/rekap?kerja=8000" > .jawab-pertama.json &
    pertama=$!
    sleep 4
    echo "Ada penjualan baru 20 porsi."
    q "INSERT INTO penjualan (jumlah) VALUES (20)"
    echo "Job rekap kedua dikirim ke instance 58951..."
    echo "jawaban job kedua  : $(curl -s -X POST "localhost:58951/api/job/rekap?kerja=500")"
    wait "$pertama"
    echo "jawaban job pertama: $(cat .jawab-pertama.json)"
    rm -f .jawab-pertama.json
    ;;
  pulih)
    if [ -f .cadangan/PembatasService.java ]; then
      cp .cadangan/PembatasService.java "$J/"
      rm .cadangan/PembatasService.java
      rmdir .cadangan
    fi
    bersih
    echo "Lab dipulihkan."
    ;;
  *)
    echo "pakai: bash rusak.sh 1|2|pulih" >&2
    exit 1
    ;;
esac
