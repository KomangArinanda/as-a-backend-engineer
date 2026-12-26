# Tugas mandiri (Lab 4.8, 4.16, dan 4.19)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/6-02` (dari Persiapan di `index.md`). Fungsi `nyala`, `mati`, `api` dan variabel `A`
harus terdefinisi. Folder `latihan` dari K1 sampai K6 sudah dihapus.

## Hasil akhir
Notifikasi dikirim di belakang layar lewat executor sendiri, log worker membawa `traceId`, dan
`SIGTERM` tidak membuang tugas. Plus `NOTIFIKASI.md`.

## Aturan yang harus berlaku
- Bean executor bernama `notifikasiExecutor`: core 2, max 4, queue 10, nama thread `notif-`,
  `CallerRunsPolicy`.
- `POST /pesanan` menjawab `202` cepat. `/pesanan/massal` juga cepat.
- Log `terkirim` dan log gagal membawa `traceId` request asalnya.
- Kegagalan kirim (`id=13`) tercatat `ERROR` dengan id-nya.
- Semua pesanan yang sudah `202` tetap terkirim walau aplikasi langsung menerima `SIGTERM`.
- Jangan mengubah `PengirimEmail`.

Flag `timeout-per-shutdown-phase` mempersempit waktu tambahan yang Spring berikan saat stop.
Tanpa flag itu, antrean bisa terkuras karena kebetulan dan `uji.sh` lolos walau setelanmu kurang.

## Langkah
1. **Lihat keadaan awal.** `uji.sh` diakhiri dengan `SIGTERM` ke aplikasi labmu.
  ```
  nyala --spring.lifecycle.timeout-per-shutdown-phase=100ms && sh $A/uji.sh $APP | tee sebelum.txt; mati
  ```
2. **Lab 4.8, background.** Buat konfigurasi executor dan pindahkan pengiriman ke method async.
   Jalankan lagi. Perhatikan baris `massal`.
3. **Kegagalan.** Pastikan `id=13` tidak hilang tanpa jejak.
4. **Lab 4.19, traceId.** Pasang `TaskDecorator`. Cek juga saat `CallerRunsPolicy` bekerja.
5. **Shutdown.** Buat antrean selamat.
6. **Buktikan.**
  ```
  nyala --spring.lifecycle.timeout-per-shutdown-phase=100ms && sh $A/uji.sh $APP | tee sesudah.txt; mati
  ```
7. **Lab 4.16, sizing.** Beban: 6 notifikasi per detik, rata-rata 500 ms, puncak 40 sekaligus.
   Hitung thread yang dibutuhkan dan waktu menguras antrean penuh, lalu bandingkan dengan konfigurasi
   di atas. Lihat angka nyata lewat `api /status` saat beban jalan.
8. **`NOTIFIKASI.md`** (kata sendiri), tiga bagian:
   - `## Hasil`: tabel sebelum, sesudah, dan penyebabnya.
   - `## Sizing`: hitunganmu, dan apa yang terjadi saat puncak.
   - `## Batas`: kapan tugas tetap bisa hilang, dan apa yang akan kamu lakukan.

`sesudah.txt` harus sama persis dengan ini:
```
cepat    status=202 cepat=ya
worker   thread-notif=1 traceId=1
gagal    status=202 log-error=1
massal   status=202 cepat=ya
pool     core=2 max=4
shutdown diterima=54 terkirim=54 tanpa-traceId=0
```

## Petunjuk khusus modul
- `massal` masih lambat: "Panggilan itu lewat proxy atau tidak?"
- `log-error=0`: "Siapa yang menerima exception dari method `void` async, dan apa isi pesannya?"
- `traceId=0`: "Di thread mana `decorate` dipanggil, dan di mana `Runnable`-nya jalan?"
- `tanpa-traceId` bukan nol: "Apa yang dilakukan `finally`-mu kalau worker-nya thread request?"
- `terkirim` kurang dari `diterima`: "Antrean diapakan saat shutdown? Cukupkah satu setelan?"
