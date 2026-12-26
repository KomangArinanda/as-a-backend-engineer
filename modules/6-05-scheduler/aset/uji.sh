#!/usr/bin/env bash
# pakai: bash $A/uji.sh   (di folder proyek, sesudah ./mvnw compile; DB sudah jalan)
# Menyalakan dan mematikan instance sendiri. Data lab di-reset dengan seed.sql.
A=$(cd "$(dirname "$0")" && pwd)
export DB_PASSWORD=${DB_PASSWORD:-$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)}
PIDS=
beres() { [ -n "$PIDS" ] && kill $PIDS 2>/dev/null && wait $PIDS 2>/dev/null; PIDS=; }
trap beres EXIT
q() { docker compose exec -T db psql -v ON_ERROR_STOP=1 -U idp -d idpspring -Atc "$1"; }
reset() { docker compose exec -T db psql -v ON_ERROR_STOP=1 -q -U idp -d idpspring < "$A/seed.sql" || exit 1; }
mulai() { # nama jeda-ms lock-at-most lock-at-least
  java -Xmx192m -cp "target/classes:$(cat cp.txt)" lab.idp.jadwal.JadwalApplication \
    --app.instance="$1" --app.jeda-ms="$2" --app.pembatalan.delay-ms=1000 \
    --app.pembatalan.lock-at-most="$3" --app.pembatalan.lock-at-least="$4" > "uji-$1.log" 2>&1 &
  PID=$!
  PIDS="$PIDS $PID"
}
batal() { q "SELECT count(*) FROM orders WHERE status = 'CANCELLED'"; }
tunggu_selesai() { for i in $(seq 60); do [ "$(batal)" -ge 200 ] && break; sleep 1; done; sleep 3; }
ringkas() {
  q "SELECT format('batal=%s stok-kembali=%s notif=%s ganda=%s',
    (SELECT count(*) FROM orders WHERE status = 'CANCELLED'),
    (SELECT stock - 1000 FROM products WHERE id = 1),
    (SELECT count(*) FROM notifications WHERE kind = 'batal'),
    (SELECT count(*) - count(DISTINCT order_id) FROM notifications WHERE kind = 'batal'))"
}

reset; mulai a 20 30s 1s; mulai b 20 30s 1s
for i in $(seq 100); do [ "$(batal)" -gt 0 ] && break; sleep 0.3; done
kunci=$(q "SELECT CASE WHEN count(*) = 1 THEN 'ya' ELSE 'tidak' END FROM shedlock
  WHERE name = 'batalkanOrderKedaluwarsa' AND lock_until > timezone('utc', now())")
tunggu_selesai; beres
echo "dua      $(ringkas)"
echo "lain     $(q "SELECT format('belum-kedaluwarsa=%s paid=%s',
  count(*) FILTER (WHERE status = 'NEW' AND expires_at > now()), count(*) FILTER (WHERE status = 'PAID')) FROM orders")"
echo "kunci    dipegang-saat-job=$kunci"

# kunci sengaja habis di tengah job: dua instance benar-benar jalan bersamaan
reset; mulai a 30 1s 0s; mulai b 30 1s 0s; tunggu_selesai; sleep 8; beres
echo "tumpang  $(ringkas) pelaku=$(q "SELECT count(DISTINCT instance) FROM notifications WHERE kind = 'batal'")"

# instance dibunuh di tengah job, lalu instance lain melanjutkan
reset; mulai a 30 10s 1s
for i in $(seq 80); do [ "$(batal)" -ge 40 ] && break; sleep 0.3; done
kill -9 "$PID"; wait "$PID" 2>/dev/null; PIDS=
sleep 1
n=$(batal)
sebagian=tidak; [ "$n" -gt 0 ] && [ "$n" -lt 200 ] && sebagian=ya
cocok=$(q "SELECT CASE WHEN (SELECT stock - 1000 FROM products WHERE id = 1) = $n
  AND (SELECT count(*) FROM notifications WHERE kind = 'batal') = $n THEN 'ya' ELSE 'tidak' END")
echo "mati     sebagian=$sebagian konsisten=$cocok"
mulai b 0 10s 1s; tunggu_selesai; beres
echo "pulih    $(ringkas)"
mulai a 0 10s 1s; sleep 8; beres
echo "ulang    $(ringkas)"
