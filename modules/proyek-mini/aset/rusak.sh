#!/usr/bin/env bash
# Sabotase lab proyek-mini. Pakai dari folder proyek: bash $A/rusak.sh 1|2|pulih
# Jangan dibaca sebelum Anda selesai mendiagnosis.
[ -f compose.yaml ] && [ -d src/main/resources/db/migration ] || { echo "jalankan dari folder proyek lab"; exit 1; }
C=src/main/java/lab/idp/pinjam/controller/KoreksiStokController.java
M=src/main/resources/db/migration
CAD=$(pwd)/../.proyek-mini-cadangan

case $1 in
1)
  base64 -d > $C <<'EOF'
cGFja2FnZSBsYWIuaWRwLnBpbmphbS5jb250cm9sbGVyOwoKaW1wb3J0IGphdmEudXRpbC5NYXA7
CgppbXBvcnQgbGFiLmlkcC5waW5qYW0uZHRvLkJ1a3VSZXNwb25zZTsKaW1wb3J0IGxhYi5pZHAu
cGluamFtLmVudGl0eS5CdWt1OwppbXBvcnQgbGFiLmlkcC5waW5qYW0ucmVwb3NpdG9yeS5CdWt1
UmVwb3NpdG9yeTsKaW1wb3J0IGxhYi5pZHAucGluamFtLndlYi5UaWRha0RpdGVtdWthbkV4Y2Vw
dGlvbjsKaW1wb3J0IG9yZy5zcHJpbmdmcmFtZXdvcmsudHJhbnNhY3Rpb24uYW5ub3RhdGlvbi5U
cmFuc2FjdGlvbmFsOwppbXBvcnQgb3JnLnNwcmluZ2ZyYW1ld29yay53ZWIuYmluZC5hbm5vdGF0
aW9uLlBhdGNoTWFwcGluZzsKaW1wb3J0IG9yZy5zcHJpbmdmcmFtZXdvcmsud2ViLmJpbmQuYW5u
b3RhdGlvbi5QYXRoVmFyaWFibGU7CmltcG9ydCBvcmcuc3ByaW5nZnJhbWV3b3JrLndlYi5iaW5k
LmFubm90YXRpb24uUmVxdWVzdEJvZHk7CmltcG9ydCBvcmcuc3ByaW5nZnJhbWV3b3JrLndlYi5i
aW5kLmFubm90YXRpb24uUmVzdENvbnRyb2xsZXI7CgpAUmVzdENvbnRyb2xsZXIKcHVibGljIGNs
YXNzIEtvcmVrc2lTdG9rQ29udHJvbGxlciB7CiAgICBwcml2YXRlIGZpbmFsIEJ1a3VSZXBvc2l0
b3J5IHJlcG9zaXRvcnk7CgogICAgcHVibGljIEtvcmVrc2lTdG9rQ29udHJvbGxlcihCdWt1UmVw
b3NpdG9yeSByZXBvc2l0b3J5KSB7CiAgICAgICAgdGhpcy5yZXBvc2l0b3J5ID0gcmVwb3NpdG9y
eTsKICAgIH0KCiAgICBAUGF0Y2hNYXBwaW5nKCIvYXBpL2J1a3Uve2lkfS9zdG9rIikKICAgIEBU
cmFuc2FjdGlvbmFsCiAgICBwdWJsaWMgQnVrdVJlc3BvbnNlIGtvcmVrc2koQFBhdGhWYXJpYWJs
ZSBMb25nIGlkLCBAUmVxdWVzdEJvZHkgTWFwPFN0cmluZywgSW50ZWdlcj4gYm9keSkgewogICAg
ICAgIEJ1a3UgYnVrdSA9IHJlcG9zaXRvcnkuZmluZEJ5SWQoaWQpCiAgICAgICAgICAgICAgICAu
b3JFbHNlVGhyb3coKCkgLT4gbmV3IFRpZGFrRGl0ZW11a2FuRXhjZXB0aW9uKCJCdWt1ICIgKyBp
ZCArICIgdGlkYWsgZGl0ZW11a2FuIikpOwogICAgICAgIGJ1a3Uuc2V0U3RvayhidWt1LmdldFN0
b2soKSArIGJvZHkuZ2V0KCJzZWxpc2loIikpOwogICAgICAgIHJldHVybiBCdWt1UmVzcG9uc2Uu
ZGFyaShidWt1KTsKICAgIH0KfQo=
EOF
  echo "rekan Anda menambahkan satu fitur; jalankan: nyala" ;;
2)
  f=$(ls $M/V2__*.sql 2>/dev/null | head -1)
  [ -n "$f" ] || { echo "migrasi versi 2 belum ada; selesaikan lab dulu"; exit 1; }
  mkdir -p "$CAD" && cp "$f" "$CAD/"
  { echo "-- dirapikan"; sed 's/VARCHAR(100)/VARCHAR(150)/I' "$CAD/$(basename "$f")"; } > "$f"
  echo "rekan Anda mengirim pembaruan; jalankan: nyala" ;;
pulih)
  rm -f $C target/classes/lab/idp/pinjam/controller/KoreksiStokController.class
  if [ -d "$CAD" ]; then cp "$CAD"/V2__*.sql $M/ && rm -f "$CAD"/V2__*.sql && rmdir "$CAD"; fi
  echo "sabotase dibuang" ;;
*) echo "pakai: bash \$A/rusak.sh 1|2|pulih"; exit 1 ;;
esac
