#!/bin/sh
# Kasus yang HARUS ditolak. Jalankan dari folder proyek: sh $A/uji.sh
# Berkas contoh dibuat di folder contoh/. Bawaan: localhost:58610.
U="http://localhost:${APP_PORT:-58610}/api/v1/files"
mkdir -p contoh
printf '\211PNG\r\n\032\n\000\000\000\015IHDR' > contoh/kecil.png
printf '<!doctype html>\n<script>alert(1)</script>\n' > contoh/halaman.html
printf '#!/bin/sh\necho halo\n' > contoh/skrip.sh
printf 'catatan biasa\n' > contoh/catatan.txt
: > contoh/kosong.png
{ cat contoh/kecil.png; head -c 2500000 /dev/zero; } > contoh/besar.png
PANJANG=$(printf 'a%.0s' $(seq 120)).png

cek() {
  label=$1; shift
  hasil=$(curl -s -o /dev/null -w '%{http_code} %{content_type}' "$@")
  case $hasil in
    *problem+json*) printf '%-18s %s problem+json\n' "$label" "${hasil%% *}" ;;
    *) printf '%-18s %s\n' "$label" "${hasil%% *}" ;;
  esac
}

cek mime-palsu     -F 'file=@contoh/halaman.html;type=image/png;filename=foto.png' "$U"
cek skrip          -F 'file=@contoh/skrip.sh;filename=skrip.png' "$U"
cek teks-jadi-png  -F 'file=@contoh/catatan.txt;filename=catatan.png' "$U"
cek kosong         -F 'file=@contoh/kosong.png' "$U"
cek terlalu-besar  -F 'file=@contoh/besar.png' "$U"
cek nama-naik      -F 'file=@contoh/kecil.png;filename=../../bocor.png' "$U"
cek nama-backslash -F 'file=@contoh/kecil.png;filename=..\..\bocor.png' "$U"
cek nama-folder    -F 'file=@contoh/kecil.png;filename=a/b.png' "$U"
cek nama-panjang   -F "file=@contoh/kecil.png;filename=$PANJANG" "$U"
cek tanpa-bagian   -F 'lain=@contoh/kecil.png' "$U"
cek bukan-multipart -H 'Content-Type: application/json' -d '{}' "$U"
cek id-ngawur      "$U/bukan-uuid"
cek id-tidak-ada   "$U/00000000-0000-0000-0000-000000000000"
