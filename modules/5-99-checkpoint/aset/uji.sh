#!/usr/bin/env bash
# Penilai checkpoint 5-99. Pakai: bash <repo>/modules/5-99-checkpoint/aset/uji.sh  (LAB=<folder lab>, bawaan ~/labs/spring/5-99)
# Ini juga kunci jawaban: jangan dibuka sebelum selesai. Untuk tiap bug B1 sampai B5 ia memeriksa:
#  1. ada kelas tes bernama B<n>*Test di level yang benar (dikenali dari anotasi, bukan dari namanya),
#  2. SEBELUM: tes itu MERAH pada kode awal (kode produksi dan compose.yaml asli dari aset),
#  3. SESUDAH: seluruh suite HIJAU pada kodemu, dan tes acuan mentor juga lolos pada kodemu.
set -uo pipefail
A=$(cd "$(dirname "$0")" && pwd)
LAB=${LAB:-$HOME/labs/spring/5-99}
P=idp-lab-5-99
GAGAL=0
[ -f "$LAB/toko/.env" ] && [ -d "$LAB/tes-api/src" ] || { echo "folder lab tidak lengkap di $LAB (jalankan siapkan.sh dulu)"; exit 2; }
docker info > /dev/null 2>&1 || { echo "Docker tidak hidup"; exit 2; }
T="$LAB/.uji"; rm -rf "$T"; mkdir -p "$T"   # dibuang bila lolos; bila gagal, log tetap ada untuk dibaca
set -a; . "$LAB/toko/.env"; set +a
export BASE_URL="http://localhost:$APP_PORT" WM_URL="http://localhost:$WM_PORT"

level_kunci() { case $1 in 1) echo service;; 2) echo controller;; 3) echo repository;; 4) echo integration;; 5) echo api;; esac; }
level_tes() { # berkas -> level menurut isinya
  case "$1" in "$LAB"/tes-api/*) echo api; return;; esac
  if grep -q '@WebMvcTest' "$1"; then echo controller
  elif grep -q '@DataJpaTest' "$1"; then echo repository
  elif grep -qE '@SpringBootTest|extends IntegrationTestBase' "$1"; then echo integration
  elif grep -q 'MockitoExtension' "$1"; then echo service
  else echo tak-dikenal; fi
}
salin() { rsync -a --exclude target --exclude .git "$1"/ "$2"/; }
hasil() { # folder kelas -> MERAH | HIJAU | TAK-JALAN
  local f; f=$(ls "$1"/target/surefire-reports/TEST-*."$2".xml 2>/dev/null | head -1)
  if [ -z "$f" ]; then echo TAK-JALAN; elif grep -q '<failure \|<error ' "$f"; then echo MERAH; else echo HIJAU; fi
}
mvn_tes() { # folder log [pola kelas]
  rm -rf "$1/target/surefire-reports"
  if [ -n "${3:-}" ]; then
    (cd "$1" && ./mvnw -q test -Dtest="$3" -Dsurefire.failIfNoSpecifiedTests=false > "$2" 2>&1)
  else
    (cd "$1" && ./mvnw -q test > "$2" 2>&1)
  fi
}
naikkan() { (cd "$1" && ./mvnw -q -DskipTests package > "$T/paket.log" 2>&1 && docker compose -p $P up -d --build --wait > "$T/naik.log" 2>&1); }
turunkan() { (cd "$1" && docker compose -p $P down -v > /dev/null 2>&1); }

# Temukan kelas tes bernama B<n>*Test dan levelnya.
BENAR=("" "" "" "" "" ""); LAIN=("" "" "" "" "" "")
for n in 1 2 3 4 5; do
  for f in $(find "$LAB/toko/src/test" "$LAB/tes-api/src/test" -name "B${n}*Test.java" 2>/dev/null); do
    c=$(basename "$f" .java); lv=$(level_tes "$f")
    if [ "$lv" = "$(level_kunci $n)" ]; then BENAR[$n]="${BENAR[$n]} $c"; else LAIN[$n]="${LAIN[$n]} $c($lv)"; fi
  done
done
KELAS_TOKO=""; KELAS_API=""
for n in 1 2 3 4 5; do
  for f in $(find "$LAB/toko/src/test" -name "B${n}*Test.java" 2>/dev/null); do KELAS_TOKO="$KELAS_TOKO,$(basename "$f" .java)"; done
  for f in $(find "$LAB/tes-api/src/test" -name "B${n}*Test.java" 2>/dev/null); do KELAS_API="$KELAS_API,$(basename "$f" .java)"; done
done
KELAS_TOKO=${KELAS_TOKO#,}; KELAS_API=${KELAS_API#,}

echo "== 1. SEBELUM: tesmu pada kode awal yang berbug"
SEB_TOKO="$T/awal"; mkdir -p "$SEB_TOKO"; salin "$LAB/toko" "$SEB_TOKO"
find "$SEB_TOKO/src/main/java" -name '*.java' ! -name TokoApplication.java -delete   # tinggalkan kelas main bawaan Initializr
rm -rf "$SEB_TOKO/src/main/resources"; mkdir -p "$SEB_TOKO/src/main/resources"
cp "$A"/app/*.java "$SEB_TOKO/src/main/java/lab/idp/toko/"; cp "$A/application.properties" "$A/schema.sql" "$SEB_TOKO/src/main/resources/"
cp "$A/compose.yaml" "$SEB_TOKO/compose.yaml"
if [ -n "$KELAS_TOKO" ]; then
  mvn_tes "$SEB_TOKO" "$T/seb-toko.log" "$KELAS_TOKO"
  ls "$SEB_TOKO"/target/surefire-reports/*.xml > /dev/null 2>&1 || echo "  PERINGATAN: tes B* di toko tidak berjalan pada kode awal (gagal kompilasi?). Lihat: $T/seb-toko.log"
fi
if [ -n "$KELAS_API" ]; then
  turunkan "$LAB/toko"
  if naikkan "$SEB_TOKO"; then
    mvn_tes "$LAB/tes-api" "$T/seb-api.log" "$KELAS_API"
    mkdir -p "$T/seb-api/target"; cp -R "$LAB/tes-api/target/surefire-reports" "$T/seb-api/target/" 2>/dev/null
  else echo "  PERINGATAN: stack kode awal gagal naik: $T/naik.log"; fi
  turunkan "$SEB_TOKO"
fi

echo "== 2. SESUDAH: suite penuh pada kodemu"
mvn_tes "$LAB/toko" "$T/ses-toko.log"; SES_TOKO_RC=$?
if naikkan "$LAB/toko"; then
  mvn_tes "$LAB/tes-api" "$T/ses-api.log"; SES_API_RC=$?
else echo "  PERINGATAN: stack kodemu gagal naik: $T/naik.log"; SES_API_RC=1; fi

echo "== 3. ACUAN: tes mentor pada kodemu"
ACU="$T/acuan"; mkdir -p "$ACU"; salin "$LAB/toko" "$ACU"
find "$ACU/src/test" -name 'B[1-5]*Test.java' -delete; cp "$A"/kunci/B[1-4]*.java "$ACU/src/test/java/lab/idp/toko/"
mvn_tes "$ACU" "$T/acu-toko.log" 'B1ServiceTest,B2ControllerTest,B3RepositoryTest,B4IntegrationTest'
ACU_API="$T/acuan-api"; mkdir -p "$ACU_API"; salin "$LAB/tes-api" "$ACU_API"
find "$ACU_API/src/test" -name 'B[1-5]*Test.java' -delete; cp "$A/kunci/B5ApiTest.java" "$ACU_API/src/test/java/lab/idp/api/"
mvn_tes "$ACU_API" "$T/acu-api.log" 'B5ApiTest'

echo
printf '%-4s %-8s %-20s %-9s %-8s %s\n' Bug Level Tes Sebelum Sesudah Acuan
for n in 1 2 3 4 5; do
  set -- ${BENAR[$n]}; c=${1:-}
  if [ -z "$c" ]; then
    printf '%-4s %-8s %-20s %-9s %-8s %s\n' "B$n" SALAH "$([ -n "${LAIN[$n]}" ] && echo ada || echo "TIADA")" - - -
    [ -n "${LAIN[$n]}" ] && echo "     tes B$n yang kamu tulis ada di level:${LAIN[$n]} (tidak dihitung: bukan level yang tepat)"
    GAGAL=1; continue
  fi
  if [ $n -eq 5 ]; then
    sb=$(hasil "$T/seb-api" "$c"); ses=$(hasil "$LAB/tes-api" "$c"); ac=$(hasil "$ACU_API" B5ApiTest)
  else
    case $n in 1) k=B1ServiceTest;; 2) k=B2ControllerTest;; 3) k=B3RepositoryTest;; *) k=B4IntegrationTest;; esac
    sb=$(hasil "$SEB_TOKO" "$c"); ses=$(hasil "$LAB/toko" "$c"); ac=$(hasil "$ACU" $k)
  fi
  [ "$ac" = HIJAU ] && ac=LOLOS || ac=GAGAL
  printf '%-4s %-8s %-20s %-9s %-8s %s\n' "B$n" BENAR "$c" "$sb" "$ses" "$ac"
  [ "$sb" = MERAH ] && [ "$ses" = HIJAU ] && [ "$ac" = LOLOS ] || GAGAL=1
  [ -n "${LAIN[$n]}" ] && echo "     juga ada tes B$n di level lain:${LAIN[$n]} (tidak dihitung)"
done
[ "$SES_TOKO_RC" -eq 0 ] && [ "$SES_API_RC" -eq 0 ] || { echo "Suite penuh belum hijau (toko rc=$SES_TOKO_RC, tes-api rc=$SES_API_RC)"; GAGAL=1; }
if [ "$GAGAL" -eq 0 ]; then echo "UJI LOLOS: kelima bug punya tes merah di level yang benar, dan hijau sesudah perbaikan."
else echo "UJI BELUM LOLOS. Log lengkap ada di $T"; fi
[ "$GAGAL" -eq 0 ] && rm -rf "$T"
exit $GAGAL
