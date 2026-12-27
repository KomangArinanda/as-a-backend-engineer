# Variabel dan fungsi bantu modul 7-08. Dipakai dengan: source $REPO/modules/7-08-observability-kafka/aset/lab.env.sh
# REPO harus sudah diisi. Aman di-source berulang kali di terminal baru.
[ -n "$REPO" ] || { echo "STOP: isi REPO dulu (folder repo mentoring ini)"; return 1; }
[ -d ~/labs/spring/7-08 ] || { echo "STOP: ~/labs/spring/7-08 belum ada, ikuti Persiapan di index.md"; return 1; }
[ -d ~/labs/kafka ] || { echo "STOP: ~/labs/kafka belum ada, kerjakan modul 7-01 dulu"; return 1; }
cd ~/labs/spring/7-08
export A=$REPO/modules/7-08-observability-kafka/aset
export KAFKA_BOOTSTRAP=${KAFKA_BOOTSTRAP:-localhost:${KAFKA_PORT:-59092}}
export APP_PORT=${APP_PORT:-58081} APP_PORT_C=${APP_PORT_C:-58082}
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
bangun() { ./mvnw -q -DskipTests compile; }
tunggu() { for i in $(seq 90); do curl -s -o /dev/null localhost:$1 && return 0; sleep 1; done; return 1; }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
matiC() { [ -n "$APPC" ] && kill $APPC 2>/dev/null && wait $APPC 2>/dev/null; APPC=; }
nyala() { mati; java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication "$@" > app.log 2>&1 & APP=$!; tunggu $APP_PORT && echo "producer siap" || echo "gagal, lihat app.log"; }
nyalaC() { matiC; java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication --server.port=$APP_PORT_C --lab.consumer=true "$@" > consumer.log 2>&1 & APPC=$!; tunggu $APP_PORT_C && echo "consumer siap" || echo "gagal, lihat consumer.log"; }
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
apiC() { local p=$1; shift; curl -s "$@" "localhost:$APP_PORT_C$p"; }
lag() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1"; }
baca() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --max-messages "$2" --timeout-ms 15000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.headers=true 2>/dev/null; }
