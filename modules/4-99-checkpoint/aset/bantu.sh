# Perkakas lab 4-99. Pakai di tiap terminal baru: . $A/bantu.sh
cd ~/labs/spring/4-99/order-service
export DB_PORT=${DB_PORT:-$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2)}; export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
export APP_PORT=58990
J='Content-Type: application/json'
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -v ON_ERROR_STOP=1 "$@"); }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
# nyala [argumen aplikasi]. Profil bawaan prod; "PROFIL= nyala" berarti tanpa profil.
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime || return 1
  : > app.log   # buang log lama supaya pengecekan "Started" di bawah tidak membaca jalan sebelumnya
  java -cp "target/classes:$(cat cp.txt)" lab.idp.order.OrderServiceApplication \
    --spring.profiles.active=${PROFIL-prod} --logging.level.org.hibernate.SQL=DEBUG "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started OrderServiceApplication' app.log && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; mati; return 1
}
api() { local p=$1; shift; curl -s -w '\nstatus %{http_code}\n' "$@" "localhost:$APP_PORT$p"; }
# hitungsql <path>: jumlah statement Hibernate yang muncul di log untuk satu GET.
hitungsql() {
  local a b
  a=$(grep -c 'org.hibernate.SQL' app.log)
  curl -s -o /dev/null "localhost:$APP_PORT$1" || { echo "app mati"; return 1; }
  b=$(grep -c 'org.hibernate.SQL' app.log)
  echo $((b - a))
}
