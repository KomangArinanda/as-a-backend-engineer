#!/usr/bin/env bash
# Membuat proyek lab 6-99 dan menyalakan database. Aman diulang: proyek lama dipindah.
set -e
: "${BOOT_VERSION:?isi BOOT_VERSION}" "${JAVA_VERSION:?isi JAVA_VERSION}" "${PG_TAG:?isi PG_TAG}"
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/spring/6-99}
[ -e "$LAB" ] && mv "$LAB" "$LAB.lama.$(date +%Y%m%d%H%M%S)"
mkdir -p "$LAB" && cd "$LAB"
curl -sf https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d bootVersion="$BOOT_VERSION" -d javaVersion="$JAVA_VERSION" -d groupId=lab.idp \
  -d artifactId=order-service -d name=OrderService -d packageName=lab.idp.order \
  -d dependencies=web,actuator,jdbc,postgresql,security,oauth2-resource-server -o x.zip
unzip -q x.zip
rm x.zip HELP.md src/test/java/lab/idp/order/OrderServiceApplicationTests.java
cp "$A"/awal/java/*.java src/main/java/lab/idp/order/
cp "$A"/awal/application.properties "$A"/awal/schema.sql src/main/resources/
cp "$A"/awal/compose.yaml "$A"/awal/Stub.java "$A"/awal/KONTRAK.md .
cp -R "$A"/potongan .
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' "$PG_TAG" rahasia-lab-699 > .env
openssl rand -hex 32 > .jwt-secret && chmod 600 .jwt-secret
docker compose up -d --wait
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
echo "order-service siap di $LAB"
