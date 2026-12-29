#!/usr/bin/env bash
# Sabotase lab akun. Pakai dari folder proyek: bash $A/rusak.sh 1|2|pulih
# Jangan dibaca sebelum Anda selesai mendiagnosis.
[ -f compose.yaml ] && [ -d src/main/java/lab/idp/akun ] || { echo "jalankan dari folder proyek lab"; exit 1; }
S=$(cd "$(dirname "$0")" && pwd)/sabotase
J=src/main/java/lab/idp/akun
CAD=$(pwd)/../.akun-cadangan

case $1 in
1)
  mkdir -p "$CAD"
  [ -f "$CAD/PasswordConfig.java" ] || cp $J/service/PasswordConfig.java "$CAD/"
  base64 -d "$S/a.b64" > $J/service/PasswordConfig.java
  base64 -d "$S/b.b64" > $J/web/PencatatRequestFilter.java
  echo "rekan Anda mengirim pembaruan; jalankan: nyala" ;;
2)
  base64 -d "$S/c.b64" > $J/web/LogoutCepatFilter.java
  echo "rekan Anda mengirim pembaruan; jalankan: nyala" ;;
pulih)
  rm -f $J/web/PencatatRequestFilter.java $J/web/LogoutCepatFilter.java
  if [ -f "$CAD/PasswordConfig.java" ]; then
    cp "$CAD/PasswordConfig.java" $J/service/ && rm -f "$CAD/PasswordConfig.java" && rmdir "$CAD"
  fi
  echo "sabotase dibuang" ;;
*) echo "pakai: bash \$A/rusak.sh 1|2|pulih"; exit 1 ;;
esac
