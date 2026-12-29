#!/usr/bin/env bash
# Uji janji lab 10-99. Jalankan dari folder proyek: bash $A/uji.sh
# Mencetak satu baris per janji. Tiap percobaan membuat kelas uji baru di database lab.
[ -f compose.yaml ] && [ -f Beban.java ] || { echo "jalankan dari folder proyek lab"; exit 1; }
URL=http://127.0.0.1:59090
pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -tAqc "$1" < /dev/null; }
hasil() { if [ "$2" = 0 ]; then echo "$1 lulus"; else echo "$1 gagal"; fi; }
ambil() { curl -s -m 30 -o /dev/null -w '%{http_code}' -X POST -H "X-Mahasiswa: $1" "$URL/api/krs?kelas=$2"; }
beban() { java -Xmx128m Beban.java "$@"; }
angka() { echo "$1" | grep -o "$2=[0-9]*" | head -1 | cut -d= -f2; }
curl -sf -m 10 -o /dev/null $URL/api/kelas || { echo "aplikasi belum menjawab; jalankan: nyala"; exit 1; }

d=$((1000000 + $(date +%s) % 1000000 * 100 + RANDOM % 50))
pm "INSERT INTO kelas (id, nama, kuota) VALUES ($d, 'uji-a', 5), ($((d+1)), 'uji-b', 10)" || exit 1
pm "INSERT INTO kelas (id, nama, kuota) SELECT g, 'uji-beban', 25 FROM generate_series($((d+10)), $((d+29))) g" || exit 1

out=$(beban 40 40 $d 1); echo "   (rebutan 5 kursi: $(echo "$out" | head -1))"
n=$(pm "SELECT count(*) FROM pendaftaran WHERE kelas_id = $d")
[ "$n" = 5 ] && [ "$(angka "$out" kode200)" = 5 ]; hasil J1 $?

out=$(beban 20 20 $((d+1)) 1 kembar); echo "   (tombol ditekan 20 kali: $(echo "$out" | head -1))"
n=$(pm "SELECT count(*) FROM pendaftaran WHERE kelas_id = $((d+1))")
[ "$n" = 1 ]; hasil J2 $?
[ "$(angka "$out" kode200)" = 20 ]; hasil J4 $?

p=$(ambil "uji-$d" $d); t=$(ambil "uji-$d" 999999999)
echo "   (kelas penuh: $p; kelas tidak ada: $t)"
[ "$p" = 409 ] && [ "$t" = 404 ]; hasil J5 $?

beban 200 20 $((d+10)) 20 > /dev/null   # pemanasan
out=$(beban 600 40 $((d+10)) 20); echo "$out" | sed 's/^/   (beban) /'
[ "$(angka "$out" lain)" = 0 ] && [ "$(angka "$out" p95)" -lt 1000 ]; hasil J6 $?

n=$(pm "SELECT count(*) FROM kelas k WHERE k.id BETWEEN $d AND $((d+29)) AND (k.terisi <> (SELECT count(*) FROM pendaftaran p WHERE p.kelas_id = k.id) OR k.terisi > k.kuota)")
m=$(pm "SELECT count(*) FROM pendaftaran WHERE kelas_id BETWEEN $d AND $((d+29))")
echo "   (kelas uji yang angkanya salah: $n; pendaftaran uji: $m)"
[ "$n" = 0 ] && [ "$m" -gt 0 ]; hasil J3 $?
