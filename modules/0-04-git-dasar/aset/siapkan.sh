#!/bin/sh
# Menyiapkan contoh program kasir untuk tugas mandiri. Jalankan dari ~/labs/dasar/0-04
case "$PWD" in
  */labs/dasar/0-04) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-04"; exit 1 ;;
esac
if [ -e kasir ]; then
  echo "Berhenti: folder kasir sudah ada. Tidak ada yang diubah."; exit 1
fi
mkdir kasir && cd kasir || exit 1
cat > kasir.sh <<'ISI'
#!/bin/sh
# Program kasir warung: menampilkan daftar harga.
echo "=== Kasir Warung ==="
cat daftar-harga.txt
ISI
printf 'Nasi goreng 15000\nEs teh 5000\n' > daftar-harga.txt
echo "kata-sandi-palsu-untuk-latihan" > kata-sandi.txt
echo "catatan sementara program, dibuat otomatis" > kasir.log
echo "Siap. Program kasir ada di folder kasir."
