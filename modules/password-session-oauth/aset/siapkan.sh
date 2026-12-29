#!/usr/bin/env bash
# Membuat proyek lab akun. Pakai: bash $A/siapkan.sh
set -e
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/spring/password-session-oauth}
: "${BOOT_VERSION:?isi dengan: export BOOT_VERSION=<isi dari README>}"
: "${PG_TAG:?isi dengan: export PG_TAG=<versi mayor dari README>}"
[ -d "$LAB" ] && { mv "$LAB" "$LAB.lama.$(date +%Y%m%d-%H%M%S)"; echo "proyek lama dipindah, tidak dihapus"; }
mkdir -p "$LAB"
cd "$LAB"
curl -sf https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d bootVersion="$BOOT_VERSION" -d javaVersion="${JAVA_VERSION:-21}" -d groupId=lab.idp \
  -d artifactId=akun -d packageName=lab.idp.akun \
  -d dependencies=web,data-jpa,postgresql,flyway,validation -o x.zip
unzip -q x.zip && rm x.zip
# hanya modul hashing dari Spring Security, tanpa filter keamanan
awk '/<dependencies>/ && !s {print; print "\t\t<dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-crypto</artifactId></dependency>"; s=1; next} {print}' pom.xml > pom.baru && mv pom.baru pom.xml
J=src/main/java/lab/idp/akun
K=$A/kode
mkdir -p $J/controller $J/service $J/repository $J/entity $J/dto $J/web src/main/resources/db/migration
cp "$K"/AuthController.java $J/controller/
cp "$K"/AuthService.java "$K"/PasswordConfig.java $J/service/
cp "$K"/AkunRepository.java $J/repository/
cp "$K"/Akun.java $J/entity/
cp "$K"/*Request.java "$K"/*Response.java $J/dto/
cp "$K"/*Exception.java "$K"/ApiExceptionHandler.java $J/web/
cp "$K"/application.properties src/main/resources/
cp "$K"/V1__akun.sql src/main/resources/db/migration/
cp "$K"/compose.yaml .
printf '\n.env\napp.log\napp.pid\n*.cookie\n' >> .gitignore
[ -f .env ] || printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=latihan123\n' "$PG_TAG" > .env
echo "membangun aplikasi (pertama kali bisa beberapa menit)"
MAVEN_OPTS=-Xmx384m ./mvnw -q -DskipTests package
docker compose up -d --wait
echo "lab siap di $LAB"
