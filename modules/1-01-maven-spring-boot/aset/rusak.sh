#!/usr/bin/env bash
# Break-it 1-01. Mentee: jangan dibuka dulu, isinya membocorkan jawaban.
# Pakai: bash rusak.sh 1|2|pulih
set -euo pipefail
proj="${PROJ:-$HOME/labs/catalog-service}"
cad="$HOME/labs/.cadangan-breakit/1-01"
gagal() { echo "GAGAL: $*" >&2; exit 1; }
[ -f "$proj/pom.xml" ] || gagal "tidak ada $proj/pom.xml"

case "${1:-}" in
  pulih)
    [ -f "$cad/pom.xml" ] || gagal "tidak ada cadangan, tidak ada yang dipulihkan"
    cat "$cad/pom.xml" > "$proj/pom.xml"
    rm "$cad/pom.xml"
    echo "Lab dipulihkan. Buktikan dengan build ulang."
    exit 0 ;;
  1) p='cyM8amF2YS52ZXJzaW9uPlswLTldKjwvamF2YS52ZXJzaW9uPiM8amF2YS52ZXJzaW9uPjk5PC9qYXZhLnZlcnNpb24+Iw==' ;;
  2) p='cyM8L2RlcGVuZGVuY2llcz4jPGRlcGVuZGVuY3k+PGdyb3VwSWQ+b3JnLmFwYWNoZS5jb21tb25zPC9ncm91cElkPjxhcnRpZmFjdElkPmNvbW1vbnMtbGFuZzM8L2FydGlmYWN0SWQ+PHZlcnNpb24+OTkuOTkuOTk8L3ZlcnNpb24+PC9kZXBlbmRlbmN5PjwvZGVwZW5kZW5jaWVzPiM=' ;;
  *) gagal "pakai: bash rusak.sh 1|2|pulih" ;;
esac
[ ! -f "$cad/pom.xml" ] || gagal "lab masih rusak, jalankan: bash rusak.sh pulih"
mkdir -p "$cad"
cp "$proj/pom.xml" "$cad/pom.xml"
sed "$(printf %s "$p" | base64 --decode)" "$cad/pom.xml" > "$proj/pom.xml"
if cmp -s "$cad/pom.xml" "$proj/pom.xml"; then
  rm "$cad/pom.xml"
  gagal "pom.xml tidak berubah, bentuknya tidak seperti yang diharapkan"
fi
echo "Sudah. Sekarang build seperti biasa: cd $proj && ./mvnw clean package"
