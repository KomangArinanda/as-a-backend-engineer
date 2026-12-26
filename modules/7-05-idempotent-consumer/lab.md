# Tugas mandiri (Lab 6.8, 6.16, dan percobaan idempotensi)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/spring/7-05` (dari
Persiapan di `index.md`). Kafka lab dari 7-01 dan PostgreSQL dari 3-01 harus hidup. `A`, `kc`, `pe`, `nyala`, `mati`,
`api`, `buat`, `kirim`, `ganda`, `grup`, `hitung`, `hasil`, `kosong` harus terdefinisi. Jangan buka `aset/solusi/`: itu
acuan mentor. Jangan mengubah `order-events`: semua latihan memakai topik berawalan `lab-`. Variasi diberikan lewat
argumen `nyala` (mis. `--lab.dedup=unique`), bukan dengan mengedit `application.properties`, sampai langkah 7.

## Hasil akhir
Consumer `PemrosesPesanan` memanggil `PemrosesEvent.proses`, yang menyisipkan `processed_event` dengan `ON CONFLICT DO
NOTHING` dan menulis `fulfillment` dalam satu transaksi, lalu `acknowledge()` sesudah method kembali. `lab.dedup=unique`
ada di `application.properties`. Lima tabel bukti (duplikasi, dedup, celah, retensi, alami) di `HASIL.md`. Topik `lab-*`
dan grup `g-*` sudah dihapus, tabel lab kosong, `PRIMARY KEY` `processed_event` utuh, dan `app.log` kecil.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Kunci dedup | `(consumer_group, event_id)`, `event_id` dari `eventId` amplop, kolom `uuid` |
| Penjaga | `INSERT ... ON CONFLICT (consumer_group, event_id) DO NOTHING`, jumlah baris yang menentukan |
| Transaksi | `@Transactional` di `PemrosesEvent.proses`, dedup dan efek di dalamnya, tanpa `REQUIRES_NEW` |
| Ack | `acknowledge()` hanya di `PemrosesPesanan`, sesudah `layanan.proses(e)` |
| Konfigurasi | `lab.dedup=unique` di `application.properties`, tanpa Redis |
| Berkas bantu | `JejakLab`, `HasilController`, dan `ProduserController` tidak diubah |

## Langkah
1. **Keadaan awal.** `nyala > /dev/null; mati; sh $A/uji.sh` (kurang lebih tiga menit). Catat baris `GAGAL` dan
   kenapa. Konfigurasi akhir belum ada, jadi beberapa baris pasti gagal.
2. **Lab 6.8, duplikasi tanpa dedup (K1).** Ulangi tiga percobaan K1 (`crash.sh` sesudah commit, sebelum commit,
   dan `ganda`). Tabel `## Duplikasi`: percobaan, `ganda` (pengiriman), `fulfillment`, `order_unik`, `total_amount`, dan
   uang berlebih (`total_amount` dikurangi 410000 untuk dua percobaan pertama). Satu kalimat: kenapa percobaan
   `sebelum` tidak menggandakan efek.
3. **Tulis dedup (K2).** Isi `catatJikaBaru` di `DedupRepo` dan `case "unique"` di `PemrosesEvent`. Ulangi `crash.sh`
   sesudah commit dengan `--lab.dedup=unique`. Tabel `## Dedup`: `fulfillment`, `dedup`, jumlah `DEDUP duplikat`, dan
   kolom baru: apakah `ganda` pengiriman masih 1 (ya, dan kenapa itu tidak masalah).
4. **Lab 6.16, cari celah (K3, K4).** Lakukan empat percobaan dan tulis tabel `## Celah`: kolom percobaan, `fulfillment`,
   `dedup`, `MASUK`, penyebab, dan perbaikannya. Percobaan: (a) `terpisah` dengan `--lab.gagal-order=o-00003`, (b) `unique`
   dengan `--lab.gagal-order=o-00003`, (c) `cek-dulu` lawan `unique` pada satu order dikirim ke dua partisi, (d) `cek-dulu`
   setelah `PRIMARY KEY` dihapus. Kembalikan `PRIMARY KEY` sesudahnya. Satu paragraf: dari semua celah, mana yang diam-diam
   (tanpa `ERROR`) dan kenapa itu paling berbahaya.
5. **Retensi (K5).** Jalankan percobaan replay K5 (reset offset, hapus dedup, reset lagi). Tabel `## Retensi`: tahap,
   `fulfillment`, `dedup`. Lalu tentukan retensi dedup untuk topik 7 hari dengan redrive DLQ sampai 3 hari: tulis
   angkanya, alasannya, dan `DELETE` berbatch yang kamu pakai.
6. **Alami (K6).** Ulangi percobaan K6. Tabel `## Alami`: percobaan, `status_pesanan` per status, `fulfillment`. Satu
   kalimat: kenapa penimpaan status mundur dan apa predikat yang mencegahnya.
7. **Konfigurasi akhir.** Tambah `lab.dedup=unique` ke `application.properties`, kompilasi (`nyala`), dan jalankan consumer
   tanpa argumen `--lab.dedup`: baris `MASUK mode=unique` harus muncul di `app.log`.
8. **`HASIL.md`** (kata sendiri), lima bagian tadi. Tambahkan satu paragraf: apa yang sekarang dijamin consumer-mu (efek
   sekali di database), apa yang tidak (efek ke sistem luar seperti HTTP atau email, 7-09) dan apa yang diserahkan ke 7-06
   (event yang gagal terus dan DLQ) dan 7-07 (uji otomatis).
9. **Bersihkan.**
   ```
   mati; rm -f app.log uji-app.log diproses.txt
   kosong
   kc kafka-topics.sh --delete --topic 'lab-.*' --bootstrap-server kafka:9092
   for g in $(kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --list | grep '^g-'); do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
   sleep 5; kc kafka-topics.sh --list --bootstrap-server kafka:9092
   ```
   Hapus juga topik atau grup lain yang kamu buat. Penghapusan topik berjalan di latar belakang.
10. **Periksa.** `nyala > /dev/null; mati; sh $A/uji.sh` harus mencetak sembilan baris `ok`.

## Petunjuk khusus modul
- `fulfillment=21` padahal sudah `unique`: "Baris `MASUK mode=` di `app.log` menyebut mode apa, dan dari mana nilainya?"
- `UnsupportedOperationException` atau `dedup=0`: "Siapa yang memanggil `catatJikaBaru`, dan apa yang
  dikembalikannya untuk event pertama?"
- `crash.sh` menghasilkan `ganda=0`: "`crash-titik` yang mana, dan kapan `diproses.txt` ditulis dibanding commit?"
- Event gagal tidak bisa diproses ulang walau penyebabnya sudah diperbaiki: "Apakah `processed_event` memuat `eventId`-nya, dan
  siapa yang menulisnya?"
- `MASUK` selalu 2 pada `cek-dulu`: "Apakah dua thread benar-benar berjalan bersamaan (`--lab.concurrency`, partisi
  tujuan salinan), dan berapa `--lab.jeda-ms`?"
- `ALTER TABLE ... ADD PRIMARY KEY` gagal: "Apakah ada pasangan kembar yang masih tersisa? `TRUNCATE processed_event` dulu."
- `app gagal start`: "Apakah database hidup, dan `DB_PORT` serta `DB_PASSWORD` terisi di terminal ini?"
