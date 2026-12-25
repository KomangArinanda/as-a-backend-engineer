#!/bin/sh
# Menambah bagian pom.xml untuk modul 4-06. Jalankan di folder proyek.
#   pom.sh mapstruct            dependency MapStruct
#   pom.sh processor sesudah    processor MapStruct sesudah Lombok
#   pom.sh processor sebelum    processor MapStruct sebelum Lombok (untuk percobaan)
#   pom.sh processor hapus      buang processor MapStruct
#   pom.sh archunit             dependency ArchUnit (scope test)
set -e
. "$(dirname "$0")/versi.env"
[ -f pom.xml ] || { echo "pom.xml tidak ada di folder ini" >&2; exit 1; }

tambah_dependency() { # groupId artifactId versi scope
  grep -q "<artifactId>$2</artifactId>" pom.xml && { echo "$2 sudah ada"; return; }
  awk -v g="$1" -v a="$2" -v v="$3" -v s="$4" '
    /<\/dependencies>/ && !sudah {
      printf "\t\t<dependency>\n\t\t\t<groupId>%s</groupId>\n\t\t\t<artifactId>%s</artifactId>\n\t\t\t<version>%s</version>\n", g, a, v
      if (s != "") printf "\t\t\t<scope>%s</scope>\n", s
      printf "\t\t</dependency>\n"; sudah=1
    } {print}' pom.xml > pom.tmp && mv pom.tmp pom.xml
  echo "$2 ditambahkan"
}

# Membuang processor lama, lalu (bila posisi diisi) memasangnya di sekitar Lombok.
atur_processor() { # sebelum|sesudah|hapus
  awk -v posisi="$1" -v v="$MAPSTRUCT_VERSION" '
    function cetak() {
      print "\t\t\t\t\t\t\t\t<path>"
      print "\t\t\t\t\t\t\t\t\t<groupId>org.mapstruct</groupId>"
      print "\t\t\t\t\t\t\t\t\t<artifactId>mapstruct-processor</artifactId>"
      print "\t\t\t\t\t\t\t\t\t<version>" v "</version>"
      print "\t\t\t\t\t\t\t\t</path>"
    }
    /<path>/ {blok=$0; dalam=1; next}
    dalam {
      blok=blok "\n" $0
      if (/<\/path>/) {
        dalam=0
        if (blok ~ /mapstruct-processor/) next
        lombok = (blok ~ /<artifactId>lombok</)
        if (lombok && posisi=="sebelum") cetak()
        print blok
        if (lombok && posisi=="sesudah") cetak()
      }
      next
    }
    {print}' pom.xml > pom.tmp && mv pom.tmp pom.xml
}

case "$1 $2" in
  "mapstruct ") tambah_dependency org.mapstruct mapstruct "$MAPSTRUCT_VERSION" "" ;;
  "archunit ") tambah_dependency com.tngtech.archunit archunit "$ARCHUNIT_VERSION" test ;;
  "processor sebelum"|"processor sesudah") atur_processor "$2"; echo "processor MapStruct dipasang $2 Lombok" ;;
  "processor hapus") atur_processor hapus; echo "processor MapStruct dibuang" ;;
  *) echo "pakai: pom.sh mapstruct | processor sebelum|sesudah|hapus | archunit" >&2; exit 1 ;;
esac
