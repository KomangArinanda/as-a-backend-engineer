#!/usr/bin/env bash
# Membuat proyek lab 9-99, menyalakan database, replica, dan Redis. Aman diulang: proyek lama dipindah.
set -e
: "${BOOT_VERSION:?isi BOOT_VERSION}" "${JAVA_VERSION:?isi JAVA_VERSION}" "${PG_TAG:?isi PG_TAG}"
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/track9/9-99}
[ -e "$LAB" ] && mv "$LAB" "$LAB.lama.$(date +%Y%m%d%H%M%S)"
mkdir -p "$LAB" && cd "$LAB"
curl -sf https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d bootVersion="$BOOT_VERSION" -d javaVersion="$JAVA_VERSION" -d groupId=lab.idp \
  -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,jdbc,data-redis,postgresql -o x.zip
unzip -q x.zip
rm x.zip src/test/java/lab/idp/toko/TokoApplicationTests.java
cp "$A"/kode/*.java src/main/java/lab/idp/toko/
cp "$A"/kode/application.properties src/main/resources/
cp "$A"/compose.yaml "$A"/primary-init.sh "$A"/replica.sh "$A"/KONTRAK.md .
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=latihan%s\n' "$PG_TAG" "$RANDOM$RANDOM" > .env
grep '^REDIS_TAG=' "$A"/versi.env >> .env
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
docker compose up -d --wait
echo "lab siap di $LAB"
