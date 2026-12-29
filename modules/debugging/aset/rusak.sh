#!/bin/sh
# Penyiap skenario Break-it. Jalankan dari ~/labs/dasar/debugging: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/debugging) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/debugging"; exit 1 ;;
esac
case "$1" in
  1|2)
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    command -v javac >/dev/null || { echo "Berhenti: javac belum ada. Pasang JDK dulu."; exit 1; }
    if [ "$1" = 1 ]; then
      berkas=Perpus.java
      isi=aW1wb3J0IGphdmEudXRpbC5sb2dnaW5nLkxvZ2dlcjsKCnB1YmxpYyBjbGFzcyBQZXJwdXMgewogICAgc3RhdGljIGZpbmFsIExvZ2dlciBsb2cgPSBMb2dnZXIuZ2V0TG9nZ2VyKCJwZXJwdXMiKTsKCiAgICBzdGF0aWMgY2xhc3MgQW5nZ290YSB7CiAgICAgICAgU3RyaW5nIG5pbTsKICAgICAgICBTdHJpbmcgbmFtYTsKICAgICAgICBBbmdnb3RhKFN0cmluZyBuaW0sIFN0cmluZyBuYW1hKSB7IHRoaXMubmltID0gbmltOyB0aGlzLm5hbWEgPSBuYW1hOyB9CiAgICB9CgogICAgc3RhdGljIGNsYXNzIFBpbmphbWFuIHsKICAgICAgICBBbmdnb3RhIGFuZ2dvdGE7CiAgICAgICAgU3RyaW5nIGJ1a3U7CiAgICAgICAgUGluamFtYW4oQW5nZ290YSBhbmdnb3RhLCBTdHJpbmcgYnVrdSkgeyB0aGlzLmFuZ2dvdGEgPSBhbmdnb3RhOyB0aGlzLmJ1a3UgPSBidWt1OyB9CiAgICB9CgogICAgc3RhdGljIEFuZ2dvdGFbXSBhbmdnb3RhID0gewogICAgICAgIG5ldyBBbmdnb3RhKCIyMzAxIiwgIkF5dSIpLAogICAgICAgIG5ldyBBbmdnb3RhKCIyMzAyIiwgIkJ1ZGkiKSwKICAgICAgICBuZXcgQW5nZ290YSgiMjMwMyIsICJDaXRyYSIpCiAgICB9OwoKICAgIHB1YmxpYyBzdGF0aWMgdm9pZCBtYWluKFN0cmluZ1tdIGFyZ3MpIHsKICAgICAgICBQaW5qYW1hbltdIHBpbmphbWFuID0gbXVhdCgpOwogICAgICAgIGxvZy5pbmZvKCJEYXRhIHBpbmphbWFuIGRpbXVhdDogIiArIHBpbmphbWFuLmxlbmd0aCk7CiAgICAgICAgY2V0YWtKdWR1bChwaW5qYW1hbik7CiAgICAgICAgY2V0YWtTdHJ1ayhwaW5qYW1hbik7CiAgICB9CgogICAgc3RhdGljIFBpbmphbWFuW10gbXVhdCgpIHsKICAgICAgICByZXR1cm4gbmV3IFBpbmphbWFuW10gewogICAgICAgICAgICBuZXcgUGluamFtYW4oY2FyaSgiMjMwMiIpLCAiQWxnb3JpdG1hIiksCiAgICAgICAgICAgIG5ldyBQaW5qYW1hbihjYXJpKCIyM08zIiksICJCYXNpcyBEYXRhIiksCiAgICAgICAgICAgIG5ldyBQaW5qYW1hbihjYXJpKCIyMzAxIiksICJKYXJpbmdhbiIpCiAgICAgICAgfTsKICAgIH0KCiAgICBzdGF0aWMgQW5nZ290YSBjYXJpKFN0cmluZyBuaW0pIHsKICAgICAgICBmb3IgKGludCBpID0gMDsgaSA8IGFuZ2dvdGEubGVuZ3RoOyBpKyspIHsKICAgICAgICAgICAgaWYgKGFuZ2dvdGFbaV0ubmltLmVxdWFscyhuaW0pKSB7CiAgICAgICAgICAgICAgICByZXR1cm4gYW5nZ290YVtpXTsKICAgICAgICAgICAgfQogICAgICAgIH0KICAgICAgICByZXR1cm4gbnVsbDsKICAgIH0KCiAgICBzdGF0aWMgdm9pZCBjZXRha0p1ZHVsKFBpbmphbWFuW10gcGluamFtYW4pIHsKICAgICAgICBmb3IgKGludCBpID0gMDsgaSA8IHBpbmphbWFuLmxlbmd0aDsgaSsrKSB7CiAgICAgICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbigiQnVrdSBrZWx1YXI6ICIgKyBwaW5qYW1hbltpXS5idWt1KTsKICAgICAgICB9CiAgICB9CgogICAgc3RhdGljIHZvaWQgY2V0YWtTdHJ1ayhQaW5qYW1hbltdIHBpbmphbWFuKSB7CiAgICAgICAgZm9yIChpbnQgaSA9IDA7IGkgPCBwaW5qYW1hbi5sZW5ndGg7IGkrKykgewogICAgICAgICAgICBQaW5qYW1hbiBwID0gcGluamFtYW5baV07CiAgICAgICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbihwLmFuZ2dvdGEubmFtYSArICIgbWVtaW5qYW0gIiArIHAuYnVrdSk7CiAgICAgICAgfQogICAgfQp9Cg==
    else
      berkas=Poin.java
      isi=cHVibGljIGNsYXNzIFBvaW4gewogICAgcHVibGljIHN0YXRpYyB2b2lkIG1haW4oU3RyaW5nW10gYXJncykgewogICAgICAgIFN0cmluZ1tdIG5hbWEgPSB7IkF5dSIsICJCdWRpIiwgIkNpdHJhIn07CiAgICAgICAgaW50W11bXSBwb2luID0gewogICAgICAgICAgICB7MTAsIDIwLCAxNX0sCiAgICAgICAgICAgIHs1LCAxMCwgMTB9LAogICAgICAgICAgICB7MjAsIDIwLCAyMH0KICAgICAgICB9OwogICAgICAgIGNldGFrUmVrYXAobmFtYSwgcG9pbik7CiAgICB9CgogICAgc3RhdGljIHZvaWQgY2V0YWtSZWthcChTdHJpbmdbXSBuYW1hLCBpbnRbXVtdIHBvaW4pIHsKICAgICAgICBpbnQganVtbGFoID0gMDsKICAgICAgICBmb3IgKGludCBpID0gMDsgaSA8IG5hbWEubGVuZ3RoOyBpKyspIHsKICAgICAgICAgICAgZm9yIChpbnQgaiA9IDA7IGogPCBwb2luW2ldLmxlbmd0aDsgaisrKSB7CiAgICAgICAgICAgICAgICBqdW1sYWggPSBqdW1sYWggKyBwb2luW2ldW2pdOwogICAgICAgICAgICB9CiAgICAgICAgICAgIFN5c3RlbS5vdXQucHJpbnRsbihuYW1hW2ldICsgIjogIiArIGp1bWxhaCk7CiAgICAgICAgfQogICAgfQp9Cg==
    fi
    mkdir -p "breakit/$1" &&
    echo "$isi" | base64 -d > "breakit/$1/$berkas" &&
    (cd "breakit/$1" && javac -J-Xmx128m -g "$berkas") &&
    echo "Skenario $1 siap." || { echo "Gagal menyiapkan. Jalankan pulih, lalu coba lagi."; exit 1; } ;;
  pulih)
    if [ -e breakit ]; then
      mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan."
    else
      echo "Tidak ada yang perlu dipulihkan."
    fi ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
