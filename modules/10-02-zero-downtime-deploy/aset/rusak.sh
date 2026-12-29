#!/usr/bin/env bash
# Menyiapkan skenario Break-it. Pakai: bash rusak.sh 1|2|pulih   (dari folder lab)
cd "$(dirname "$0")" || exit 1
. ./alat.sh
case "$1" in
  1)
    mati
    pm -d toko -q -c 'DROP DATABASE IF EXISTS rusak WITH (FORCE)' -c 'CREATE DATABASE rusak'
    mkdir -p .r1
    cp -R toko/mvnw toko/pom.xml toko/.mvn toko/src .r1/
    rm -f .r1/src/main/resources/db/migration/V2__*.sql
    sed 's/nama AS nama/nama_produk AS nama/; s/SET nama = ?/SET nama_produk = ?/; s/"v1"/"rapi"/g' \
      app/TokoController.java > .r1/src/main/java/lab/idp/toko/TokoController.java
    echo QUxURVIgVEFCTEUgcHJvZHVrIFJFTkFNRSBDT0xVTU4gbmFtYSBUTyBuYW1hX3Byb2R1azsK | base64 -d \
      > .r1/src/main/resources/db/migration/V2__rapikan.sql
    (cd .r1 && ./mvnw -q -DskipTests clean package) || exit 1
    cp .r1/target/toko-0.0.1-SNAPSHOT.jar rilis/toko-rapikan.jar
    echo "siap: rilis/toko-rapikan.jar"
    ;;
  2)
    mkdir -p config
    echo c2VydmVyLnNodXRkb3duPWltbWVkaWF0ZQphcHAubGFtYS1wcm9zZXM9M3MK | base64 -d > config/application.properties
    echo "siap"
    ;;
  pulih)
    mati
    [ -d config ] && mv config "config.lama.$$"
    [ -d .r1 ] && mv .r1 ".r1.lama.$$"
    echo "pulih"
    ;;
  *) echo "pakai: bash rusak.sh 1|2|pulih"; exit 1 ;;
esac
