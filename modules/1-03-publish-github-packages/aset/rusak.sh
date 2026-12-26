#!/usr/bin/env bash
# Break-it 1-03. Mentee: jangan dibuka dulu, isinya membocorkan jawaban.
# Pakai: bash rusak.sh 1|2|pulih
set -euo pipefail
lib="${LIB:-$HOME/labs/greeting-lib}"
cad="$HOME/labs/.cadangan-breakit/1-03"
gagal() { echo "GAGAL: $*" >&2; exit 1; }
[ -f "$lib/pom.xml" ] || gagal "tidak ada $lib/pom.xml"
# latihan lokal memakai settings terpisah; GitHub memakai settings bawaan
if grep -q '<url>http://localhost' "$lib/pom.xml"; then
  set_file="$HOME/labs/settings-latihan.xml"
  opsi=" -s $set_file"
else
  set_file="$HOME/.m2/settings.xml"
  opsi=""
fi

ubah() { # berkas, nama cadangan, program sed (base64)
  [ -f "$1" ] || gagal "tidak ada $1, selesaikan latihan dulu"
  { [ ! -f "$cad/pom.xml" ] && [ ! -f "$cad/settings.xml" ]; } || gagal "lab masih rusak, jalankan: bash rusak.sh pulih"
  mkdir -p "$cad"
  chmod 700 "$cad"
  cp -p "$1" "$cad/$2"
  sed "$(printf %s "$3" | base64 --decode)" "$cad/$2" > "$1"
  if cmp -s "$cad/$2" "$1"; then
    rm "$cad/$2"
    gagal "berkas tidak berubah, bentuknya tidak seperti yang diharapkan"
  fi
  echo "Sudah. Sekarang coba terbitkan: cd $lib && ./mvnw -q$opsi deploy"
}

case "${1:-}" in
  pulih)
    ada=0
    if [ -f "$cad/pom.xml" ]; then cat "$cad/pom.xml" > "$lib/pom.xml"; rm "$cad/pom.xml"; ada=1; fi
    if [ -f "$cad/settings.xml" ]; then cat "$cad/settings.xml" > "$set_file"; rm "$cad/settings.xml"; ada=1; fi
    [ "$ada" = 1 ] || gagal "tidak ada cadangan, tidak ada yang dipulihkan"
    echo "Lab dipulihkan." ;;
  1) ubah "$lib/pom.xml" pom.xml 'LzxkaXN0cmlidXRpb25NYW5hZ2VtZW50Pi8sLzxcL2Rpc3RyaWJ1dGlvbk1hbmFnZW1lbnQ+LyBzIzxpZD5bXjxdKjwvaWQ+IzxpZD5ndWRhbmc8L2lkPiM=' ;;
  2) ubah "$set_file" settings.xml 'cyNcKFwke2VudlwuW0EtWl9dKlRPS0VOXCl9I1wxX0NJfSM=' ;;
  *) gagal "pakai: bash rusak.sh 1|2|pulih" ;;
esac
