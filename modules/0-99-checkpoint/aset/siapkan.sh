#!/bin/sh
# Menyiapkan (atau merapikan) lab checkpoint. Jalankan dari ~/labs/dasar/0-99:
#   sh <path>/siapkan.sh             menyiapkan
#   sh <path>/siapkan.sh bersihkan   mematikan server latihan dan menyisihkan lab
# Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-99) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-99"; exit 1 ;;
esac
ASET=$(cd "$(dirname "$0")" && pwd)
LAB=$PWD
PORT=58995

if [ "$1" = bersihkan ]; then
  if [ -f .bahan/lama.pid ]; then
    pid=$(cat .bahan/lama.pid)
    # hanya matikan process yang benar-benar server latihan buatan skrip ini
    case "$(ps -p "$pid" -o args= 2>/dev/null)" in
      *"PapanLama $PORT") kill "$pid" && echo "Server latihan (PID $pid) dimatikan." ;;
    esac
  fi
  tujuan="selesai-$(date +%s)-$$"
  mkdir "$tujuan" || exit 1
  for x in .bahan gudang.git papan breakit periksa; do
    [ -e "$x" ] && mv "$x" "$tujuan/"
  done
  echo "Lab disisihkan ke $tujuan."
  exit 0
fi

for alat in git javac java curl; do
  command -v "$alat" >/dev/null || { echo "Berhenti: $alat belum ada. Lihat modul 0-02, 0-04, atau 0-05."; exit 1; }
done
if [ -e gudang.git ] || [ -e .bahan ] || [ -e papan ]; then
  echo "Berhenti: lab sudah pernah disiapkan. Untuk mengulang: sh <path>/siapkan.sh bersihkan"; exit 1
fi
curl -s -o /dev/null --max-time 3 "http://127.0.0.1:$PORT/"
[ $? -eq 7 ] || { echo "Berhenti: port $PORT sudah dipakai. Matikan server Anda lalu ulangi."; exit 1; }

mkdir -p .bahan/lama .bahan/stub || exit 1
javac -J-Xmx128m -d .bahan/lama "$ASET/PapanLama.java" || exit 1
printf '%s\n' 'public class Papan {' '    public static void main(String[] args) {' \
  '        System.out.println("versi percobaan");' '    }' '}' > .bahan/stub/Papan.java
javac -J-Xmx128m -d .bahan/stub .bahan/stub/Papan.java || exit 1

g() { git -C "$LAB/.bahan/kirim" -c user.name=Rizki -c user.email=rizki@example.com -c commit.gpgsign=false -c core.hooksPath=/dev/null "$@"; }
git init -q --bare -b main gudang.git || exit 1
git init -q -b main .bahan/kirim || exit 1
mkdir .bahan/kirim/data .bahan/kirim/arsip || exit 1
cp "$ASET/awal/jalankan.sh" "$ASET/awal/BACA-SAYA.txt" .bahan/kirim/ || exit 1
cp "$ASET/awal/data/pengumuman.txt" .bahan/kirim/data/ || exit 1
cp .bahan/stub/Papan.class .bahan/kirim/ || exit 1
chmod 644 .bahan/kirim/jalankan.sh
g add -A && g commit -q -m "Versi awal: skrip, aturan, dan data" || exit 1
cp "$ASET/awal/Papan.java" .bahan/kirim/ || exit 1
g add -A && g commit -q -m "Tambah server papan pengumuman" || exit 1
g mv data/pengumuman.txt arsip/pengumuman.txt && g commit -q -m "Rapikan folder" || exit 1
g push -q "$LAB/gudang.git" main || exit 1

(cd .bahan/lama && { nohup java -Xmx128m PapanLama "$PORT" > lama.log 2>&1 < /dev/null & echo $! > ../lama.pid; })
i=0
until grep -q menyala .bahan/lama/lama.log 2>/dev/null; do
  i=$((i + 1))
  [ "$i" -gt 30 ] && { echo "Gagal menyiapkan. Jalankan: sh <path>/siapkan.sh bersihkan"; exit 1; }
  sleep 1
done
echo "Lab siap. Repository kiriman ada di $LAB/gudang.git"
