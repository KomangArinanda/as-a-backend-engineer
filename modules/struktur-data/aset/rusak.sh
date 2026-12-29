#!/bin/sh
# Penyiap skenario Break-it. Jalankan dari ~/labs/struktur-data: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/struktur-data) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/struktur-data"; exit 1 ;;
esac
case "$1" in
  1|2)
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    command -v javac >/dev/null || { echo "Berhenti: javac belum ada. Pasang JDK dulu."; exit 1; }
    if [ "$1" = 1 ]; then
      berkas=Tunggakan.java
      isi=aW1wb3J0IGphdmEudXRpbC5BcnJheUxpc3Q7CmltcG9ydCBqYXZhLnV0aWwuTGlzdDsKCnB1YmxpYyBjbGFzcyBUdW5nZ2FrYW4gewogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIGludCBiYW55YWsgPSBJbnRlZ2VyLnBhcnNlSW50KGFyZ3NbMF0pOwogICAgICAgIExpc3Q8U3RyaW5nPiBwZXNlcnRhID0gbmV3IEFycmF5TGlzdDw+KCk7CiAgICAgICAgTGlzdDxTdHJpbmc+IHN1ZGFoQmF5YXIgPSBuZXcgQXJyYXlMaXN0PD4oKTsKICAgICAgICBmb3IgKGludCBpID0gMDsgaSA8IGJhbnlhazsgaSsrKSB7CiAgICAgICAgICAgIHBlc2VydGEuYWRkKCJOSU0iICsgaSk7CiAgICAgICAgICAgIGlmIChpICUgMiA9PSAwKSBzdWRhaEJheWFyLmFkZCgiTklNIiArIGkpOwogICAgICAgIH0KCiAgICAgICAgbG9uZyBtdWxhaSA9IFN5c3RlbS5uYW5vVGltZSgpOwogICAgICAgIExpc3Q8U3RyaW5nPiBiZWx1bSA9IGJlbHVtQmF5YXIocGVzZXJ0YSwgc3VkYWhCYXlhcik7CiAgICAgICAgbG9uZyBtcyA9IChTeXN0ZW0ubmFub1RpbWUoKSAtIG11bGFpKSAvIDFfMDAwXzAwMDsKCiAgICAgICAgU3lzdGVtLm91dC5wcmludGxuKCJQZXNlcnRhICAgICA6ICIgKyBiYW55YWspOwogICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbigiQmVsdW0gYmF5YXIgOiAiICsgYmVsdW0uc2l6ZSgpKTsKICAgICAgICBTeXN0ZW0ub3V0LnByaW50bG4oIldha3R1ICAgICAgIDogIiArIG1zICsgIiBtcyIpOwogICAgfQoKICAgIHN0YXRpYyBMaXN0PFN0cmluZz4gYmVsdW1CYXlhcihMaXN0PFN0cmluZz4gcGVzZXJ0YSwgTGlzdDxTdHJpbmc+IHN1ZGFoQmF5YXIpIHsKICAgICAgICBMaXN0PFN0cmluZz4gYmVsdW0gPSBuZXcgQXJyYXlMaXN0PD4ocGVzZXJ0YSk7CiAgICAgICAgYmVsdW0ucmVtb3ZlQWxsKHN1ZGFoQmF5YXIpOwogICAgICAgIHJldHVybiBiZWx1bTsKICAgIH0KfQo=
    else
      berkas=Stok.java
      isi=aW1wb3J0IGphdmEudXRpbC5IYXNoTWFwOwppbXBvcnQgamF2YS51dGlsLk1hcDsKCnB1YmxpYyBjbGFzcyBTdG9rIHsKICAgIHN0YXRpYyBjbGFzcyBLdW5jaSB7CiAgICAgICAgZmluYWwgU3RyaW5nIHRva287CiAgICAgICAgZmluYWwgU3RyaW5nIGJhcmFuZzsKCiAgICAgICAgS3VuY2koU3RyaW5nIHRva28sIFN0cmluZyBiYXJhbmcpIHsKICAgICAgICAgICAgdGhpcy50b2tvID0gdG9rbzsKICAgICAgICAgICAgdGhpcy5iYXJhbmcgPSBiYXJhbmc7CiAgICAgICAgfQoKICAgICAgICBAT3ZlcnJpZGUKICAgICAgICBwdWJsaWMgU3RyaW5nIHRvU3RyaW5nKCkgewogICAgICAgICAgICByZXR1cm4gdG9rbyArICIvIiArIGJhcmFuZzsKICAgICAgICB9CiAgICB9CgogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIE1hcDxLdW5jaSwgSW50ZWdlcj4gc3RvayA9IG5ldyBIYXNoTWFwPD4oKTsKICAgICAgICB0YW1iYWgoc3RvaywgIkRlbnBhc2FyIiwgIkJ1a3UiLCAxMCk7CiAgICAgICAgdGFtYmFoKHN0b2ssICJEZW5wYXNhciIsICJQZW5hIiwgMjApOwogICAgICAgIHRhbWJhaChzdG9rLCAiRGVucGFzYXIiLCAiQnVrdSIsIDUpOwogICAgICAgIHRhbWJhaChzdG9rLCAiVWJ1ZCIsICJCdWt1IiwgNyk7CiAgICAgICAgdGFtYmFoKHN0b2ssICJEZW5wYXNhciIsICJCdWt1IiwgMSk7CgogICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbigiQmFyaXMgcmVrYXAgICAgICAgICA6ICIgKyBzdG9rLnNpemUoKSk7CiAgICAgICAgU3lzdGVtLm91dC5wcmludGxuKCJTdG9rIEJ1a3UgRGVucGFzYXIgIDogIiArIHN0b2suZ2V0KG5ldyBLdW5jaSgiRGVucGFzYXIiLCAiQnVrdSIpKSk7CiAgICB9CgogICAgc3RhdGljIHZvaWQgdGFtYmFoKE1hcDxLdW5jaSwgSW50ZWdlcj4gc3RvaywgU3RyaW5nIHRva28sIFN0cmluZyBiYXJhbmcsIGludCBqdW1sYWgpIHsKICAgICAgICBzdG9rLm1lcmdlKG5ldyBLdW5jaSh0b2tvLCBiYXJhbmcpLCBqdW1sYWgsIEludGVnZXI6OnN1bSk7CiAgICB9Cn0K
    fi
    mkdir -p "breakit/$1" &&
    echo "$isi" | base64 -d > "breakit/$1/$berkas" &&
    (cd "breakit/$1" && javac -J-Xmx128m "$berkas") &&
    echo "Skenario $1 siap." || { echo "Gagal menyiapkan. Jalankan pulih, lalu coba lagi."; exit 1; } ;;
  pulih)
    if [ -e breakit ]; then
      mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan."
    else
      echo "Tidak ada yang perlu dipulihkan."
    fi ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
