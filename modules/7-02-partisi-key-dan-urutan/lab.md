# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/7-02` (dari Persiapan di `index.md`). Kafka lab dari 7-01 harus hidup. `A`, `kc`,
`nyala`, `mati`, `api`, `baca`, `partisi` harus terdefinisi. Jangan buka `aset/solusi/`: itu
acuan mentor. Jangan mengubah `order-events`: semua latihan memakai topik berawalan `lab-`.

## Hasil akhir
`KunciPemilih` yang lengkap (empat strategi), tabel bukti untuk dua pertanyaan (apa yang terjadi
saat partisi bertambah, dan key mana yang merata), dan `HASIL.md`. Topik `lab-*` sudah dihapus,
`order-events` tetap 3 partisi dan kosong.

## Aturan yang harus berlaku
| Strategi | Key record | Syarat |
|---|---|---|
| `order` | `orderId` | sudah ada di kode awal |
| `customer` | `customerId` | `uji.sh` mengukur satu partisi menampung 70% atau lebih |
| `customer-bucket` | `customerId#bucket`, bucket dari `orderId` (jumlah bucket tetap, kamu pilih) | partisi terbesar di bawah 40% |
| `null` | tanpa key | record benar-benar `null` |

## Langkah
1. **Keadaan awal.** `nyala && sh $A/uji.sh`. Catat baris mana yang `GAGAL` dan kenapa.
2. **Lengkapi `KunciPemilih`.** Tambahkan `customer` dan `customer-bucket` (bucket dari hash
   `orderId`, supaya event satu order tetap satu key). Jalankan `uji.sh` lagi.
3. **Distribusi.** Untuk tiap strategi, buat topik `lab-<strategi>` (3 partisi) dan kirim
   5.000 event lewat `/kirim`. Buat tabel: strategi, jumlah per partisi, persentase terbesar,
   rasio terbesar terhadap rata-rata. Cocokkan satu baris dengan `kafka-get-offsets`. Ubah jumlah
   bucket sekali, ukur ulang, dan tulis apa yang kamu pelajari.
4. **Menambah partisi.** Buat `lab-tambah` (3 partisi) dan kirim key `a1..a12` (nilai
   `v1`) lewat console producer. **Sebelum** menaikkan, hitung dengan `/partisi` partisi tiap key
   untuk 3 dan 6, dan tulis prediksi key mana yang pindah. Naikkan ke 6, kirim `v2`, bandingkan
   dengan keluaran `baca`. Ulangi pada `lab-tambah4` dengan kenaikan 3 ke 4. Coba menurunkan
   jumlah partisi dan catat pesan errornya.
5. **Urutan.** Kirim siklus order lewat `/urut` ke topik `lab-urut-order` (strategi `order`) dan
   `lab-urut-null` (strategi `null`), baca semuanya (3000 record) dengan `cek-urut.sh`. Pilih satu order dan
   tunjukkan partisi dan offset ketiga event-nya pada kedua topik.
6. **Paralelisme.** Jalankan empat consumer dalam satu group pada topik 3 partisi dan catat
   anggota yang menganggur. Lalu hitung: puncak 600 event per detik, satu instance memproses
   60 per detik. Berapa partisi minimal, dan berapa yang kamu pilih?
7. **`HASIL.md`** (kata sendiri), tiga bagian:
   - `## Pemetaan`: tabel key, partisi sebelum, sesudah (langkah 4), dan kesimpulan soal urutan.
   - `## Distribusi`: tabel langkah 3 dan strategi pilihanmu untuk `order-events`.
   - `## Keputusan`: key `order-events` dan alasannya; jumlah partisi dan hitungannya; apa yang
     kamu lakukan sebelum menaikkan partisi topik produksi yang sudah berisi event.
8. **Bersihkan.**
   Matikan aplikasi dulu (`mati`): producer di aplikasi yang masih jalan membuat ulang topik yang kamu hapus.
   ```
   mati
   kc kafka-topics.sh --delete --topic '(latihan|lab)-.*' --bootstrap-server kafka:9092
   kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group paralel
   sleep 5; kc kafka-topics.sh --list --bootstrap-server kafka:9092
   ```
   Penghapusan topik berjalan di latar belakang, jadi daftar bisa masih memuat topik itu sebentar.
9. **Periksa.** `sh $A/uji.sh` harus mencetak sepuluh baris `ok`.

## Petunjuk khusus modul
- `uji.sh` `GAGAL` di `customer`: "Apa yang dikembalikan `/kirim` ke `curl` saat strategi belum
  ada, dan di log aplikasi apa penyebabnya?"
- `customer-bucket` tidak merata: "Berapa key berbeda yang kamu hasilkan, dan berapa partisi?
  Apa yang terjadi pada satu key bila jumlah key sedikit?"
- Prediksi pindah partisi meleset: "Hitung hasil `murmur2` sudah `toPositive` lalu `%`. Pakai
  pembagi mana?"
- Producer aplikasi tidak melihat partisi baru: "Producer yang sedang jalan menyimpan apa tentang
  topik, dan sampai kapan?"
- `cek-urut.sh` untuk `null` memberi `mundur=0`: "Apa yang dijamin kalau mundur-nya nol, dan
  angka mana yang tidak bergantung pada partisi mana yang dibaca lebih dulu?"
