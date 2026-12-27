# Variabel dan fungsi bantu modul 7-07. Dipakai dengan: source $REPO/modules/7-07-testing-kafka/aset/lab.env.sh
# REPO harus sudah diisi. Aman di-source berulang kali di terminal baru.
[ -n "$REPO" ] || { echo "STOP: isi REPO dulu (folder repo mentoring ini)"; return 1; }
[ -d ~/labs/spring/7-07 ] || { echo "STOP: ~/labs/spring/7-07 belum ada, ikuti Persiapan di index.md"; return 1; }
cd ~/labs/spring/7-07
export A=$REPO/modules/7-07-testing-kafka/aset
uji() {
  [ -n "$PG_TAG" ] && [ -n "$KAFKA_TAG" ] || { echo "STOP: isi PG_TAG dan KAFKA_TAG dulu"; return 1; }
  ./mvnw test "$@" > mvn.log 2>&1; grep -E 'Tests run:.*in lab|BUILD|^\[ERROR\]   ' mvn.log | cut -c1-150; }
