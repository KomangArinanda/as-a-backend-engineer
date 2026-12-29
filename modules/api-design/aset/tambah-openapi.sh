#!/usr/bin/env bash
# Menambahkan library pembuat dokumen OpenAPI ke proyek. Jalankan dari folder proyek.
set -e
A=$(cd "$(dirname "$0")" && pwd)
[ -f pom.xml ] && [ -d src/main/java/lab/idp/papan/web ] || { echo "jalankan dari folder proyek lab"; exit 1; }
. "$A/versi.env"
if grep -q springdoc pom.xml; then
  echo "dependency sudah ada"
else
  awk -v v="$SPRINGDOC_VERSION" '
    /<\/dependencies>/ && !s {
      print "\t\t<dependency>"
      print "\t\t\t<groupId>org.springdoc</groupId>"
      print "\t\t\t<artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>"
      print "\t\t\t<version>" v "</version>"
      print "\t\t</dependency>"
      s=1
    }
    { print }' pom.xml > pom.baru && mv pom.baru pom.xml
  echo "dependency ditambahkan ke pom.xml"
fi
[ -f src/main/java/lab/idp/papan/web/OpenApiConfig.java ] || cp "$A/kode/OpenApiConfig.java" src/main/java/lab/idp/papan/web/
echo "kerangka ada di web/OpenApiConfig.java; lanjutkan dengan: nyala"
