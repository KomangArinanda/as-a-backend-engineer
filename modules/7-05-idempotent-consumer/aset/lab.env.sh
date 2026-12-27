# Variabel dan fungsi bantu modul 7-05. Dipakai dengan: source $REPO/modules/7-05-idempotent-consumer/aset/lab.env.sh
# REPO harus sudah diisi. Aman di-source berulang kali di terminal baru.
[ -n "$REPO" ] || { echo "STOP: isi REPO dulu (folder repo mentoring ini)"; return 1; }
[ -d ~/labs/spring/7-05 ] || { echo "STOP: ~/labs/spring/7-05 belum ada, ikuti Persiapan di index.md"; return 1; }
[ -d ~/labs/kafka ] || { echo "STOP: ~/labs/kafka belum ada, kerjakan modul 7-01 dulu"; return 1; }
[ -f ~/labs/db/.env ] || { echo "STOP: ~/labs/db/.env belum ada, kerjakan modul 3-01 dulu"; return 1; }
cd ~/labs/spring/7-05
export A=$REPO/modules/7-05-idempotent-consumer/aset
export KAFKA_BOOTSTRAP=${KAFKA_BOOTSTRAP:-localhost:${KAFKA_PORT:-59092}}
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
export APP_PORT=${APP_PORT:-58081}
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
pe() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpevent -v ON_ERROR_STOP=1 "$@"); }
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
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "${2:-1}" --replication-factor 1 --bootstrap-server kafka:9092; }
kirim() { api "/kirim?topik=$1&jumlah=$2" -X POST | head -1; }
ganda() { api "/kirim-ganda?topik=$1&jumlah=$2&salinan=${3:-2}" -X POST | head -1; }
grup() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$1"; }
hitung() { echo "total=$(wc -l < diproses.txt | tr -d ' ') unik=$(cut -d' ' -f1 diproses.txt | sort -u | wc -l | tr -d ' ') ganda=$(cut -d' ' -f1 diproses.txt | sort | uniq -d | wc -l | tr -d ' ')"; }
hasil() { pe -At -c "SELECT 'fulfillment='||count(*)||' order_unik='||count(DISTINCT order_id)||' total_amount='||coalesce(sum(amount),0)||' dedup='||(SELECT count(*) FROM processed_event)||' status='||(SELECT count(*) FROM status_pesanan) FROM fulfillment"; }
kosong() { pe -q -c "TRUNCATE fulfillment, processed_event, status_pesanan RESTART IDENTITY"; rm -f diproses.txt; }
