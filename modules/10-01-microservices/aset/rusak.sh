#!/usr/bin/env bash
# Alat Break-it. Jalankan dari ~/labs/track10/10-01. Jangan dibuka sebelum mencoba.
set -e
L=toko/src/main/java/lab/idp/toko/pesanan/LaporanController.java
K=katalog/src/main/java/lab/idp/katalog/ProdukController.java
PT=toko/src/main/resources/application.properties
PK=katalog/src/main/resources/application.properties
sql() { docker compose exec -T db psql -U katalog -d katalogdb -v ON_ERROR_STOP=1 -qtA -c "$1" </dev/null; }
simpan() { mkdir -p .cadangan; [ -f ".cadangan/$2" ] || cp "$1" ".cadangan/$2"; }
case "$1" in
1)
  simpan $L LaporanController.java
  simpan $K ProdukController.java
  base64 -d jalan.b64 > $L
  sql 'ALTER TABLE produk RENAME COLUMN nama TO judul'
  sed -i.bak 's/SELECT id, nama, harga/SELECT id, judul AS nama, harga/' $K && rm $K.bak
  echo "skenario 1 terpasang, jalankan: nyala"
  ;;
2)
  simpan $PT toko.properties
  simpan $PK katalog.properties
  sed -i.bak 's/^katalog.read-timeout=.*/katalog.read-timeout=60s/' $PT && rm $PT.bak
  sed -i.bak 's/^gudang.read-timeout=.*/gudang.read-timeout=60s/' $PK && rm $PK.bak
  echo 20 > gudang.lambat
  echo "skenario 2 terpasang, jalankan: nyala"
  ;;
pulih)
  if [ -f .cadangan/ProdukController.java ]; then
    cp .cadangan/LaporanController.java $L
    cp .cadangan/ProdukController.java $K
    ada=$(sql "SELECT count(*) FROM information_schema.columns WHERE table_name='produk' AND column_name='judul'")
    if [ "$ada" = 1 ]; then sql 'ALTER TABLE produk RENAME COLUMN judul TO nama'; fi
    rm .cadangan/LaporanController.java .cadangan/ProdukController.java
  fi
  if [ -f .cadangan/toko.properties ]; then
    cp .cadangan/toko.properties $PT
    cp .cadangan/katalog.properties $PK
    rm .cadangan/toko.properties .cadangan/katalog.properties
  fi
  rm -f gudang.lambat
  echo "pulih, jalankan: nyala"
  ;;
*)
  echo "pakai: bash rusak.sh 1|2|pulih"; exit 1 ;;
esac
