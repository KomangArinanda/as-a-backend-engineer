#!/usr/bin/env bash
# Sabotase lab 10-99. Jangan dibaca sebelum selesai menyelidiki.
# Pakai dari folder proyek: bash $A/rusak.sh 1   atau   bash $A/rusak.sh pulih
[ -f compose.yaml ] || { echo "jalankan dari folder proyek lab"; exit 1; }
case "$1" in
  1) isi=Q1JFQVRFIE9SIFJFUExBQ0UgRlVOQ1RJT04gY2F0YXRfamVqYWsoKSBSRVRVUk5TIHRyaWdnZXIgTEFOR1VBR0UgcGxwZ3NxbCBBUyAkZiQKQkVHSU4KICBQRVJGT1JNIHBnX3NsZWVwKDAuMyk7CiAgUkVUVVJOIE5FVzsKRU5EICRmJDsKQ1JFQVRFIE9SIFJFUExBQ0UgVFJJR0dFUiBqZWphayBCRUZPUkUgSU5TRVJUIE9OIHBlbmRhZnRhcmFuIEZPUiBFQUNIIFJPVyBFWEVDVVRFIEZVTkNUSU9OIGNhdGF0X2plamFrKCk7Cg== ;;
  pulih) isi=RFJPUCBUUklHR0VSIElGIEVYSVNUUyBqZWphayBPTiBwZW5kYWZ0YXJhbjsKRFJPUCBGVU5DVElPTiBJRiBFWElTVFMgY2F0YXRfamVqYWsoKTsK ;;
  *) echo "pakai: rusak.sh 1|pulih"; exit 1 ;;
esac
f=$(mktemp)
echo "$isi" | base64 -d > "$f"
docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q < "$f" && echo "selesai ($1)"
rm -f "$f"
