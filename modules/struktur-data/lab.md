# Tugas mandiri: laporan toko yang lambat

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder: `~/labs/struktur-data/tugas`.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring.

```
mkdir -p ~/labs/struktur-data/tugas
cd ~/labs/struktur-data/tugas
cp <path-repo>/modules/struktur-data/aset/lab/*.java .
javac *.java
java -Xmx256m Laporan 10000
java -Xmx256m Laporan 100000
```

Jalankan 100000 dengan sabar: bisa memakan puluhan detik.

## Yang harus dipenuhi
- `Omzet` dan `Pembeli unik` **tidak boleh berubah** dibanding sebelum perbaikan.
- Untuk 100000 transaksi, `Waktu omzet` dan `Waktu pembeli` masing-masing di bawah 1000 ms.
- Hanya `Laporan.java` yang diubah, dan hanya dua method `hitung...`.

## Tugas
1. Catat keluaran kedua ukuran di `catatan.md` (tabel: ukuran, omzet, pembeli, dua waktu).
2. Untuk tiap method, tulis pertanyaan apa yang diajukan loop-nya, dan perkirakan jumlah langkahnya.
3. Ubah satu method, compile, jalankan, catat. Baru ubah method kedua.
4. Tulis satu paragraf: struktur apa yang dipilih, mengapa, dan apa biayanya.

## Petunjuk (diberikan satu per satu)
- "Saat waktu dua ukuran dibandingkan, method mana yang tumbuh lebih dari sepuluh kali?"
- "Apa yang dicari, dan dengan penanda apa? Apakah Anda perlu value, atau hanya sudah atau belum?"
- "Apakah struktur itu perlu dibuat ulang untuk setiap transaksi?"
