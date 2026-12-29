#!/bin/sh
# Penyiap skenario Break-it. Jalankan dari ~/labs/uang-waktu-encoding: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/uang-waktu-encoding) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/uang-waktu-encoding"; exit 1 ;;
esac
case "$1" in
  1|2)
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    if [ "$1" = 1 ]; then
      program=Tagihan.java
      data=pesanan.csv
      isi=aW1wb3J0IGphdmEuaW8uSU9FeGNlcHRpb247CmltcG9ydCBqYXZhLm1hdGguQmlnRGVjaW1hbDsKaW1wb3J0IGphdmEubWF0aC5Sb3VuZGluZ01vZGU7CmltcG9ydCBqYXZhLm5pby5maWxlLkZpbGVzOwppbXBvcnQgamF2YS5uaW8uZmlsZS5QYXRoOwoKcHVibGljIGNsYXNzIFRhZ2loYW4gewogICAgc3RhdGljIGZpbmFsIEJpZ0RlY2ltYWwgRElTS09OID0gbmV3IEJpZ0RlY2ltYWwoIjAuMDc1Iik7CgogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgdGhyb3dzIElPRXhjZXB0aW9uIHsKICAgICAgICBCaWdEZWNpbWFsIHRvdGFsID0gQmlnRGVjaW1hbC5aRVJPOwogICAgICAgIGZvciAoU3RyaW5nIGJhcmlzIDogRmlsZXMucmVhZEFsbExpbmVzKFBhdGgub2YoInBlc2FuYW4uY3N2IikpKSB7CiAgICAgICAgICAgIFN0cmluZ1tdIGsgPSBiYXJpcy5zcGxpdCgiOyIpOwogICAgICAgICAgICBCaWdEZWNpbWFsIG5pbGFpID0gbmlsYWlCYXJpcyhuZXcgQmlnRGVjaW1hbChrWzFdKSwgbmV3IEJpZ0RlY2ltYWwoa1syXSkpOwogICAgICAgICAgICBTeXN0ZW0ub3V0LnByaW50bG4oa1swXSArICIgOiAiICsgbmlsYWkpOwogICAgICAgICAgICB0b3RhbCA9IHRvdGFsLmFkZChuaWxhaSk7CiAgICAgICAgfQogICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbigiVG90YWwgdGFnaWhhbiA6ICIgKyB0b3RhbCk7CiAgICB9CgogICAgc3RhdGljIEJpZ0RlY2ltYWwgbmlsYWlCYXJpcyhCaWdEZWNpbWFsIGp1bWxhaCwgQmlnRGVjaW1hbCBoYXJnYSkgewogICAgICAgIEJpZ0RlY2ltYWwgaGFyZ2FEaXNrb24gPSBoYXJnYS5tdWx0aXBseShCaWdEZWNpbWFsLk9ORS5zdWJ0cmFjdChESVNLT04pKQogICAgICAgICAgICAgICAgLnNldFNjYWxlKDAsIFJvdW5kaW5nTW9kZS5IQUxGX1VQKTsKICAgICAgICByZXR1cm4gaGFyZ2FEaXNrb24ubXVsdGlwbHkoanVtbGFoKTsKICAgIH0KfQo=
      isidata=QnVrdSB0dWxpczsyNDA7MzMzMwpQdWxwZW47MTQ0OzEyNTAKUGVuZ2hhcHVzOzUwMDs4NzUK
    else
      program=Harian.java
      data=transaksi.csv
      isi=aW1wb3J0IGphdmEuaW8uSU9FeGNlcHRpb247CmltcG9ydCBqYXZhLm5pby5maWxlLkZpbGVzOwppbXBvcnQgamF2YS5uaW8uZmlsZS5QYXRoOwppbXBvcnQgamF2YS50aW1lLkluc3RhbnQ7CmltcG9ydCBqYXZhLnRpbWUuTG9jYWxEYXRlOwppbXBvcnQgamF2YS50aW1lLkxvY2FsRGF0ZVRpbWU7CmltcG9ydCBqYXZhLnRpbWUuWm9uZUlkOwppbXBvcnQgamF2YS51dGlsLk1hcDsKaW1wb3J0IGphdmEudXRpbC5UcmVlTWFwOwoKcHVibGljIGNsYXNzIEhhcmlhbiB7CiAgICBzdGF0aWMgZmluYWwgWm9uZUlkIFBVU0FUID0gWm9uZUlkLm9mKCJBc2lhL0pha2FydGEiKTsKICAgIHN0YXRpYyBmaW5hbCBNYXA8U3RyaW5nLCBab25lSWQ+IFpPTkEgPSBNYXAub2YoCiAgICAgICAgICAgICJKS1QiLCBab25lSWQub2YoIkFzaWEvSmFrYXJ0YSIpLAogICAgICAgICAgICAiTUtTIiwgWm9uZUlkLm9mKCJBc2lhL01ha2Fzc2FyIiksCiAgICAgICAgICAgICJKUFIiLCBab25lSWQub2YoIkFzaWEvSmF5YXB1cmEiKSk7CgogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgdGhyb3dzIElPRXhjZXB0aW9uIHsKICAgICAgICBNYXA8U3RyaW5nLCBMb25nPiByZWthcCA9IG5ldyBUcmVlTWFwPD4oKTsKICAgICAgICBmb3IgKFN0cmluZyBiYXJpcyA6IEZpbGVzLnJlYWRBbGxMaW5lcyhQYXRoLm9mKCJ0cmFuc2Frc2kuY3N2IikpKSB7CiAgICAgICAgICAgIFN0cmluZ1tdIGsgPSBiYXJpcy5zcGxpdCgiOyIpOwogICAgICAgICAgICBJbnN0YW50IHNhYXQgPSBMb2NhbERhdGVUaW1lLnBhcnNlKGtbMF0pLmF0Wm9uZShQVVNBVCkudG9JbnN0YW50KCk7CiAgICAgICAgICAgIExvY2FsRGF0ZSB0YW5nZ2FsID0gc2FhdC5hdFpvbmUoWk9OQS5nZXQoa1sxXSkpLnRvTG9jYWxEYXRlKCk7CiAgICAgICAgICAgIHJla2FwLm1lcmdlKGtbMV0gKyAiICIgKyB0YW5nZ2FsLCBMb25nLnBhcnNlTG9uZyhrWzJdKSwgTG9uZzo6c3VtKTsKICAgICAgICB9CiAgICAgICAgcmVrYXAuZm9yRWFjaCgoa3VuY2ksIGp1bWxhaCkgLT4gU3lzdGVtLm91dC5wcmludGxuKGt1bmNpICsgIiA6ICIgKyBqdW1sYWgpKTsKICAgIH0KfQo=
      isidata=MjAyNi0wMy0wMVQyMTowMDtKS1Q7NTAwMDAKMjAyNi0wMy0wMVQyMzoxNTtNS1M7MTIwMDAwCjIwMjYtMDMtMDJUMDk6MDA7TUtTOzgwMDAwCjIwMjYtMDMtMDFUMjI6MzA7SlBSOzIwMDAwMAoyMDI2LTAzLTAyVDEyOjAwO0pQUjszMDAwMAoyMDI2LTAzLTAyVDIzOjQwO0pQUjs3MDAwMAoyMDI2LTAzLTAyVDIzOjUwO0pLVDs0MDAwMAo=
    fi
    mkdir -p "breakit/$1" &&
    echo "$isi" | base64 -d > "breakit/$1/$program" &&
    echo "$isidata" | base64 -d > "breakit/$1/$data" &&
    echo "Skenario $1 siap." || { echo "Gagal menyiapkan. Jalankan pulih, lalu coba lagi."; exit 1; } ;;
  pulih)
    if [ -e breakit ]; then
      mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan."
    else
      echo "Tidak ada yang perlu dipulihkan."
    fi ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
