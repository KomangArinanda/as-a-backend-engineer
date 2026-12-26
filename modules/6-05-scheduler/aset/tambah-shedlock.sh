#!/usr/bin/env sh
# Menambah dependency ShedLock ke pom.xml di folder kerja. Versi dibaca dari versi.env.
. "$(dirname "$0")/versi.env"
grep -q 'shedlock-spring' pom.xml && { echo "shedlock sudah ada di pom.xml"; exit 0; }
awk -v v="$SHEDLOCK_VERSION" '
  /<\/dependencies>/ && !sudah {
    split("shedlock-spring shedlock-provider-jdbc-template", a, " ")
    for (i = 1; i <= 2; i++)
      printf "\t\t<dependency>\n\t\t\t<groupId>net.javacrumbs.shedlock</groupId>\n\t\t\t<artifactId>%s</artifactId>\n\t\t\t<version>%s</version>\n\t\t</dependency>\n", a[i], v
    sudah = 1
  }
  { print }
' pom.xml > pom.xml.baru && mv pom.xml.baru pom.xml && echo "shedlock ditambahkan"
