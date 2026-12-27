# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/6-05` (dari Persiapan di `index.md`). Fungsi bantu dan `A` harus terdefinisi. Folder
`latihan` dari K1 sampai K5 sudah dihapus.

## Hasil akhir
Job yang membatalkan order kedaluwarsa, mengembalikan stok, dan mencatat notifikasi. Aman dijalankan
dua instance, aman diulang, dan aman kalau dibunuh di tengah. Plus `JADWAL.md`.

## Aturan yang harus berlaku
- Order dibatalkan hanya kalau `status = 'NEW'` dan `expires_at` sudah lewat.
- Tiap pembatalan: stok produk bertambah `qty`, dan satu baris `notifications` (`order_id`,
  `kind = 'batal'`, `instance` dari `app.instance`). Tepat satu kali.
- Panggil `jeda.perOrder(id)` (bean `Jeda`, sudah ada) sesudah order dibaca dan sebelum diubah, di luar
  transaksi. Itu meniru pekerjaan lambat.
- Jadwal: `fixedDelay` dari `app.pembatalan.delay-ms` (default 2000).
- Kunci ShedLock bernama `batalkanOrderKedaluwarsa`, `lockAtMostFor` dari `app.pembatalan.lock-at-most` (di anotasi: `lockAtMostFor="${app.pembatalan.lock-at-most}"`, bukan `lockAtMostForString`)
  (default `30s`), `lockAtLeastFor` dari `app.pembatalan.lock-at-least` (default `1s`), memakai jam
  database.
- Jangan mengubah `Jeda`, `Detak`, dan `schema.sql`. Jangan menambah
  `spring.task.scheduling.pool.size` (bahan Break-it).

## Langkah
1. **Tulis job paling sederhana:** baca id, lalu ubah. Tanpa kunci.
2. **Buktikan.** `uji.sh` menyalakan dan mematikan instancemu sendiri dan me-reset data lab.
  ```
  susun && bash $A/uji.sh | tee sebelum.txt
  ```
3. **Kunci.** Pasang ShedLock. Jalankan lagi.
4. **Aman diulang.** Kalau baris `tumpang` atau `mati` masih salah, perbaiki data dan transaksinya.
5. **Bukti akhir.**
  ```
  susun && bash $A/uji.sh | tee sesudah.txt
  ```
6. **`JADWAL.md`** (kata sendiri), tiga bagian:
   - `## Hasil`: tabel sebelum, sesudah, dan penyebabnya.
   - `## Angka`: alasan nilai `lockAtMostFor`, `lockAtLeastFor`, dan jadwalmu.
   - `## Batas`: kapan job masih bisa jalan ganda, dan bagaimana kamu tahu kalau ia tidak jalan.

`uji.sh` makan kurang lebih satu menit. `sesudah.txt` harus sama persis dengan ini:
```
dua      batal=200 stok-kembali=200 notif=200 ganda=0
lain     belum-kedaluwarsa=50 paid=50
kunci    dipegang-saat-job=ya
tumpang  batal=200 stok-kembali=200 notif=200 ganda=0 pelaku=2
mati     sebagian=ya konsisten=ya
pulih    batal=200 stok-kembali=200 notif=200 ganda=0
ulang    batal=200 stok-kembali=200 notif=200 ganda=0
```
`tumpang` sengaja memberi kunci umur 1 detik, jadi dua instance benar-benar bekerja bersamaan.
Kalau ada baris aneh, baca `uji-a.log` dan `uji-b.log` (berisi fase terakhir saja).

## Petunjuk khusus modul
- Semua angka 0: "Siapa yang menyalakan jadwal?"
- `notif` lebih dari 200: "Kalau dua instance membaca daftar yang sama, apa yang mencegah yang kedua?"
- `dipegang-saat-job=tidak`: "Kunci itu disimpan di mana, dan memakai jam siapa?"
- `sebagian=tidak`: "Kapan pekerjaanmu di-commit?"
- `konsisten=tidak`: "Apa yang tersimpan kalau proses mati di antara dua perintahmu?"
