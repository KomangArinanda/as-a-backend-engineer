#!/usr/bin/env bash
# Periksa satu package modul. Pakai: lint.sh modules/<id>-<slug>
d="${1:?pakai: lint.sh <folder modul>}"
fail=0
f() { echo "FAIL  $1"; fail=1; }
w() { echo "WARN  $1"; }
for x in index lab break-it review debrief; do [ -f "$d/$x.md" ] || f "berkas wajib hilang: $x.md"; done
grep -qE '^summary: *[^ ]' "$d/index.md" 2>/dev/null || f "index.md: frontmatter 'summary' kosong atau tidak ada"
grep -qE '^env: *(any|vps)( |$)' "$d/index.md" 2>/dev/null || f "index.md: frontmatter 'env' harus any atau vps"
ks=$(ls "$d"/k*.md 2>/dev/null)
[ -z "$ks" ] && f "tidak ada berkas konsep k*.md"
[ "$(echo "$ks" | grep -c .)" -gt 10 ] && f "lebih dari 10 konsep, pecah modul"
need() { # berkas pola label
  grep -qi -- "$3" "$1" 2>/dev/null || f "$1: bagian '$2' tidak ada"; }
for k in $ks; do
  for p in "Inti" "Mekanisme" "Analogi" "Salah kaprah" "Pertanyaan varian" "Kriteria tuntas" "Prediksi" "Perintah" "Hasil diharapkan"; do
    need "$k" "$p" "\*\*$p"
  done
done
# halaman materi HTML per konsep + cap
for k in $ks; do
  b=$(basename "$k" .md); pg="$d/pages/$b.html"
  if [ ! -f "$pg" ]; then f "halaman materi hilang: pages/$b.html (jalankan skill build-lesson)"; continue; fi
  sha=$(grep -o 'name="source-sha" content="[0-9a-f]*"' "$pg" | sed 's/.*content="//;s/"//')
  [ -z "$sha" ] && { f "$pg: cap (source-sha) tidak ada"; continue; }
  cur=$(git hash-object "$k" 2>/dev/null | cut -c1-10)
  [ -n "$cur" ] && [ "$cur" != "$sha" ] && w "halaman usang: pages/$b.html (sumber $b.md berubah sejak dibuat)"
done
[ -f "$d/break-it.md" ] && { need "$d/break-it.md" "Sabotase" "Sabotase"; need "$d/break-it.md" "Pemulihan lab" "Pemulihan lab"; }
[ -f "$d/debrief.md" ] && { need "$d/debrief.md" "Pertanyaan transfer" "Pertanyaan transfer"; need "$d/debrief.md" "Kriteria tuntas" "Kriteria tuntas"; }
# versi tool tidak boleh ada di modul (rujuk README)
hits=$(grep -rnEi '(java|jdk|postgres(ql)?|redis|docker|spring boot|ubuntu)[ -]?v?[0-9]+(\.[0-9]+)*' "$d" --include=*.md 2>/dev/null | grep -v "templates/")
[ -n "$hits" ] && { echo "$hits" | sed 's/^/FAIL  versi tool di modul: /'; fail=1; }
# batas baris
for m in "$d"/*.md; do n=$(wc -l < "$m"); [ "$n" -gt 200 ] && f "$m: $n baris (maks 200)"; done
# TODO
echo "WARN  TODO(verify): $(grep -rc 'TODO(verify)' "$d" | awk -F: '{s+=$2} END{print s+0}')"
echo "WARN  TODO(mentor): $(grep -rc 'TODO(mentor)' "$d" | awk -F: '{s+=$2} END{print s+0}')"
[ "$fail" -eq 0 ] && echo "ok    struktur modul lengkap"
exit "$fail"
