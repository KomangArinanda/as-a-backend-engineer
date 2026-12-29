# Tugas mandiri: kasir dan jadwal

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder: `~/labs/uang-waktu-encoding/tugas`.
Kerangka program sudah lengkap. Anda hanya mengisi enam method bertanda `TODO`.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring.

```
mkdir -p ~/labs/uang-waktu-encoding/tugas
cd ~/labs/uang-waktu-encoding/tugas
cp <path-repo>/modules/uang-waktu-encoding/aset/lab/* .
java -Xmx256m Kasir.java
java -Xmx256m Jadwal.java
```

Pada awalnya angka masih nol dan jam masih `?`. Itu wajar.

## Bagian A: kasir (`Kasir.java`)
`belanja.csv` berisi `nama;jumlah;harga satuan`, ditulis dalam UTF-8.

1. Isi `subtotal`, `pajak`, dan `jumlahHuruf` sesuai komentar di atas tiap method. Tarif pajak di sini hanya
   angka latihan.
2. Sebelum menjalankan, hitung sendiri di `catatan.md` nilai tiap barang, subtotal, dan pajaknya.

Hasil yang diharapkan: `Subtotal : 103914.00`, `Pajak    : 11431`, `Total    : 115345.00`, dan
`Crème brûlée | huruf=12 | byte=15`.

## Bagian B: jadwal (`Jadwal.java`)
`jadwal.csv` berisi `nama;jam setempat;zona`.

1. Isi `keInstant`, `tampil`, dan `pada`.
2. Sebelum menjalankan, tulis di `catatan.md` perkiraan jam UTC untuk tiap acara.

Hasil yang diharapkan:
- `Kirim stok | UTC 2026-08-16T15:30:00Z | WIB 08-16 22:30 | WITA 08-16 23:30 | WIT 08-17 00:30`
- `Acara tanggal 2026-08-17 menurut Asia/Jakarta : 2`
- `Acara tanggal 2026-08-17 menurut Asia/Jayapura : 4`

## Yang harus dipenuhi
- Tidak ada `double` atau `float`.
- Tidak mengubah berkas CSV, `main`, atau `baca`.
- Keluaran `Jadwal` sama walaupun dijalankan dengan `-Duser.timezone=Europe/London`.
- `catatan.md` berisi satu paragraf: mengapa jumlah acara tanggal 17 berbeda antara Jakarta dan Jayapura.

## Petunjuk (diberikan satu per satu)
- "Operasi `BigDecimal` mengembalikan apa? Hasilnya disimpan di mana?"
- "Informasi apa yang belum ada pada jam dinding sehingga ia belum menjadi satu titik waktu?"
- "Hari dimulai kapan, dan berakhir kapan, menurut orang di zona itu?"
