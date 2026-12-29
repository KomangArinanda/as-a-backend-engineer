#!/bin/sh
# Sabotase Break-it. Jalankan dari ~/labs/dasar/0-05: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-05) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-05"; exit 1 ;;
esac
ASET=$(cd "$(dirname "$0")" && pwd)
PORT=58105
case "$1" in
  1|2)
    command -v javac >/dev/null || { echo "Berhenti: javac belum ada. Pasang JDK dulu (modul 0-02)."; exit 1; }
    command -v curl >/dev/null || { echo "Berhenti: curl belum ada."; exit 1; }
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    curl -s -o /dev/null --max-time 3 "http://127.0.0.1:$PORT/"
    [ $? -eq 7 ] || { echo "Berhenti: port $PORT sedang dipakai. Matikan server Anda (Ctrl+C) lalu ulangi."; exit 1; }
    mkdir -p "breakit/$1" && cp "$ASET/ServerKampus.java" "breakit/$1/" || exit 1
    if [ "$1" = 1 ]; then
      echo c2VkICdzL0hhbG8gZGFyaSBTZXJ2ZXIgS2FtcHVzIS9IYWxvIGRhcmkgc2VydmVyIGxhbWEuLycgU2VydmVyS2FtcHVzLmphdmEgPiB0ICYmIG12IHQgU2VydmVyS2FtcHVzLmphdmEK | base64 -d > "breakit/1/siap.sh"
      (cd breakit/1 && sh siap.sh && rm siap.sh) || exit 1
    fi
    (cd "breakit/$1" && javac -J-Xmx128m ServerKampus.java) || exit 1
    (cd "breakit/$1" && { nohup java -Xmx128m ServerKampus "$PORT" 127.0.0.1 lab > server.log 2>&1 & echo $! > pid; })
    sleep 3
    if grep -q "Server menyala" "breakit/$1/server.log"; then
      echo "Skenario $1 siap."
    else
      echo "Gagal menyiapkan. Jalankan pulih, lalu coba lagi."; exit 1
    fi ;;
  pulih)
    [ -e breakit ] || { echo "Tidak ada yang perlu dipulihkan."; exit 0; }
    for f in breakit/*/pid; do
      [ -f "$f" ] || continue
      pid=$(cat "$f")
      # hanya matikan proses yang benar-benar server latihan buatan skrip ini
      case "$(ps -p "$pid" -o args= 2>/dev/null)" in
        *"ServerKampus $PORT 127.0.0.1 lab") kill "$pid" && echo "Server latihan (PID $pid) dimatikan." ;;
      esac
    done
    mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan." ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
