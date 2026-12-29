# Perkakas lab 8-99. Muat dengan: . $A/bantu.sh
LAB=${LAB:-$HOME/labs/track8/8-99}
cd "$LAB" || return 1
G=http://127.0.0.1:58893    # pintu depan (gateway)
S1=http://127.0.0.1:58890   # langsung ke app1
S2=http://127.0.0.1:58891   # langsung ke app2
RINA='Authorization: kunci-rina'
BUDI='Authorization: kunci-budi'
KURIR='Authorization: kunci-kurir'
siap() {
  for i in $(seq 150); do
    curl -sf -m 2 -o /dev/null $S1/api/katalog && curl -sf -m 2 -o /dev/null $S2/api/katalog && { echo "app siap"; return 0; }
    sleep 1
  done
  echo "app belum siap, lihat: docker compose logs app1 app2"; return 1
}
muat() { docker compose exec -T web nginx -t -q && docker compose exec -T web nginx -s reload >/dev/null 2>&1; sleep 2; }
pasang() {
  ./mvnw -q -DskipTests package && cp target/toko-0.0.1-SNAPSHOT.jar deploy/baru.jar &&
  mv deploy/baru.jar deploy/toko.jar && docker compose up -d --force-recreate app1 app2 && siap && muat
}
pm() { docker compose exec -T db psql -U idp -d toko "$@"; }
