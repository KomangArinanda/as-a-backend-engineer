#!/usr/bin/env bash
# Menyiapkan folder lab checkpoint 7-99: aplikasi checkout (dengan masalah) di ~/labs/spring/7-99.
# Pakai: export BOOT_VERSION=... JAVA_VERSION=... lalu bash <repo>/modules/7-99-checkpoint/aset/siapkan.sh
# Butuh Kafka lab (7-01) dan PostgreSQL (3-01) yang hidup. Aman diulang: folder lab dibuang dan dibangun ulang.
set -euo pipefail
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/spring/7-99}
: "${BOOT_VERSION:?isi BOOT_VERSION dari tabel Versi referensi di README}"
: "${JAVA_VERSION:?isi JAVA_VERSION dari README}"
docker info > /dev/null 2>&1 || { echo "Docker tidak hidup"; exit 1; }
(cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh --list --bootstrap-server kafka:9092 > /dev/null) \
  || { echo "Kafka lab tidak hidup: cd ~/labs/kafka && docker compose up -d --wait"; exit 1; }
cd ~/labs/db && docker compose exec -T db psql -U idp -d idplab -c "DROP DATABASE IF EXISTS idpcheckpoint WITH (FORCE)" -c "CREATE DATABASE idpcheckpoint" > /dev/null \
  || { echo "PostgreSQL lab tidak hidup: cd ~/labs/db && docker compose up -d --wait"; exit 1; }
rm -rf "$LAB"; mkdir -p "$LAB"; cd "$LAB"
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion="$BOOT_VERSION" -d javaVersion="$JAVA_VERSION" -d groupId=lab.idp -d artifactId=checkout -d packageName=lab.idp.checkout -d dependencies=web,jdbc,kafka,postgresql,actuator -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/checkout/CheckoutApplicationTests.java
cp "$A"/awal/*.java src/main/java/lab/idp/checkout/
cp "$A/awal/application.properties" "$A/schema.sql" src/main/resources/
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
echo "lab 7-99 siap"
