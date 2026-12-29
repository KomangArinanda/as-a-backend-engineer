#!/usr/bin/env bash
# Sabotase lab api-design. Pakai dari folder proyek: bash $A/rusak.sh 1|2|pulih
# Jangan dibaca sebelum Anda selesai mendiagnosis.
A=$(cd "$(dirname "$0")" && pwd)
R=src/main/java/lab/idp/papan/dto/PengumumanResponse.java
[ -f compose.yaml ] && [ -f "$R" ] || { echo "jalankan dari folder proyek lab"; exit 1; }

case $1 in
1)
  python3 "$A/ekspor.py" offset ;;
2)
  sed -i 's/String judul,/String title,/' "$R"
  echo "rekan Anda merapikan nama field; jalankan: nyala" ;;
pulih)
  cp "$A/kode/PengumumanResponse.java" "$R"
  echo "berkas response dikembalikan; jalankan: nyala" ;;
*) echo "pakai: bash \$A/rusak.sh 1|2|pulih"; exit 1 ;;
esac
