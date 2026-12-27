# Variabel dan fungsi bantu modul 7-03. Dipakai dengan: source $REPO/modules/7-03-producer-aman-dan-kontrak-event/aset/lab.env.sh
# REPO harus sudah diisi. Aman di-source berulang kali di terminal baru.
[ -n "$REPO" ] || { echo "STOP: isi REPO dulu (folder repo mentoring ini)"; return 1; }
[ -d ~/labs/spring/7-03 ] || { echo "STOP: ~/labs/spring/7-03 belum ada, ikuti Persiapan di index.md"; return 1; }
[ -d ~/labs/kafka ] || { echo "STOP: ~/labs/kafka belum ada, kerjakan modul 7-01 dulu"; return 1; }
cd ~/labs/spring/7-03
export A=$REPO/modules/7-03-producer-aman-dan-kontrak-event/aset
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
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
isi() { kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s+0}'; }
baca() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --max-messages "$2" --timeout-ms 15000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.headers=true 2>/dev/null; }
