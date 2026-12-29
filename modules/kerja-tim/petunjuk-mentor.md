# Petunjuk mentor (jangan diperlihatkan kepada mentee)

## Kunci ulasan branch `fitur-struk`
Wajib ditemukan:
- Total dihitung dengan `+`, bukan `*` (`sh struk.sh Teh 3000 2` mencetak `3002`, seharusnya `6000`).

Bernilai baik:
- Nama `f` dan `x` tidak menyatakan maksud.
- Satu fungsi menghitung sekaligus mencetak.
- Pesan commit `update` tidak menjelaskan isi.

Bila mentee melewatkan yang wajib, minta ia menjalankan program dengan angka yang mudah dihitung sendiri.

## Contoh isi akhir bagian yang diisi mentee
```sh
hitung_diskon() {
  if [ "$1" -ge 50000 ]; then
    echo $(( $1 * 10 / 100 ))
  else
    echo 0
  fi
}
echo "Terima kasih, sampai jumpa. Diskon Anda: $diskon"
```
Urutan kata salam boleh berbeda asalkan memuat keduanya.
