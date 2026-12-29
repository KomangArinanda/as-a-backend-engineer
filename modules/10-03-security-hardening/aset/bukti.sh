#!/usr/bin/env bash
# Menguji tiap perbaikan terhadap aplikasi lab di komputer ini. Jalankan dari ~/labs/track10/10-03.
# Perlu variabel SANDI_LATIHAN dan aplikasi yang sedang jalan.
U=http://127.0.0.1:59030
S=${SANDI_LATIHAN:?jalankan blok variabel di index.md dulu}
gagal=0
cek() { if [ "$2" = "$3" ]; then echo "LULUS  $1"; else echo "GAGAL  $1 (dapat: $2, seharusnya: $3)"; gagal=1; fi; }
kode() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
curl -s -o /dev/null "$U/login" || { echo "aplikasi belum jalan"; exit 2; }

cek "1a alamat sendiri tetap terbaca" "$(kode -u budi:$S $U/api/alamat/1)" 200
cek "1b alamat orang lain ditolak" "$(kode -u budi:$S $U/api/alamat/2)" 404
cek "2a pencarian biasa tetap jalan" "$(curl -s -u budi:$S "$U/api/cari?kata=tas" | grep -c 'tas kuliah')" 1
jahat="%27%20OR%201%3D1%20--%20"
r=$(curl -s -w ' %{http_code}' -u budi:$S "$U/api/cari?kata=$jahat")
cek "2b teks jahat tidak membuka data orang lain" "${r##* } $(echo "$r" | grep -c 'kalkulator')" "200 0"
r=$(curl -s -w ' %{http_code}' -u budi:$S $U/api/profil)
cek "3  profil tidak membawa sandi_hash" "${r##* } $(echo "$r" | grep -c 'sandi_hash')" "200 0"
cek "4a kunci admin lama ditolak" "$(kode -H 'X-Admin-Key: kunci-admin-123' $U/api/admin/ringkasan)" 401
cek "4b kunci admin baru diterima" "$(kode -H "X-Admin-Key: ${ADMIN_KEY:-belum-diisi}" $U/api/admin/ringkasan)" 200
h=$(curl -s -D - -o /dev/null -u budi:$S $U/api/profil | tr -d '\r' | tr 'A-Z' 'a-z')
cek "5a header X-Content-Type-Options" "$(echo "$h" | grep -c '^x-content-type-options: nosniff')" 1
cek "5b header Content-Security-Policy" "$(echo "$h" | grep -c '^content-security-policy:.*frame-ancestors')" 1
pre() { curl -s -D - -o /dev/null -X OPTIONS -H "Origin: $1" -H 'Access-Control-Request-Method: GET' $U/api/profil | tr -d '\r' | grep -ci '^access-control-allow-origin'; }
cek "6a origin asing tidak diizinkan" "$(pre http://jahat.contoh.test)" 0
cek "6b web toko tetap diizinkan" "$(pre http://localhost:5173)" 1

jar=$(mktemp)
t=$(curl -s -c $jar -b $jar $U/login | grep -o 'name="_csrf" type="hidden" value="[^"]*"' | sed 's/.*value="//;s/"$//')
curl -s -o /dev/null -c $jar -b $jar -d username=budi --data-urlencode "password=$S" ${t:+--data-urlencode "_csrf=$t"} $U/login
cek "7a POST dari situs lain (tanpa token) ditolak" "$(kode -b $jar -H 'Origin: http://jahat.contoh.test' -d email=penyerang@contoh.test $U/web/email)" 403
t=$(curl -s -c $jar -b $jar $U/web/token)
cek "7b POST dengan token diterima" "$(kode -b $jar -H "X-CSRF-TOKEN: $t" -d email=budi@contoh.test $U/web/email)" 200
# bila uji 7a lolos ke server, kembalikan email semula
curl -s -o /dev/null -b $jar -H "X-CSRF-TOKEN: $t" -d email=budi@contoh.test $U/web/email
rm -f $jar

python3 pindai.py > pindai.log 2>&1
rc=$?
if [ $rc = 2 ] || ! grep -q 'pustaka diperiksa' pindai.log; then
  echo "GAGAL  8  pemindaian tidak bisa dijalankan, lihat pindai.log"; gagal=1
else
  cek "8  commons-text lama tidak ada lagi" "$(grep -c 'TEMUAN org.apache.commons:commons-text' pindai.log)" 0
fi
if [ $gagal = 0 ]; then echo "SEMUA LULUS"; else echo "MASIH ADA YANG GAGAL"; fi
exit $gagal
