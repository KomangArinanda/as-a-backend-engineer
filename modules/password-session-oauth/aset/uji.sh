#!/usr/bin/env bash
# Pemeriksa per tahap. Jalankan dari folder proyek, aplikasi harus menyala: bash $A/uji.sh <0-4>
# Membuat akun uji sendiri, sehingga boleh diulang.
T=${1:?pakai: bash \$A/uji.sh <nomor tahap 0 sampai 4>}
[ -f compose.yaml ] || { echo "jalankan dari folder proyek lab"; exit 2; }
URL=http://127.0.0.1:8650
J='Content-Type: application/json'
GAGAL=0
TMP=$(mktemp -d)
trap 'rm -f "$TMP"/*; rmdir "$TMP"' EXIT
pm() { docker compose exec -T db psql -U idp -d akun -tAqc "$1" < /dev/null 2>&1; }
cek() { # nama harapan hasil
  if [ "$2" = "$3" ]; then echo "lulus  $1"; else echo "gagal  $1 (harapan: $2, hasil: ${3:-kosong})"; GAGAL=1; fi
}
kirim() { # metode path json file-cookie -> $BODY, $KODE, header di $TMP/h
  local arg=(-s -m 20 -X "$1" -D "$TMP/h" -w '\n%{http_code}')
  [ -n "$3" ] && arg+=(-H "$J" -d "$3")
  [ -n "$4" ] && arg+=(-b "$TMP/$4" -c "$TMP/$4")
  local out; out=$(curl "${arg[@]}" "$URL$2")
  KODE=${out##*$'\n'}; BODY=${out%$'\n'*}
}
nilai() { awk '$6=="SESSION_ID"{print $7}' "$TMP/$1" 2>/dev/null; } # isi cookie di file
dengan() { curl -s -m 20 -o /dev/null -w '%{http_code}' -H "Cookie: SESSION_ID=$1" "$URL/api/saya"; }

U=uji$(date +%s)$RANDOM
PW="Rahasia-$U"
akun() { echo "{\"email\":\"$1@contoh.test\",\"password\":\"$PW\"}"; }

kirim GET /api/saya
case $KODE in 401|501) ;; *) echo "aplikasi belum menjawab dengan benar (status $KODE); jalankan: nyala"; exit 2;; esac

t0() {
  cek "tabel akun ada" akun "$(pm "SELECT to_regclass('akun')")"
}

t1() {
  kirim POST /api/daftar "$(akun $U-a)"
  cek "daftar menjawab 201" 201 "$KODE"
  cek "jawaban tidak memuat password atau hash" 0 "$(echo "$BODY" | grep -cE "$PW|password|[\$]2[aby]")"
  kirim POST /api/daftar "$(akun $U-b)"
  cek "isi kolom berbentuk hash BCrypt" 2 "$(pm "SELECT count(*) FROM akun WHERE email LIKE '$U-%' AND password_hash ~ '^[\$]2[aby][\$][0-9]{2}[\$].{53}\$'")"
  cek "password sama, hash berbeda" 2 "$(pm "SELECT count(DISTINCT password_hash) FROM akun WHERE email LIKE '$U-%'")"
  kirim POST /api/daftar "$(akun $U-a)"
  cek "email yang sama: 409" 409 "$KODE"
  kirim POST /api/daftar "{\"email\":\"$U-c@contoh.test\",\"password\":\"pendek\"}"
  cek "password terlalu pendek: 400" 400 "$KODE"
  cek "password tidak ada di log" 0 "$(grep -c "$PW" app.log)"
}

t2() {
  kirim POST /api/daftar "$(akun $U-l)"
  kirim POST /api/login "$(akun $U-l)"
  cek "login benar: 200" 200 "$KODE"
  kirim POST /api/login "{\"email\":\"$U-l@contoh.test\",\"password\":\"salah-sekali\"}"
  cek "password salah: 401" 401 "$KODE"; local a=$BODY
  kirim POST /api/login "{\"email\":\"$U-tidakada@contoh.test\",\"password\":\"salah-sekali\"}"
  cek "email tidak dikenal: 401" 401 "$KODE"
  cek "pesan gagal tidak membedakan keduanya" "$a" "$BODY"
  cek "password tidak ada di log" 0 "$(grep -c "$PW" app.log)"
}

t3() {
  kirim POST /api/daftar "$(akun $U-s)"
  kirim GET /api/saya
  cek "tanpa login: 401" 401 "$KODE"
  cek "request tanpa login tidak diberi cookie" 0 "$(grep -ci '^set-cookie' "$TMP/h")"
  kirim POST /api/login "$(akun $U-s)" s.cookie
  cek "cookie bertanda HttpOnly" 1 "$(grep -i '^set-cookie: SESSION_ID' "$TMP/h" | grep -ci httponly)"
  local lama; lama=$(nilai s.cookie)
  kirim GET /api/saya "" s.cookie
  cek "sesudah login: 200" 200 "$KODE"
  cek "email yang benar" 1 "$(echo "$BODY" | grep -c "$U-s@contoh.test")"
  kirim POST /api/login "$(akun $U-s)" s.cookie
  local baru; baru=$(nilai s.cookie)
  cek "login ulang memberi session ID baru" ya "$([ -n "$baru" ] && [ "$baru" != "$lama" ] && echo ya || echo tidak)"
  cek "session ID lama tidak berlaku lagi" 401 "$(dengan "${lama:-kosong}")"
}

t4() {
  kirim POST /api/daftar "$(akun $U-k)"
  kirim POST /api/login "$(akun $U-k)" k.cookie
  local sid; sid=$(nilai k.cookie)
  cek "sebelum logout: 200" 200 "$(dengan "${sid:-kosong}")"
  kirim POST /api/logout "" k.cookie
  cek "logout menjawab 204" 204 "$KODE"
  cek "salinan cookie lama ditolak" 401 "$(dengan "${sid:-kosong}")"
  kirim POST /api/logout
  cek "logout tanpa session: tetap 204" 204 "$KODE"
}

case $T in
0) t0 ;;
[1-4]) i=1; while [ $i -le $T ]; do t$i; i=$((i+1)); done ;;
*) echo "tahap tidak dikenal"; exit 2 ;;
esac
if [ $GAGAL = 0 ]; then echo "TAHAP $T LULUS"; else echo "TAHAP $T BELUM LULUS"; exit 1; fi
