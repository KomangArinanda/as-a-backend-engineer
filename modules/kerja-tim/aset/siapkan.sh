#!/bin/sh
# Menyiapkan tiruan tim. Jalankan dari ~/labs/dasar/kerja-tim
case "$PWD" in
  */labs/dasar/kerja-tim) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/kerja-tim"; exit 1 ;;
esac
for x in tim.git anda rekan pr; do
  if [ -e "$x" ]; then echo "Berhenti: $x sudah ada. Tidak ada yang diubah."; exit 1; fi
done
atur() {
  git -C "$1" config user.name "$2"
  git -C "$1" config user.email "$3@example.com"
  git -C "$1" config commit.gpgsign false
  git -C "$1" config core.hooksPath /dev/null
}
set -e
git init -q --bare -b main tim.git
git clone -q tim.git anda 2>/dev/null
git -C anda symbolic-ref HEAD refs/heads/main
atur anda "Anda" anda
cat > anda/kasir.sh <<'ISI'
#!/bin/sh
# Kasir warung. Pakai: sh kasir.sh HARGA JUMLAH

hitung_subtotal() {
  echo $(( $1 * $2 ))
}

hitung_diskon() {
  # LENGKAPI: $1 adalah subtotal.
  # Subtotal minimal 50000 mendapat diskon 10 persen, selain itu diskon 0.
  echo 0
}

subtotal=$(hitung_subtotal "$1" "$2")
diskon=$(hitung_diskon "$subtotal")
echo "Total bayar: $(( subtotal - diskon ))"
echo "Terima kasih"
ISI
git -C anda add kasir.sh
git -C anda commit -q -m "Tambah program kasir"
git -C anda push -q -u origin main
git clone -q tim.git rekan
atur rekan "Rekan" rekan
mkdir pr
cat > pr/deskripsi.md <<'ISI'
# Judul:

## Apa yang berubah

## Mengapa

## Cara mencoba (perintah dan hasil yang diharapkan)
ISI
cat > pr/ulasan.md <<'ISI'
# Ulasan untuk branch fitur-struk
# Tiap komentar: baris mana, apa yang terjadi, saran Anda.

## Harus diperbaiki

## Saran (boleh tidak diikuti)

## Yang sudah baik

## Keputusan: setujui / minta perubahan
ISI
echo "Siap: tim.git (repo bersama), anda, rekan, dan pr."
