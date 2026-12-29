#!/usr/bin/env bash
# Membuat proyek lab 8-99 lalu menyalakannya. Aman diulang: proyek lama dipindah.
set -e
: "${BOOT_VERSION:?isi BOOT_VERSION}" "${JAVA_VERSION:?isi JAVA_VERSION}" "${PG_TAG:?isi PG_TAG}"
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/track8/8-99}
[ -e "$LAB" ] && mv "$LAB" "$LAB.lama.$(date +%Y%m%d%H%M%S)"
mkdir -p "$LAB" && cd "$LAB"
curl -sf https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d bootVersion="$BOOT_VERSION" -d javaVersion="$JAVA_VERSION" -d groupId=lab.idp \
  -d artifactId=toko -d packageName=lab.idp.toko \
  -d dependencies=web,graphql,jdbc,postgresql,data-redis -o x.zip
unzip -q x.zip
rm x.zip HELP.md src/test/java/lab/idp/toko/TokoApplicationTests.java
cp "$A"/java/*.java src/main/java/lab/idp/toko/
mkdir -p src/main/resources/graphql deploy
cp "$A"/resources/application.properties src/main/resources/
cp "$A"/resources/graphql/toko.graphqls src/main/resources/graphql/
cp -R "$A"/compose.yaml "$A"/nginx "$A"/sql "$A"/KONTRAK.md .
mkdir -p nginx/tambahan
printf 'JAVA_VERSION=%s\nPG_TAG=%s\nNGINX_IMAGE=nginx:alpine\nREDIS_IMAGE=redis:alpine\nPOSTGRES_PASSWORD=%s\n' \
  "$JAVA_VERSION" "$PG_TAG" rahasia-lab-899 > .env
./mvnw -q -DskipTests package
cp target/toko-0.0.1-SNAPSHOT.jar deploy/toko.jar
docker compose up -d
. "$A"/bantu.sh
siap
muat
echo "toko siap di $LAB"
