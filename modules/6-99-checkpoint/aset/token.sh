#!/usr/bin/env sh
# Penerbit token tiruan untuk lab (meniru auth server). Butuh openssl.
# pakai: JWT_SECRET=... sh token.sh <customerId>
: "${JWT_SECRET:?isi JWT_SECRET}"
sub=${1:?pakai: token.sh <customerId>}
b64() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
now=$(date +%s)
isi="$(printf '{"alg":"HS256","typ":"JWT"}' | b64).$(printf '{"sub":"%s","iat":%s,"exp":%s}' "$sub" "$now" $((now + 900)) | b64)"
printf '%s.%s\n' "$isi" "$(printf '%s' "$isi" | openssl dgst -sha256 -hmac "$JWT_SECRET" -binary | b64)"
