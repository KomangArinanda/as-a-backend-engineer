#!/usr/bin/env bash
# Menyiapkan INC-4099: database idpspring dan proyek ~/labs/spring/4-99/order-service.
# Aman diulang: database dibangun ulang, proyek lama dipindah (tidak dihapus).
set -euo pipefail
A=$(cd "$(dirname "$0")" && pwd)
: "${BOOT_VERSION:?isi dari tabel README}" "${JAVA_VERSION:?isi dari tabel README}"
DB=$HOME/labs/db
L=$HOME/labs/spring/4-99
P=$L/order-service
export DB_PORT=${DB_PORT:-$(grep '^DB_PORT=' "$DB/.env" | cut -d= -f2)}
export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' "$DB/.env" | cut -d= -f2-)
(cd "$DB" && docker compose up -d --wait && docker compose exec -T db psql -U idp -d idplab -q -v ON_ERROR_STOP=1 \
  -c "SET client_min_messages = warning" -c "DROP DATABASE IF EXISTS idpspring WITH (FORCE)" -c "CREATE DATABASE idpspring")
mkdir -p "$L"
if [ -e "$P" ]; then
  lama=$P.lama.$(date +%Y%m%d%H%M%S)
  mv "$P" "$lama"
  echo "proyek lama dipindah ke $lama"
fi
mkdir "$P"
cd "$P"
curl -sfS https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d bootVersion="$BOOT_VERSION" -d javaVersion="$JAVA_VERSION" -d groupId=lab.idp \
  -d artifactId=order-service -d name=order-service -d packageName=lab.idp.order \
  -d dependencies=web,data-jpa,flyway,postgresql,validation,lombok -o x.zip
unzip -q x.zip
rm x.zip HELP.md src/test/java/lab/idp/order/*Tests.java
cp -R "$A/awal/." .
printf '\ncp.txt\n*.log\n' >> .gitignore
rekam() { git add -A && git -c user.name=tim -c user.email=tim@order.invalid -c commit.gpgsign=false commit -qm "$1"; }
git init -q
rekam "rilis: order-service"
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
# Rilis sebelumnya sudah pernah jalan: database dimigrasikan dengan skrip saat itu.
java -cp "target/classes:$(cat cp.txt)" lab.idp.order.OrderServiceApplication \
  --spring.main.web-application-type=none --spring.jpa.hibernate.ddl-auto=none > siapkan.log 2>&1 \
  || { echo "migrasi awal gagal, lihat $P/siapkan.log"; exit 1; }
cp -R "$A/rilis/." .
rekam "fitur: catatan order"
echo "order-service siap di $P"
