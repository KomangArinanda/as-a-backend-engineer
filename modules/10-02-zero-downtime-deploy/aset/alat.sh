# Muat dengan:  . ./alat.sh   (dari folder lab). Ulangi di setiap terminal baru.
set -a; . ./.env; set +a
export DB_PORT=${DB_PORT:-57012}
pm() { docker compose exec -T db psql -v ON_ERROR_STOP=1 -U idp "$@"; }
# mulai <port> <jar> [pengaturan...] : menyalakan satu instance di latar belakang
# (catatan instance sebelumnya disimpan di app-<port>.lama.log)
mulai() { local p=$1 j=$2; shift 2; [ -f "app-$p.log" ] && mv "app-$p.log" "app-$p.lama.log"; nohup java -Xmx192m -jar "$j" --server.port="$p" "$@" > "app-$p.log" 2>&1 & echo $! > "pid-$p"; }
kode() { curl -s -m 5 -o /dev/null -w '%{http_code}' "$@"; }
# tunggu_siap <port> : menunggu readiness menjawab 200 (paling lama sekitar 90 detik)
tunggu_siap() {
  for _ in $(seq 90); do
    [ "$(kode "localhost:$1/actuator/health/readiness")" = 200 ] && return 0
    kill -0 "$(cat "pid-$1")" 2>/dev/null || break
    sleep 1
  done
  echo "instance $1 tidak siap, lihat app-$1.log"; return 1
}
# hentikan <port> [sinyal] : mengirim sinyal (bawaan TERM) lalu menunggu prosesnya selesai
hentikan() {
  [ -f "pid-$1" ] || return 0
  kill -s "${2:-TERM}" "$(cat "pid-$1")" 2>/dev/null
  while kill -0 "$(cat "pid-$1")" 2>/dev/null; do sleep 0.2; done
  rm -f "pid-$1"
}
# atur <port> down|aktif : mengeluarkan atau memasukkan instance dari daftar tujuan Nginx
atur() {
  local tanda=""; [ "$2" = down ] && tanda=" down"
  sed -i.bak "s/\\(server 127.0.0.1:$1\\)[^;]*;/\\1$tanda;/" nginx/toko.conf && rm nginx/toko.conf.bak
  docker compose exec -T nginx nginx -s reload 2>/dev/null
  sleep 1
}
# nyala : dua instance versi v1 di port 59020 dan 59021
nyala() {
  mati
  for p in 59020 59021; do mulai $p rilis/toko-v1.jar; done
  for p in 59020 59021; do tunggu_siap $p || return 1; atur $p aktif; done
  echo "semua siap"
}
mati() { hentikan 59020; hentikan 59021; }
