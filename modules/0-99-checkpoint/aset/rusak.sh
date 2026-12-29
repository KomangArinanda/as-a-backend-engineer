#!/bin/sh
# Sabotase Break-it. Jalankan dari ~/labs/dasar/0-99: sh <path>/rusak.sh 1|pulih
# Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-99) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-99"; exit 1 ;;
esac
case "$1" in
  1)
    [ -e breakit ] && { echo "Skenario sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    [ -f papan/data/pengumuman.txt ] || { echo "Berhenti: selesaikan tugas mandiri dulu."; exit 1; }
    mkdir breakit && git clone -q gudang.git breakit/sari || exit 1
    [ -f breakit/sari/data/pengumuman.txt ] || { echo "Berhenti: perbaikan belum di-push ke gudang."; exit 1; }
    git -C breakit/sari config user.name Sari
    git -C breakit/sari config user.email sari@example.com
    git -C breakit/sari config commit.gpgsign false
    # pastikan baris terakhir diakhiri baris baru sebelum menambah
    [ -z "$(tail -c 1 breakit/sari/data/pengumuman.txt)" ] || echo >> breakit/sari/data/pengumuman.txt
    echo "Ujian susulan hari Senin pukul 09.00." >> breakit/sari/data/pengumuman.txt
    git -C breakit/sari commit -q -a -m "Tambah jadwal ujian susulan" || exit 1
    echo "Skenario 1 siap." ;;
  pulih)
    [ -e breakit ] || { echo "Tidak ada yang perlu dipulihkan."; exit 0; }
    mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan." ;;
  *) echo "pakai: rusak.sh 1|pulih"; exit 1 ;;
esac
