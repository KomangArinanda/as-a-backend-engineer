#!/usr/bin/env bash
# Membuat proyek lab 10-99 dan menyalakan database. Aman diulang: proyek lama dipindah, tidak dihapus.
set -e
: "${BOOT_VERSION:?isi BOOT_VERSION}" "${JAVA_VERSION:?isi JAVA_VERSION}" "${PG_TAG:?isi PG_TAG}"
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/track10/10-99}
if [ -e "$LAB" ]; then mv "$LAB" "$LAB.lama.$(date +%Y%m%d%H%M%S)"; fi
mkdir -p "$LAB/sql" && cd "$LAB"
curl -sf https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d bootVersion="$BOOT_VERSION" -d javaVersion="$JAVA_VERSION" -d groupId=lab.idp \
  -d artifactId=krs -d packageName=lab.idp.krs -d dependencies=web,jdbc,postgresql -o x.zip
unzip -q x.zip
rm x.zip src/test/java/lab/idp/krs/KrsApplicationTests.java
cp "$A"/kode/*.java src/main/java/lab/idp/krs/
cp "$A"/kode/application.properties src/main/resources/
cp "$A"/compose.yaml "$A"/KEBUTUHAN.md "$A"/RANCANGAN.md "$A"/ADR.md "$A"/Estimasi.java "$A"/Beban.java .
cp "$A"/skema.sql "$A"/tambahan.sql sql/
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=latihan%s\n' "$PG_TAG" "$RANDOM$RANDOM" > .env
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q -f /sql/skema.sql < /dev/null
echo "lab siap di $LAB"
