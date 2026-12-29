# Tugas mandiri: kasir kantin

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/debugging/tugas`.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring.

```
mkdir -p ~/labs/dasar/debugging/tugas
cd ~/labs/dasar/debugging/tugas
cp <path-repo>/modules/debugging/aset/lab/*.java .
javac -g *.java
java Kasir
```

## Aturan program (yang seharusnya terjadi)
- Tiap baris data berformat `nama;harga;jumlah`. Semua baris harus dihitung.
- Subtotal adalah jumlah `harga x jumlah` seluruh baris.
- `java Kasir` berarti pembeli umum, tanpa potongan.
- `java Kasir member` berarti anggota koperasi, mendapat potongan 10 persen dari subtotal.
- Program tidak boleh berhenti dengan exception.

## Tugas
Program yang Anda terima belum memenuhi aturan di atas. Ada lebih dari satu bug.

1. Hitung dulu dengan tangan: subtotal, potongan member, dan total bayar. Catat.
2. Temukan dan perbaiki bug satu per satu. Compile ulang tiap kali, dan uji kedua cara menjalankan.
3. Untuk tiap bug, tulis di `catatan.md`: **gejala**, **bukti** (baris trace, keluaran `jdb`, atau log),
   **akar masalah**, **perbaikan**. Minimal satu bug dibuktikan dengan `jdb`.
4. Data di array `data` mewakili ketikan kasir. Jangan mengubah data itu; program yang harus tahan.

Anda hanya mengubah beberapa baris. Jangan menulis ulang program.

## Petunjuk khusus modul (diberikan satu per satu)
- "Baris `at` mana yang pertama kali milik berkas Anda?"
- "Teks apa persisnya yang ada di antara tanda kutip pada pesan error?"
- "Baris mana pada struk yang ikut terhitung di subtotal? Buktikan."
- "Pasang breakpoint di method yang hasilnya meleset. Apa nilai tiap variabel dan tiap bagian rumusnya?"
