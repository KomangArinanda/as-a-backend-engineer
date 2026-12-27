# Variabel dan fungsi bantu modul 7-04. Dipakai dengan: source $REPO/modules/7-04-consumer-group-offset-dan-rebalance/aset/lab.env.sh
# REPO harus sudah diisi. Aman di-source berulang kali di terminal baru.
[ -n "$REPO" ] || { echo "STOP: isi REPO dulu (folder repo mentoring ini)"; return 1; }
[ -d ~/labs/spring/7-04 ] || { echo "STOP: ~/labs/spring/7-04 belum ada, ikuti Persiapan di index.md"; return 1; }
[ -d ~/labs/kafka ] || { echo "STOP: ~/labs/kafka belum ada, kerjakan modul 7-01 dulu"; return 1; }
cd ~/labs/spring/7-04
export A=$REPO/modules/7-04-consumer-group-offset-dan-rebalance/aset
export KAFKA_BOOTSTRAP=${KAFKA_BOOTSTRAP:-localhost:${KAFKA_PORT:-59092}}
export APP_PORT=${APP_PORT:-58081}
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    curl -s -o /dev/null localhost:$APP_PORT && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
mati2() { [ -n "$APP2" ] && kill $APP2 2>/dev/null && wait $APP2 2>/dev/null; APP2=; }
lagi() { mati2; java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=58082 "$@" > app2.log 2>&1 & APP2=$!; }
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "${2:-1}" --replication-factor 1 --bootstrap-server kafka:9092; }
kirim() { api "/kirim?topik=$1&jumlah=$2" -X POST | head -1; }
grup() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1"; }
hitung() { echo "total=$(wc -l < diproses.txt | tr -d ' ') unik=$(cut -d' ' -f1 diproses.txt | sort -u | wc -l | tr -d ' ') ganda=$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')"; }
