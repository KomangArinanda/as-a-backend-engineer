#!/bin/sh
# Memeriksa hasil: clone baru dari gudang, lalu dijalankan. Jalankan dari ~/labs/dasar/0-99
# sesudah server Anda dimatikan: sh <path>/periksa.sh
case "$PWD" in
  */labs/dasar/0-99) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-99"; exit 1 ;;
esac
PORT=58995
URL="http://127.0.0.1:$PORT"
curl -s -o /dev/null --max-time 3 "$URL/"
[ $? -eq 7 ] || { echo "Berhenti: port $PORT masih dipakai. Matikan server Anda (Ctrl+C) lalu ulangi."; exit 1; }
gagal=0
cek() { # cek <nama> <status>
  if [ "$2" -eq 0 ]; then echo "ok     $1"; else echo "GAGAL  $1"; gagal=1; fi
}
mkdir -p periksa || exit 1
D="periksa/$(date +%s)-$$"
git clone -q gudang.git "$D" || exit 1
cd "$D" || exit 1
[ -x jalankan.sh ]; cek izin-jalankan $?
[ -z "$(git ls-files '*.class')" ]; cek class-tidak-dicatat $?
[ -f data/pengumuman.txt ]; cek data-di-tempatnya $?
grep -q 'ruang B204' data/pengumuman.txt 2>/dev/null && grep -q 'tanggal 20' data/pengumuman.txt; cek data-tidak-dibuang $?
./jalankan.sh > ../server.log 2>&1 < /dev/null &
srv=$!
i=0
while [ "$i" -lt 30 ]; do
  grep -q 'menyala' ../server.log 2>/dev/null && break
  kill -0 "$srv" 2>/dev/null || break
  i=$((i + 1)); sleep 1
done
grep -q 'menyala' ../server.log; cek server-menyala $?
[ -z "$(git status --porcelain)" ]; cek status-bersih-sesudah-compile $?
isi=$(curl -s --max-time 3 "$URL/")
[ "$(curl -s -o /dev/null -w '%{http_code}' --max-time 3 "$URL/")" = 200 ]; cek status-200 $?
n=0; kurang=0
if [ -f data/pengumuman.txt ]; then
  while IFS= read -r baris; do
    n=$((n + 1))
    printf '%s\n' "$isi" | grep -qxF "$n. $baris" || kurang=1
  done < data/pengumuman.txt
fi
[ "$n" -ge 4 ] && [ "$kurang" -eq 0 ]; cek semua-pengumuman-tampil $?
[ "$(curl -s -o /dev/null -w '%{http_code}' --max-time 3 "$URL/lain")" = 404 ]; cek alamat-lain-404 $?
# hentikan hanya server yang dinyalakan skrip ini (dan anaknya)
for p in $(ps -A -o pid= -o ppid= | awk -v s="$srv" '$2 == s {print $1}') "$srv"; do
  kill "$p" 2>/dev/null
done
wait "$srv" 2>/dev/null
[ "$gagal" -eq 0 ] && echo "LOLOS" || echo "BELUM LOLOS (log server: periksa/server.log)"
exit "$gagal"
