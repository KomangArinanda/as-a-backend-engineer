# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/0-03`.

## Hasil akhir
Satu berkas `Kasir.java` buatan sendiri yang mencetak struk warung di terminal.

## Persiapan
```
mkdir -p ~/labs/dasar/0-03/tugas
cd ~/labs/dasar/0-03/tugas
nano Kasir.java
```

## Aturan program
Menu warung, dengan urutan tetap:

| Nama | Harga |
|---|---|
| Nasi goreng | 15000 |
| Es teh | 4000 |
| Kerupuk | 2000 |

Cara menjalankan: `java Kasir <jumlah nasi> <jumlah teh> <jumlah kerupuk> <uang dibayar>`. Semua argumen
berupa bilangan bulat tidak negatif.

1. Total = jumlah dikali harga, untuk semua menu.
2. Bila total minimal 40000, ada potongan 10 persen dari total.
3. Barang yang jumlahnya 0 tidak ditulis di struk.
4. Bila uang kurang, tampilkan kekurangannya sebagai ganti kembalian.
5. Bila jumlah argumen bukan 4, tampilkan cara pakai, tanpa pesan error Java.

## Contoh keluaran
`java Kasir 2 3 1 50000`:
```text
Nasi goreng x2 = 30000
Es teh x3 = 12000
Kerupuk x1 = 2000
Total: 44000
Potongan: 4400
Bayar: 39600
Kembalian: 10400
```
`java Kasir 1 0 0 10000`:
```text
Nasi goreng x1 = 15000
Total: 15000
Potongan: 0
Bayar: 15000
Uang kurang: 5000
```
`java Kasir`:
```text
Pakai: java Kasir <nasi> <teh> <kerupuk> <uang>
```

## Syarat penulisan
- Ada class `Barang` dengan field nama dan harga, di berkas yang sama.
- Menu disimpan dalam array dan diolah dengan loop.
- Perhitungan total ditulis sebagai method yang memakai `return`.

## Urutan yang disarankan
Kerjakan sedikit, lalu compile. Misalnya: tampilkan menu dengan loop, lalu baca jumlah, lalu total, lalu
potongan, terakhir kembalian dan pemeriksaan argumen.

```
javac Kasir.java
java Kasir 2 3 1 50000
```

## Petunjuk khusus modul
- Banyak error sekaligus: "Apa error paling atas? Baris berapa?"
- `cannot find symbol`: "Di blok mana nama itu dibuat?"
- `non-static method ... cannot be referenced from a static context`: "Siapa yang memanggil method itu, dan apakah ia butuh object?"
- Potongan selalu 0 atau angka janggal: "Hitung satu contoh di kertas. Apa urutan kali dan bagi Anda?"
- `NullPointerException`: "Sudahkah setiap elemen array diisi dengan object?"
