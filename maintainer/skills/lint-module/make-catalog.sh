#!/usr/bin/env bash
# Bangun modules/index.md (katalog) dari frontmatter modules/*/index.md.
# Dijalankan dari mana saja. Hasilnya dibaca skill `start` untuk menu pilih modul.
root="$(cd "$(dirname "$0")/../../.." && pwd)"
out="$root/modules/index.md"
fm() { awk -v k="$2" 'BEGIN{n=0} /^---$/{n++; next} n==1 && index($0,k":")==1 {sub("^"k":[ ]*",""); sub("[ ]+#.*$",""); print; exit}' "$1"; }
{
  echo "# Katalog Modul"
  echo
  echo "Dibuat otomatis oleh \`maintainer/skills/lint-module/make-catalog.sh\`. Jangan diedit tangan."
  echo
  echo "| id | judul | track | level | env | durasi | prasyarat | status | ringkasan |"
  echo "|---|---|---|---|---|---|---|---|---|"
  for d in "$root"/modules/*/; do
    f="${d}index.md"; [ -f "$f" ] || continue
    printf '| %s | %s | %s | %s | %s | %s | %s | %s | %s |\n' \
      "$(fm "$f" id)" "$(fm "$f" title)" "$(fm "$f" track)" "$(fm "$f" level)" "$(fm "$f" env)" \
      "$(fm "$f" est_time)" "$(fm "$f" prereqs)" "$(fm "$f" status)" "$(fm "$f" summary)"
  done
} > "$out"
echo "ok    $out ($(($(wc -l < "$out") - 6)) modul)"
