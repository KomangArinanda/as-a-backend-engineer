#!/bin/sh
# Meniru pekerjaan rekan satu tim. Jalankan dari ~/labs/dasar/kerja-tim: sh <path>/rekan.sh struk|salam
case "$PWD" in
  */labs/dasar/kerja-tim) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/kerja-tim"; exit 1 ;;
esac
if [ ! -d rekan/.git ] || [ ! -d tim.git ]; then echo "Berhenti: jalankan siapkan.sh dahulu."; exit 1; fi
case "$1" in
  struk)
    if git -C tim.git rev-parse -q --verify fitur-struk >/dev/null; then echo "Branch fitur-struk sudah ada."; exit 1; fi
    set -e
    git -C rekan switch -q main
    git -C rekan pull -q --ff-only
    git -C rekan switch -q -c fitur-struk
    cat > rekan/struk.sh <<'ISI'
#!/bin/sh
# Cetak struk. Pakai: sh struk.sh NAMA HARGA JUMLAH

f() {
  x=$(( $2 + $3 ))
  echo "== Struk =="
  echo "Barang: $1"
  echo "Total: $x"
}

f "$1" "$2" "$3"
ISI
    git -C rekan add struk.sh
    git -C rekan commit -q -m "update"
    git -C rekan push -q -u origin fitur-struk
    git -C rekan switch -q main
    echo "Rekan mengirim branch fitur-struk dan meminta ulasan Anda." ;;
  salam)
    set -e
    git -C rekan switch -q main
    git -C rekan pull -q --ff-only
    if grep -q "sampai jumpa" rekan/kasir.sh; then echo "Rekan sudah mengirim perubahan ini."; exit 1; fi
    sed 's/^echo "Terima kasih.*$/echo "Terima kasih, sampai jumpa"/' rekan/kasir.sh > rekan/kasir.baru
    cat rekan/kasir.baru > rekan/kasir.sh
    rm rekan/kasir.baru
    git -C rekan commit -q -a -m "Ubah salam penutup struk"
    git -C rekan push -q
    echo "Rekan sudah mengirim perubahan ke main." ;;
  *) echo "pakai: rekan.sh struk|salam"; exit 1 ;;
esac
