#!/usr/bin/env bash
# Pemeriksa per tahap. Jalankan dari folder proyek, aplikasi harus menyala: bash $A/uji.sh <0-4>
T=${1:?pakai: bash \$A/uji.sh <nomor tahap 0 sampai 4>}
[ -f compose.yaml ] || { echo "jalankan dari folder proyek lab"; exit 2; }
URL=http://127.0.0.1:8640
GAGAL=0
pm() { docker compose exec -T db psql -U idp -d papan -tAqc "$1" < /dev/null 2>&1; }
cek() { # nama harapan hasil
  if [ "$2" = "$3" ]; then echo "lulus  $1"; else echo "gagal  $1 (harapan: $2, hasil: ${3:-kosong})"; GAGAL=1; fi
}
ambil() { # path -> isi di $BODY, status di $KODE
  local out
  out=$(curl -s -g -m 20 -w '\n%{http_code}' "$URL$1")
  KODE=${out##*$'\n'}; BODY=${out%$'\n'*}
}
ids() { echo "$BODY" | grep -o '"id":[0-9]*' | cut -d: -f2 | paste -sd, -; }
banyak() { echo "$BODY" | grep -o '"id":[0-9]*' | wc -l | tr -d ' '; }
nilai() { echo "$BODY" | grep -oE "\"$1\":(\"[^\"]*\"|[0-9]+|null)" | head -1 | cut -d: -f2- | tr -d '"'; }
sqlids() { pm "SELECT string_agg(id::text, ',') FROM (SELECT id FROM pengumuman $1) x"; }

ambil /api/pengumuman/1
[ "$KODE" = 000 ] && { echo "aplikasi belum menjawab; jalankan: nyala"; exit 2; }
TOTAL=$(pm "SELECT count(*) FROM pengumuman")

t0() {
  ambil /api/pengumuman
  cek "daftar menjawab 200" 200 "$KODE"
  cek "daftar punya field data" 1 "$(echo "$BODY" | grep -c '"data":\[')"
}

t1() {
  local urut="ORDER BY dibuat_pada DESC, id DESC"
  ambil /api/pengumuman
  cek "ukuran bawaan 10" 10 "$(banyak)"
  cek "totalData sama dengan database" "$TOTAL" "$(nilai totalData)"
  cek "totalHalaman" $(( (TOTAL + 9) / 10 )) "$(nilai totalHalaman)"
  ambil "/api/pengumuman?page=1&size=5"
  cek "page=1&size=5 berisi urutan ke-6 sampai 10" "$(sqlids "$urut LIMIT 5 OFFSET 5")" "$(ids)"
  cek "nilai page dan size dikembalikan" "1 5" "$(nilai page) $(nilai size)"
  ambil "/api/pengumuman?size=100000"
  cek "size dibatasi 50" 50 "$(nilai size)"
  ambil "/api/pengumuman?page=999"
  cek "halaman di luar data: 200 dan kosong" "200 0" "$KODE $(banyak)"
  ambil "/api/pengumuman?page=-1"; cek "page negatif: 400" 400 "$KODE"
  ambil "/api/pengumuman?size=0"; cek "size=0: 400" 400 "$KODE"
}

t2() {
  local c="" semua="" i=0 n
  while :; do
    ambil "/api/pengumuman/feed?size=7${c:+&cursor=$c}"
    [ "$KODE" = 200 ] || break
    n=$(ids); [ -n "$n" ] && semua="${semua:+$semua,}$n"
    c=$(nilai berikutnya); i=$((i+1))
    { [ -z "$c" ] || [ "$c" = null ] || [ $i -gt $((TOTAL / 7 + 2)) ]; } && break
  done
  cek "seluruh feed sama urutannya dengan database" "$(sqlids "ORDER BY dibuat_pada DESC, id DESC")" "$semua"
  ambil "/api/pengumuman/feed?size=$TOTAL"
  [ "$TOTAL" -le 50 ] && cek "halaman terakhir: berikutnya null" null "$(nilai berikutnya)"
  ambil "/api/pengumuman/feed?size=100000"
  cek "size feed dibatasi 50" 1 "$([ "$(banyak)" -le 50 ] && [ "$(banyak)" -gt 0 ] && echo 1 || echo 0)"
  ambil "/api/pengumuman/feed?size=0"; cek "size=0: 400" 400 "$KODE"
  ambil "/api/pengumuman/feed?cursor=rusak"; cek "cursor rusak: 400" 400 "$KODE"
}

t3() {
  local n; n=$(pm "SELECT count(*) FROM pengumuman WHERE kategori = 'BEASISWA'")
  ambil "/api/pengumuman?kategori=BEASISWA&size=50"
  cek "filter kategori: totalData" "$n" "$(nilai totalData)"
  cek "filter kategori: isinya" "$(sqlids "WHERE kategori = 'BEASISWA' ORDER BY dibuat_pada DESC, id DESC LIMIT 50")" "$(ids)"
  ambil "/api/pengumuman?urut=terlama&size=6"
  cek "urut=terlama" "$(sqlids "ORDER BY dibuat_pada, id LIMIT 6")" "$(ids)"
  ambil "/api/pengumuman?urut=judul&size=6"
  cek "urut=judul" "$(sqlids "ORDER BY judul, id LIMIT 6")" "$(ids)"
  ambil "/api/pengumuman?kategori=GOSIP"; cek "kategori tidak dikenal: 400" 400 "$KODE"
  ambil "/api/pengumuman?urut=isi"; cek "urut di luar daftar: 400" 400 "$KODE"
}

t4() {
  ambil /v3/api-docs
  cek "dokumen OpenAPI tersedia" 200 "$KODE"
  cek "judul dokumen" "API Papan Pengumuman" "$(nilai title)"
  cek "versi kontrak" "1.0.0" "$(nilai version)"
  cek "penjelasan API terisi" 1 "$(echo "$BODY" | grep -cE '"info":\{[^}]*"description":"[^"]+')"
  cek "lima operasi punya summary" 5 "$(echo "$BODY" | grep -o '"summary":"[^"]' | wc -l | tr -d ' ')"
  cek "openapi.json tersimpan di proyek" 1 "$(grep -c '"/api/pengumuman/feed"' openapi.json 2>/dev/null)"
  echo "-- uji ulang tahap sebelumnya"
  t1; t2; t3
}

case $T in [0-4]) t$T ;; *) echo "tahap 0 sampai 4"; exit 2 ;; esac
if [ $GAGAL = 0 ]; then echo "TAHAP $T LULUS"; else echo "TAHAP $T BELUM LULUS"; exit 1; fi
