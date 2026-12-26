#!/usr/bin/env sh
# pakai: sh uji.sh   (di folder proyek, app sudah jalan lewat Compose)
# Mem-pause lalu unpause db milik proyek lab, dan men-deploy ulang container app lab.
U=localhost:58640
kode() { curl -s -o /dev/null -m 20 -w '%{http_code}' "$U$1"; }
badan() { echo "{\"email\":\"budi@contoh.id\",\"nomorKartu\":\"4111111111111111\",\"metode\":\"$1\",\"total\":$2}"; }
kirim() { curl -s -o /dev/null -m 30 -w '%{http_code}' -H 'Content-Type: application/json' -H "X-Trace-Id: $1" -d "$(badan "$2" "$3")" "$U/pesanan$4"; }
hitung() { n=$(curl -s -m 20 "$U/actuator/metrics/$1" | grep -o '"COUNT","value":[0-9]*' | grep -o '[0-9]*$'); echo "${n:-0}"; }
tunggu() { i=0; until [ "$(kode /actuator/health/readiness)" = 200 ] || [ $i -ge 60 ]; do sleep 2; i=$((i+1)); done; }
status_health() { docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}tidak-ada{{end}}' "$(docker compose ps -q app)"; }
trap 'docker compose unpause db >/dev/null 2>&1' EXIT

tunggu
buka=$(curl -s $U/actuator | grep -o '"[a-z]*[-a-zA-Z]*":{"href"' | cut -d'"' -f2 | sed 's/-.*//' | grep -v '^self$' | sort -u | paste -sd, -)
echo "endpoint terbuka=$buka env=$(kode /actuator/env) heapdump=$(kode /actuator/heapdump)"
echo "sehat    liveness=$(kode /actuator/health/liveness) readiness=$(kode /actuator/health/readiness)"

docker compose pause db >/dev/null 2>&1
echo "db-macet liveness=$(kode /actuator/health/liveness) readiness=$(kode /actuator/health/readiness)"
docker compose unpause db >/dev/null 2>&1
tunggu
echo "db-pulih readiness=$(kode /actuator/health/readiness)"

i=0; while [ "$(status_health)" = starting ] || [ "$(status_health)" = unhealthy ]; do [ $i -ge 30 ] && break; sleep 2; i=$((i+1)); done
cek=$(docker inspect -f '{{if .Config.Healthcheck}}{{join .Config.Healthcheck.Test " "}}{{end}}' "$(docker compose ps -q app)" | grep -o 'health/readiness' | head -n1)
echo "compose  healthcheck=${cek:-bukan-readiness} status=$(status_health)"

J=jejak-$$
a=$(curl -s -o /dev/null -D - -m 30 -H 'Content-Type: application/json' -H "X-Trace-Id: $J" -d "$(badan qris 10)" $U/pesanan | tr -d '\r' | awk -F': ' 'tolower($1)=="x-trace-id"{print $2}')
kirim "$J-gagal" qris 13 >/dev/null
jahat=$(curl -s -o /dev/null -D - -m 30 -H 'Content-Type: application/json' -H 'X-Trace-Id: x y; INFO palsu' -d "$(badan qris 10)" $U/pesanan | tr -d '\r' | awk -F': ' 'tolower($1)=="x-trace-id"{print $2}')
case "$jahat" in ""|*' '*) ganti=tidak ;; *) ganti=ya ;; esac
sleep 1
log=$(docker compose logs app --no-log-prefix 2>/dev/null)
echo "trace    header-balik=$([ "$a" = "$J" ] && echo ya || echo tidak) log-sukses=$(echo "$log" | grep -F "\"traceId\":\"$J\"" | wc -l | tr -d ' ') id-jahat-diganti=$ganti"
err=$(echo "$log" | grep '"level":"ERROR"')
echo "error    tanpa-traceId=$(echo "$err" | grep . | grep -vc '"traceId":') dengan-traceId=$(echo "$err" | grep -cF "\"traceId\":\"$J-gagal\"")"
echo "log      json=$(echo "$log" | tail -n1 | grep -q '^{.*}$' && echo ya || echo tidak) rahasia=$(echo "$log" | grep -cE '4111111111111111|budi@contoh\.id')"

d0=$(hitung pesanan.dibuat); t0=$(hitung pesanan.proses)
for m in qris kartu transfer; do kirim uji-$m $m 10 >/dev/null; done
tag=$(curl -s $U/actuator/metrics/pesanan.dibuat | grep -o '"tag":"[^"]*"' | cut -d'"' -f4 | sort | paste -sd, -)
echo "metrik   dibuat=+$(($(hitung pesanan.dibuat) - d0)) tag=${tag:-kosong} timer=+$(($(hitung pesanan.proses) - t0))"

# deploy ulang saat satu request masih diproses
kirim uji-deploy qris 10 '?jeda=4000' > deploy.kode &
sleep 1
docker compose up -d --force-recreate --no-deps app >/dev/null 2>&1
wait
echo "deploy   status=$(cat deploy.kode)"
rm -f deploy.kode
tunggu
