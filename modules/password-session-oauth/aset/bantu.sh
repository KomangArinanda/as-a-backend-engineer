# Fungsi bantu lab akun. Muat dengan: . $A/bantu.sh
LAB=${LAB:-$HOME/labs/spring/password-session-oauth}
cd "$LAB" || return 1

mati() { # menghentikan hanya aplikasi lab ini
  if [ -f app.pid ]; then
    pid=$(cat app.pid)
    kill "$pid" 2>/dev/null
    while kill -0 "$pid" 2>/dev/null; do sleep 1; done
    rm -f app.pid
  fi
}

nyala() { # bangun ulang lalu jalankan di port 8650
  mati
  MAVEN_OPTS=-Xmx384m ./mvnw -q -DskipTests clean package || { echo "build gagal, baca pesan di atas"; return 1; }
  : > app.log
  java -Xmx192m -jar target/akun-0.0.1-SNAPSHOT.jar > app.log 2>&1 &
  echo $! > app.pid
  i=0
  while [ $i -lt 120 ]; do
    grep -q 'Started ' app.log && { echo "aplikasi siap"; return 0; }
    kill -0 "$(cat app.pid)" 2>/dev/null || break
    sleep 1; i=$((i+1))
  done
  echo "aplikasi GAGAL start; baca: grep -m5 -E 'ERROR|Exception' app.log"
  return 1
}

pm() { docker compose exec -T db psql -U idp -d akun "$@" < /dev/null; }

api() { # api /path [argumen curl]
  path=$1; shift
  curl -s -w '\n%{http_code}\n' "$@" "http://localhost:8650$path"
}
J='Content-Type: application/json'
