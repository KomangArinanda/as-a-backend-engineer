#!/bin/sh
# Menyiapkan berkas untuk tugas mandiri. Jalankan dari ~/labs/dasar/0-01
case "$PWD" in
  */labs/dasar/0-01) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-01"; exit 1 ;;
esac
if [ -e tugas ]; then
  echo "Berhenti: folder tugas sudah ada. Tidak ada yang diubah."; exit 1
fi
mkdir -p tugas/unduhan/lama/semester-1
cd tugas/unduhan || exit 1
echo "Catatan Kalkulus: limit dan turunan" > catatan-kalkulus.txt
echo "Catatan Algoritma: variabel dan loop" > catatan-algoritma.txt
echo "Senin Kalkulus, Rabu Algoritma" > "jadwal kuliah.txt"
echo "berkas sementara, boleh dihapus" > sampah.tmp
echo "Daftar belanja bulan lalu" > lama/belanja.txt
echo "Tugas Algoritma: buat flowchart antrean kantin" > lama/semester-1/tugas-algoritma.txt
echo "Siap. Berkas tugas ada di folder tugas."
