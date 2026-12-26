# Perkakas lab 6-99. Muat dengan: . $A/bantu.sh
LAB=${LAB:-$HOME/labs/spring/6-99}
cd "$LAB" || return 1
export APP_PORT=58690 STUB_PORT=58692
export JWT_SECRET="$(cat .jwt-secret)"
export DB_PASSWORD="$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)"
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  : > app.log
  java -Xmx384m -cp "target/classes:$(cat cp.txt)" lab.idp.order.OrderServiceApplication "$@" > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started OrderServiceApplication' app.log && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
stub_mati() { [ -n "$STUB" ] && kill $STUB 2>/dev/null && wait $STUB 2>/dev/null; STUB=; }
stub_nyala() {
  stub_mati
  java -Xmx48m Stub.java $STUB_PORT > stub.log 2>&1 &
  STUB=$!
  for i in $(seq 30); do curl -s -m 1 -o /dev/null localhost:$STUB_PORT/_admin/stats && { echo "stub siap"; return 0; }; sleep 1; done
  echo "stub gagal start, lihat stub.log"; return 1
}
token() { sh "$A/token.sh" "$@"; }
api() { # pakai: api <customerId> <path> [opsi curl]
  local siapa=$1 p=$2; shift 2
  curl -s -m 30 -w '\nstatus %{http_code}\n' -H "Authorization: Bearer $(token $siapa)" "$@" "localhost:$APP_PORT$p"
}
pm() { docker compose exec -T db psql -U idp -d idpspring "$@"; }
