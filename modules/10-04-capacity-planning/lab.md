# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja
`~/labs/track10/10-04/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`,
`mati`, `pm` harus terdefinisi.

## Gambaran tugas
Toko kampus akan mengadakan promo. Anda memperkirakan beban, menguji aplikasi,
membandingkan hasilnya, mencari bottleneck, lalu membuktikan perbaikannya.

Asumsi promo: 200.000 pengguna per hari, masing-masing 30 request, puncak 3 kali
rata-rata, kapasitas dipakai paling banyak 70%, dan 20.000 pesanan per hari.
Target mutu: tidak ada request gagal dan p99 di bawah 500 milidetik.

| Berkas | Tugas |
|---|---|
| `Estimasi.java` | isi ISI 1 sampai ISI 4, ganti dua angka hasil ukur |
| `HASIL.md` | catatan Anda |

## Bekal sebelum mengisi
- `_` pada angka Java hanya pemisah ribuan: `200_000` berarti 200000.
- `java Estimasi.java` langsung mengompilasi dan menjalankan satu berkas.
- `java -Xmx128m Beban.java serentak=N detik=N`. *Serentak* adalah banyak request
  yang dijaga berlangsung bersamaan. `-Xmx128m` membatasi memori.
- `pg_total_relation_size('tabel')` = byte yang dipakai tabel beserta index-nya.
- Ukuran pool diatur variabel `POOL` sebelum `nyala`.

## Langkah
1. **Ukur byte.** Jalankan, lalu masukkan kedua angka ke `Estimasi.java`:
   ```
   pm -At -c "select pg_total_relation_size('pesanan') / count(*) from pesanan"
   nyala
   curl -s -o /dev/null -w 'badan=%{size_download}\n' localhost:59040/api/produk/500
   mati
   ```
2. **Hitung estimasi.** Isi keempat baris ISI, lalu `java Estimasi.java`.
   Catat di `## Estimasi` beserta asumsinya.
3. **Uji pool bawaan.** `nyala`, warm-up dengan
   `java -Xmx128m Beban.java serentak=10 detik=5 > /dev/null`, lalu:
   ```
   for c in 5 10 20 40; do echo "serentak=$c"; java -Xmx128m Beban.java serentak=$c detik=10; done
   ```
   Tulis tabel di `## Hasil uji`: serentak, throughput, rata-rata, p99, antrean.
   Untuk tiap baris kalikan throughput dengan rata-rata (dalam detik) dan
   bandingkan dengan `serentak`.
4. **Temukan bottleneck.** Di `## Bottleneck`, tulis bagian mana yang penuh, dua
   bukti angkanya, dan mengapa CPU bukan penyebabnya (lihat juga
   `docker stats --no-stream` dari terminal kedua saat uji berjalan).
5. **Perbaiki dan buktikan.** Hitung ukuran pool dari hukum Little untuk
   kapasitas yang dibutuhkan, coba dengan `export POOL=<angka>; nyala`, warm-up,
   lalu uji `serentak` 40. Bila hasil ukur belum mencapai target, naikkan sedikit
   dan ulangi. Sesudahnya `unset POOL; mati`.
6. **Headroom.** Di `## Headroom`, tulis kapasitas terukur, beban puncak
   perkiraan, persentase pemakaian, dan satu asumsi yang paling Anda ragukan.

Angka acuan di mesin uji (Anda bisa berbeda): estimasi `69`, `208`, `298`,
sekitar 54 KB per detik dan 0,66 GB per tahun. Pool 5 berhenti di kurang lebih
96 request per detik; pool 15 sekitar 290 (masih di bawah 298); pool 20 sekitar
320 sampai 380. Jangan tunjukkan ke mentee sebelum ia mengukur sendiri.

## Petunjuk khusus modul
- Hasil estimasi 0: "Baris ISI mana yang masih berisi 0?"
- Kapasitas lebih kecil dari puncak: "70% dari angka berapa yang sama dengan puncak?"
- Sulit menemukan bottleneck: "Berapa `koneksi_aktif_puncak`, dan berapa yang menunggu?"
- Pool hitungan teori belum cukup: "Apa yang terjadi di luar 0,05 detik query?"
