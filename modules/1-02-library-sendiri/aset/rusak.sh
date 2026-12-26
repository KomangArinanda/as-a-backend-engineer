#!/usr/bin/env bash
# Break-it 1-02. Mentee: jangan dibuka dulu, isinya membocorkan jawaban.
# Pakai: bash rusak.sh 1|2|pulih
set -euo pipefail
proj="${PROJ:-$HOME/labs/catalog-service}"
m2="${M2_REPO:-$HOME/.m2/repository}"
cad="$HOME/labs/.cadangan-breakit/1-02"
gagal() { echo "GAGAL: $*" >&2; exit 1; }
selesai() { echo "Sudah. Sekarang build seperti biasa: cd $proj && ./mvnw clean package"; }
rusak() { [ -f "$cad/pom.xml" ] || [ -d "$cad/a" ]; }
[ -f "$proj/pom.xml" ] || gagal "tidak ada $proj/pom.xml"

case "${1:-}" in
  pulih)
    rusak || gagal "tidak ada cadangan, tidak ada yang dipulihkan"
    if [ -f "$cad/pom.xml" ]; then
      cat "$cad/pom.xml" > "$proj/pom.xml"
      rm "$cad/pom.xml"
    fi
    if [ -d "$cad/a" ]; then
      # build yang gagal membuat folder baru; singkirkan dulu agar tidak bersarang
      if [ -e "$m2/id/lab" ]; then mv "$m2/id/lab" "$cad/sisa-$(date +%s)"; fi
      mv "$cad/a" "$m2/id/lab"
    fi
    echo "Lab dipulihkan. Buktikan dengan build ulang." ;;
  1)
    rusak && gagal "lab masih rusak, jalankan: bash rusak.sh pulih"
    mkdir -p "$cad"
    cp "$proj/pom.xml" "$cad/pom.xml"
    p='LzxhcnRpZmFjdElkPmdyZWV0aW5nLWxpYjxcL2FydGlmYWN0SWQ+LyxcIzwvZGVwZW5kZW5jeT4jIHMjPHZlcnNpb24+MS4xLjA8L3ZlcnNpb24+Izx2ZXJzaW9uPjEuMi4wPC92ZXJzaW9uPiM='
    sed "$(printf %s "$p" | base64 --decode)" "$cad/pom.xml" > "$proj/pom.xml"
    if cmp -s "$cad/pom.xml" "$proj/pom.xml"; then
      rm "$cad/pom.xml"
      gagal "pom.xml tidak berubah; konsumen harus sudah memakai hasil tugas mandiri"
    fi
    selesai ;;
  2)
    rusak && gagal "lab masih rusak, jalankan: bash rusak.sh pulih"
    [ -d "$m2/id/lab" ] || gagal "prasyarat belum ada, selesaikan tugas mandiri dulu"
    mkdir -p "$cad"
    mv "$m2/id/lab" "$cad/a"
    selesai ;;
  *) gagal "pakai: bash rusak.sh 1|2|pulih" ;;
esac
