#!/usr/bin/env sh
# pakai: sh uji.sh <PID aplikasi>   (jalankan di folder proyek, app.log milik aplikasi itu)
# Uji terakhir mengirim SIGTERM ke PID tersebut.
APP=$1
[ -n "$APP" ] && kill -0 "$APP" 2>/dev/null || { echo "PID aplikasi kosong atau mati"; exit 1; }
U=localhost:${APP_PORT:-58620}
kirim() { curl -s -o /dev/null -m 60 -w "$1" -X POST -H "X-Trace-Id: $2" "$U$3"; }
lambat() { awk -v t="$1" 'BEGIN { print (t < 0.3) ? "ya" : "tidak" }'; }

kirim '' hangat '/pesanan?id=900'; sleep 1
set -- $(kirim '%{http_code} %{time_total}' uji-cepat '/pesanan?id=1')
echo "cepat    status=$1 cepat=$(lambat "$2")"
sleep 1

kirim '' uji-jejak '/pesanan?id=2'; sleep 1.5
baris=$(grep -E 'terkirim id=2$' app.log)
echo "worker   thread-notif=$(echo "$baris" | grep -cE '\[ *notif-[0-9]+\]') traceId=$(echo "$baris" | grep -c 'traceId=uji-jejak')"

kode=$(kirim '%{http_code}' uji-gagal '/pesanan?id=13'); sleep 1.5
echo "gagal    status=$kode log-error=$(grep 'traceId=uji-gagal' app.log | grep ERROR | grep -c 'id=13')"

set -- $(kirim '%{http_code} %{time_total}' uji-massal '/pesanan/massal?dari=101&sampai=110')
echo "massal   status=$1 cepat=$(lambat "$2")"
sleep 6

echo "pool     $(curl -s $U/status | grep -o '"notifikasiExecutor":"core=[0-9]* max=[0-9]*' | cut -d'"' -f4)"

banjir() { seq "$1" "$2" | xargs -P 10 -I{} curl -s -o /dev/null -m 60 -w '%{http_code}\n' -X POST -H 'X-Trace-Id: uji-{}' "$U/pesanan?id={}" | grep -c 202; }
# gelombang 1 melebihi pool + antrean (CallerRunsPolicy bekerja)
a=$(banjir 1001 1040); sleep 6
# gelombang 2 pas mengisi pool + antrean, lalu langsung SIGTERM
b=$(banjir 1041 1054)
kill "$APP"
diterima=$((a + b))
i=0
while kill -0 "$APP" 2>/dev/null && [ $i -lt 60 ]; do sleep 1; i=$((i+1)); done
terkirim=$(grep -cE 'terkirim id=10[0-9]{2}$' app.log)
tanpa=$(grep -E '(terkirim|diterima) id=10[0-9]{2}$' app.log | grep -cF 'traceId=]')
echo "shutdown diterima=$diterima terkirim=$terkirim tanpa-traceId=$tanpa"
