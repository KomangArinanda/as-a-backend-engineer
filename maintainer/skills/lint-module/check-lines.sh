#!/usr/bin/env bash
# Gagal bila ada .md > 200 baris. Pakai: check-lines.sh [folder] (default: root repo)
root="${1:-$(cd "$(dirname "$0")/../../.." && pwd)}"
bad=0
while IFS= read -r f; do
  n=$(wc -l < "$f")
  if [ "$n" -gt 200 ]; then echo "FAIL  $f: $n baris (maks 200)"; bad=1; fi
done < <(find "$root" -name '*.md' -not -path '*/.git/*' -not -path '*/node_modules/*')
[ "$bad" -eq 0 ] && echo "ok    semua .md <= 200 baris"
exit "$bad"
