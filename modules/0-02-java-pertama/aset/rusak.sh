#!/bin/sh
# Sabotase Break-it. Jalankan dari ~/labs/dasar/0-02: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-02) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-02"; exit 1 ;;
esac
case "$1" in
  1|2)
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    command -v javac >/dev/null || { echo "Berhenti: javac belum ada. Pasang JDK dulu."; exit 1; }
    if [ "$1" = 1 ]; then
      isi=bWtkaXIgLXAgYnJlYWtpdC8xCmNhdCA+IGJyZWFraXQvMS9IZWxsb1dvcmxkLmphdmEgPDwnRScKcHVibGljIGNsYXNzIEhlbGxvd29ybGQgewogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbigiS2lyaW0gdHVnYXMgc2ViZWx1bSBKdW1hdCEiKTsKICAgIH0KfQpFCg==
    else
      isi=bWtkaXIgLXAgYnJlYWtpdC8yCmNhdCA+IGJyZWFraXQvMi9QZW5ndW11bWFuLmphdmEgPDwnRScKcHVibGljIGNsYXNzIFBlbmd1bXVtYW4gewogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbigiUnVhbmcgdWppYW46IEExMDEiKTsKICAgIH0KfQpFCihjZCBicmVha2l0LzIgJiYgamF2YWMgLUotWG14MTI4bSBQZW5ndW11bWFuLmphdmEpIHx8IGV4aXQgMQpzbGVlcCAxCmNhdCA+IGJyZWFraXQvMi9QZW5ndW11bWFuLmphdmEgPDwnRScKcHVibGljIGNsYXNzIFBlbmd1bXVtYW4gewogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbigiUnVhbmcgdWppYW46IEIyMDQiKTsKICAgIH0KfQpFCg==
    fi
    if echo "$isi" | base64 -d | sh; then echo "Skenario $1 siap."; else echo "Gagal menyiapkan. Jalankan pulih, lalu coba lagi."; exit 1; fi ;;
  pulih)
    if [ -e breakit ]; then
      mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan."
    else
      echo "Tidak ada yang perlu dipulihkan."
    fi ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
