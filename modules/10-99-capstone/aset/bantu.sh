# Perkakas lab 10-99. Muat dengan: . $A/bantu.sh
LAB=${LAB:-$HOME/labs/track10/10-99}
cd "$LAB" || return 1
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
beban() { java -Xmx128m Beban.java "$@"; }
mati() { if [ -n "${APP:-}" ]; then kill $APP 2>/dev/null; wait $APP 2>/dev/null; APP=; fi; }
skema() { pm -q -f /sql/skema.sql < /dev/null && pm -q -f /sql/tambahan.sql < /dev/null; }
# Mengosongkan data latihan: container database dibuat ulang (datanya di memori).
ulangdata() { mati; docker compose up -d --wait --force-recreate db && skema; }
nyala() {
  mati
  skema || return 1
  ./mvnw -q -DskipTests clean compile || return 1
  : > app.log
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.krs.KrsApplication > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started KrsApplication' app.log && { echo "aplikasi siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "gagal start, lihat app.log"; return 1
}
