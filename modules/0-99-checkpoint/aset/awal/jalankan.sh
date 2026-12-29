#!/bin/sh
# Menyalakan papan pengumuman. Jalankan dari folder proyek: ./jalankan.sh
# Opsi -Xmx128m hanya membatasi memori yang dipakai Java.
javac -J-Xmx128m Papan.java || exit 1
exec java -Xmx128m Papan
