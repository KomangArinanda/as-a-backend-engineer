#!/usr/bin/env bash
# Menyiapkan folder lab checkpoint 5-99: service toko (dengan bug), suite hijau, dan proyek tes-api.
# Pakai: export BOOT_VERSION=... JAVA_VERSION=... PG_TAG=... lalu bash <repo>/modules/5-99-checkpoint/aset/siapkan.sh
# Aman diulang: folder lab dibuang dan dibangun ulang. Folder lab bawaan: ~/labs/spring/5-99 (ubah dengan LAB=...).
set -euo pipefail
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/spring/5-99}
: "${BOOT_VERSION:?isi BOOT_VERSION dari tabel Versi referensi di README}"
: "${JAVA_VERSION:?isi JAVA_VERSION dari README}"
: "${PG_TAG:?isi PG_TAG (versi PostgreSQL) dari README}"
docker info > /dev/null 2>&1 || { echo "Docker tidak hidup"; exit 1; }
WIREMOCK_TAG=$(curl -s https://repo.maven.apache.org/maven2/org/wiremock/wiremock-standalone/maven-metadata.xml | grep -oE '<version>[0-9]+\.[0-9]+\.[0-9]+</version>' | tail -1 | sed 's/<[^>]*>//g')
[ -n "$WIREMOCK_TAG" ] || { echo "gagal mencari versi WireMock dari Maven Central"; exit 1; }

rm -rf "$LAB"; mkdir -p "$LAB/toko" "$LAB/tes-api"
cd "$LAB/toko"
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion="$BOOT_VERSION" -d javaVersion="$JAVA_VERSION" -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,spring-restclient,data-jpa,postgresql,validation,actuator,testcontainers -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm src/test/java/lab/idp/toko/*.java
cp "$A"/app/*.java src/main/java/lab/idp/toko/
cp "$A/application.properties" "$A/schema.sql" src/main/resources/
cp "$A/Dockerfile" "$A/compose.yaml" .
cp -R "$A/wiremock" .
mkdir -p src/test/resources
cp "$A"/tes-awal/*.java src/test/java/lab/idp/toko/
cp "$A/tes-awal/application.properties" src/test/resources/
# WireMock tidak dikelola BOM Boot: sisipkan dependency dengan versi stabil terbaru dari Maven Central.
awk -v v="$WIREMOCK_TAG" '/<\/dependencies>/{print "\t\t<dependency>\n\t\t\t<groupId>org.wiremock</groupId>\n\t\t\t<artifactId>wiremock-standalone</artifactId>\n\t\t\t<version>" v "</version>\n\t\t\t<scope>test</scope>\n\t\t</dependency>"} {print}' pom.xml > pom.new && mv pom.new pom.xml
cat > .env <<ENV
PG_TAG=$PG_TAG
JAVA_VERSION=$JAVA_VERSION
WIREMOCK_TAG=$WIREMOCK_TAG
DB_PASSWORD=toko-lokal
DB_PORT=56459
WM_PORT=56469
APP_PORT=58590
PAYMENT_TIMEOUT_MS=500
PAYMENT_MAX_PERCOBAAN=2
COMPOSE_PROJECT_NAME=idp-lab-5-99
ENV

cd "$LAB/tes-api"
sed -e "s/BOOT_VERSION/$BOOT_VERSION/" -e "s/JAVA_VERSION/$JAVA_VERSION/" "$A/tes-api/pom.xml" > pom.xml
cp "$LAB/toko/mvnw" "$LAB/toko/mvnw.cmd" .; cp -R "$LAB/toko/.mvn" .
mkdir -p src/test/java/lab/idp/api
cp "$A/tes-api/ApiTestBase.java" "$A/tes-api/AwalApiTest.java" src/test/java/lab/idp/api/

cd "$LAB/toko"
./mvnw -q -DskipTests package
echo "lab 5-99 siap di $LAB (toko dan tes-api). WireMock tag: $WIREMOCK_TAG"
