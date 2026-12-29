#!/usr/bin/env bash
# Membuat proyek lab papan pengumuman. Pakai: bash $A/siapkan.sh
set -e
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/spring/api-design}
: "${BOOT_VERSION:?isi dengan: export BOOT_VERSION=<isi dari README>}"
: "${PG_TAG:?isi dengan: export PG_TAG=<versi mayor dari README>}"
if [ -d "$LAB" ]; then mv "$LAB" "$LAB.lama.$(date +%Y%m%d-%H%M%S)"; echo "proyek lama dipindah, tidak dihapus"; fi
mkdir -p "$LAB"
cd "$LAB"
curl -sf https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d bootVersion="$BOOT_VERSION" -d javaVersion="${JAVA_VERSION:-21}" -d groupId=lab.idp \
  -d artifactId=papan -d packageName=lab.idp.papan \
  -d dependencies=web,data-jpa,postgresql,flyway,validation -o x.zip
unzip -q x.zip && rm x.zip
J=src/main/java/lab/idp/papan
K=$A/kode
mkdir -p $J/controller $J/service $J/repository $J/entity $J/dto $J/web src/main/resources/db/migration
cp "$K"/PengumumanController.java $J/controller/
cp "$K"/PengumumanService.java "$K"/Kursor.java $J/service/
cp "$K"/PengumumanRepository.java $J/repository/
cp "$K"/Pengumuman.java "$K"/Kategori.java $J/entity/
cp "$K"/*Request.java "$K"/*Response.java $J/dto/
cp "$K"/*Exception.java "$K"/ApiExceptionHandler.java $J/web/
cp "$K"/application.properties src/main/resources/
cp "$K"/V*.sql src/main/resources/db/migration/
cp "$K"/compose.yaml .
printf '\n.env\napp.log\napp.pid\n' >> .gitignore
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=latihan123\n' "$PG_TAG" > .env
echo "membangun aplikasi (pertama kali bisa beberapa menit)"
MAVEN_OPTS=-Xmx384m nice ./mvnw -q -DskipTests package
docker compose up -d --wait
echo "lab siap di $LAB"
