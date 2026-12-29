#!/bin/sh
# Sabotase Break-it. Jalankan dari ~/labs/dasar/0-01: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-01) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-01"; exit 1 ;;
esac
case "$1" in
  1|2)
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    if [ "$1" = 1 ]; then
      isi=bWtkaXIgLXAgYnJlYWtpdC8xL2t1bGlhaC9hbGdvcml0bWEgYnJlYWtpdC8xL3VuZHVoYW4vbGFwb3JhbgplY2hvICJDYXRhdGFuIHBlcnRlbXVhbiAxIiA+IGJyZWFraXQvMS9rdWxpYWgvYWxnb3JpdG1hL2NhdGF0YW4udHh0CmVjaG8gIkJhYiAxOiBQZW5kYWh1bHVhbiIgPiBicmVha2l0LzEvdW5kdWhhbi9sYXBvcmFuL2JhYjEudHh0CmVjaG8gIkJyb3N1ciBzZW1pbmFyIiA+IGJyZWFraXQvMS91bmR1aGFuL2Jyb3N1ci50eHQK
    else
      isi=bWtkaXIgLXAgYnJlYWtpdC8yCmVjaG8gIkRSQUYgTEFNQSwgamFuZ2FuIGRpa2lyaW0iID4gYnJlYWtpdC8yL2xhcG9yYW4KZWNobyAiSXNpIGFraGlyOiBiZWx1bSBkaXR1bGlzIiA+IGJyZWFraXQvMi9ha2hpci50eHQKZWNobyAiVkVSU0kgRklOQUwsIHNpYXAgZGlrdW1wdWxrYW4iID4gImJyZWFraXQvMi9sYXBvcmFuIGFraGlyLnR4dCIK
    fi
    echo "$isi" | base64 -d | sh && echo "Skenario $1 siap." ;;
  pulih)
    if [ -e breakit ]; then
      mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan."
    else
      echo "Tidak ada yang perlu dipulihkan."
    fi ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
