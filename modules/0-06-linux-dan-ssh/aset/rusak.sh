#!/bin/sh
# Sabotase Break-it. Jalankan dari ~/labs/dasar/0-06: sh <path>/rusak.sh 1|2|pulih
# Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-06) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-06"; exit 1 ;;
esac
case "$1" in
  1)
    [ -e breakit/1 ] && { echo "Skenario 1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    mkdir -p breakit/1 || exit 1
    printf '%s\n' '#!/bin/sh' 'echo "Laporan harian: 12 pesanan selesai."' > breakit/1/laporan.sh
    chmod 644 breakit/1/laporan.sh
    echo "Skenario 1 siap." ;;
  2)
    [ -e breakit/2 ] && { echo "Skenario 2 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    mkdir -p breakit/2 || exit 1
    printf '%s\n' '#!/bin/sh' \
      'if [ -z "$NAMA_KANTIN" ]; then' \
      '  echo "Galat: NAMA_KANTIN belum diisi." >&2' \
      '  exit 1' \
      'fi' \
      'echo "Menu hari ini di $NAMA_KANTIN: soto ayam."' > breakit/2/kantin.sh
    chmod 755 breakit/2/kantin.sh
    echo "Skenario 2 siap." ;;
  pulih)
    [ -e breakit ] || { echo "Tidak ada yang perlu dipulihkan."; exit 0; }
    mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan." ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
