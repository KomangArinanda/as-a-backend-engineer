#!/usr/bin/env sh
# Penerbit token tiruan untuk lab (meniru auth server). Butuh openssl.
# pakai: JWT_SECRET=... sh token.sh <customerId> [USER|ADMIN]
# Ubah lewat variabel: ISS, AUD, UMUR (detik, boleh negatif), ALG=none, TANPA_EXP=1, JTI
: "${JWT_SECRET:?isi JWT_SECRET}"
sub=${1:?pakai: token.sh <customerId> [USER|ADMIN]}
role=${2:-USER}
b64() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
now=$(date +%s)
akhir=$((now + ${UMUR:-900}))
# iat harus sebelum exp, juga untuk token yang sengaja dibuat kedaluwarsa
awal=$now
[ "$akhir" -le "$now" ] && awal=$((akhir - 900))
exp=",\"exp\":$akhir"
[ -n "$TANPA_EXP" ] && exp=
jti=${JTI:-$(openssl rand -hex 8)}
header="{\"alg\":\"${ALG:-HS256}\",\"typ\":\"JWT\"}"
payload="{\"iss\":\"${ISS:-https://auth.lab.idp}\",\"aud\":\"${AUD:-toko-api}\",\"sub\":\"$sub\",\"roles\":[\"$role\"],\"iat\":$awal,\"jti\":\"$jti\"$exp}"
isi="$(printf '%s' "$header" | b64).$(printf '%s' "$payload" | b64)"
if [ "${ALG:-HS256}" = none ]; then
  printf '%s.\n' "$isi"
else
  printf '%s.%s\n' "$isi" "$(printf '%s' "$isi" | openssl dgst -sha256 -hmac "$JWT_SECRET" -binary | b64)"
fi
