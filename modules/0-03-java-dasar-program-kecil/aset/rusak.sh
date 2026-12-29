#!/bin/sh
# Sabotase Break-it. Jalankan dari ~/labs/dasar/0-03: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-03) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-03"; exit 1 ;;
esac
case "$1" in
  1|2)
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    if [ "$1" = 1 ]; then
      isi=bWtkaXIgLXAgYnJlYWtpdC8xCmNhdCA+IGJyZWFraXQvMS9TZXJ0aWZpa2F0LmphdmEgPDwnRScKcHVibGljIGNsYXNzIFNlcnRpZmlrYXQgewogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIGludFtdIG5pbGFpID0gezc1LCA3NSwgNzZ9OwogICAgICAgIGludCBqdW1sYWggPSAwOwogICAgICAgIGZvciAoaW50IGkgPSAwOyBpIDwgbmlsYWkubGVuZ3RoOyBpKyspIHsKICAgICAgICAgICAganVtbGFoICs9IG5pbGFpW2ldOwogICAgICAgIH0KICAgICAgICBkb3VibGUgcmF0YSA9IGp1bWxhaCAvIG5pbGFpLmxlbmd0aDsKICAgICAgICBTeXN0ZW0ub3V0LnByaW50bG4oIlJhdGEtcmF0YTogIiArIHJhdGEpOwogICAgICAgIGlmIChyYXRhID4gNzUpIHsKICAgICAgICAgICAgU3lzdGVtLm91dC5wcmludGxuKCJEYXBhdCBzZXJ0aWZpa2F0Iik7CiAgICAgICAgfSBlbHNlIHsKICAgICAgICAgICAgU3lzdGVtLm91dC5wcmludGxuKCJCZWx1bSBkYXBhdCBzZXJ0aWZpa2F0Iik7CiAgICAgICAgfQogICAgfQp9CkUK
    else
      isi=bWtkaXIgLXAgYnJlYWtpdC8yCmNhdCA+IGJyZWFraXQvMi9QYW5nZ2lsLmphdmEgPDwnRScKcHVibGljIGNsYXNzIFBhbmdnaWwgewogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIFN0cmluZ1tdIHBlc2VydGEgPSB7IkF5dSIsICJCYWd1cyIsICJDaXRyYSIsICJEZXdhIn07CiAgICAgICAgaW50IG5vbW9yID0gSW50ZWdlci5wYXJzZUludChhcmdzWzBdKTsKICAgICAgICBTeXN0ZW0ub3V0LnByaW50bG4oIk5vbW9yICIgKyBub21vciArICI6ICIgKyBwZXNlcnRhW25vbW9yXSk7CiAgICB9Cn0KRQo=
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
