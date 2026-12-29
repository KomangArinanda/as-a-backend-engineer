# Perkakas lab 9-99. Muat dengan: . $A/bantu.sh
LAB=${LAB:-$HOME/labs/track9/9-99}
cd "$LAB" || return 1
S1=http://localhost:58990   # instance A, log: a.log
S2=http://localhost:58991   # instance B, log: b.log
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
pm() { docker compose exec -T primary psql -U idp -d idplab "$@"; }
pr() { docker compose exec -T replica psql -U idp -d idplab "$@"; }
rc() { docker compose exec -T redis redis-cli "$@"; }
mati() { for p in $APP_A $APP_B; do kill $p 2>/dev/null; wait $p 2>/dev/null; done; APP_A=; APP_B=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  : > a.log; : > b.log
  APP_PORT=58990 java -Xmx192m -XX:+UseSerialGC -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication > a.log 2>&1 &
  APP_A=$!
  APP_PORT=58991 java -Xmx192m -XX:+UseSerialGC -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication > b.log 2>&1 &
  APP_B=$!
  for i in $(seq 120); do
    grep -q 'Started TokoApplication' a.log && grep -q 'Started TokoApplication' b.log && { echo "dua instance siap"; return 0; }
    kill -0 $APP_A 2>/dev/null && kill -0 $APP_B 2>/dev/null || break
    sleep 1
  done
  echo "gagal start, lihat a.log dan b.log"; return 1
}
