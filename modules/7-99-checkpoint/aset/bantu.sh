# Perkakas lab 7-99. Pakai di tiap terminal baru: . $A/bantu.sh   (REPO dan A harus sudah diisi)
cd ~/labs/spring/7-99
export DB_PORT=${DB_PORT:-$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2)}; export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=${DB_PASSWORD:-$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)}
export APP_PORT=${APP_PORT:-58081}
S=src/main/java/lab/idp/checkout
kc() { (cd ~/labs/kafka && docker compose exec -T kafka /opt/kafka/bin/"$@"); }
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpcheckpoint -qtA -v ON_ERROR_STOP=1 "$@"); }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime || return 1
  java -cp "target/classes:$(cat cp.txt)" lab.idp.checkout.CheckoutApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    curl -s -o /dev/null localhost:$APP_PORT && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
api() { local p=$1; shift; curl -s "$@" "localhost:$APP_PORT$p"; }
buat() { kc kafka-topics.sh --create --topic "$1" --partitions "${2:-3}" --replication-factor 1 --bootstrap-server kafka:9092; }
jumlah() { kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic "$1" | awk -F: '{s+=$3} END {print s+0}'; }
lag() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "${1:-g-cp}"; }
# urutan <topik>: per event, order, partisi, seq; diurut per order (urutan baca per partisi dipertahankan)
urutan() { kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic "$1" --from-beginning --timeout-ms 5000 --formatter-property print.partition=true 2>/dev/null | awk '{ match($0, /"orderId":"o-[0-9]+"/); o = substr($0, RSTART + 11, RLENGTH - 12); match($0, /"seq":[0-9]+/); print o, "p" substr($1, 11, 1), "seq" substr($0, RSTART + 6, RLENGTH - 6) }' | sort -s -k1,1; }
# ulang: kosongkan tabel, hapus topik lab-cp-* dan grup g-cp, buat lab-cp-orders (3 partisi). Matikan app dulu.
ulang() {
  mati
  pm < src/main/resources/schema.sql > /dev/null 2>&1
  pm -c "TRUNCATE orders, outbox, processed_event, fulfillment RESTART IDENTITY" > /dev/null
  kc kafka-topics.sh --delete --topic 'lab-cp-.*' --bootstrap-server kafka:9092 > /dev/null 2>&1
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group g-cp > /dev/null 2>&1
  for i in $(seq 60); do kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep -q '^lab-cp-' || break; sleep 1; done
  kc kafka-topics.sh --list --bootstrap-server kafka:9092 | grep -q '^lab-cp-' && { echo "STOP: topik lab-cp-* belum hilang. Aplikasi lab masih jalan? Jalankan: mati"; return 1; }
  buat lab-cp-orders > /dev/null; buat lab-cp-orders.DLQ > /dev/null; buat lab-cp-urut > /dev/null
}
