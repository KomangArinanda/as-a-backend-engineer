# Break-it: pengisian mendadak lambat

**Sabotase** dijalankan sesudah `J1` sampai `J6` lulus. Anda akan menjalankan skrip yang mengubah sesuatu di
lab. Jangan membaca isi skripnya.

## Sabotase
Ambil angka awal, rusak, lalu ambil lagi. Kelasnya berbeda agar kursinya masih kosong.

    nyala
    beban 100 20 181 20
    beban 100 20 201 20
    bash $A/rusak.sh 1
    beban 100 20 221 20

Baris `beban` pertama hanya pemanasan: aplikasi yang baru menyala lebih lambat. Jadikan baris kedua angka awal.
Skrip mencetak `selesai (1)`. Pada uji kami `p95` naik dari kurang lebih 100 sampai 200 menjadi lebih dari 1.000
milidetik dan `throughput` turun menjadi belasan request per detik. Angka Anda bisa berbeda. Semua jawaban
tetap 200.

## Tugas
Jawab sebelum memperbaiki:
1. Janji mana yang terlanggar, dan janji mana yang masih terjaga? Buktikan dengan `bash $A/uji.sh`.
2. Waktu sebuah request habis di mana? Kumpulkan bukti **selagi beban berjalan** (jalankan `beban` di
   latar belakang dengan `&`, lalu periksa). Jangan menebak dari nama skrip.
3. Tulis dugaan, bukti yang menguatkan, dan bukti yang membantah dugaan lain (aplikasi, pool, database).
4. Di `RANCANGAN.md` bagian mode kegagalan, tambahkan baris untuk kejadian ini: cara mengetahuinya sebelum
   mahasiswa mengeluh.

## Pemulihan lab

    bash $A/rusak.sh pulih
    beban 100 20 241 20

`p95` kembali seperti sebelum dirusak. Bila kelas yang dipakai sudah penuh, pakai nomor kelas lain.

## Catatan mentor (jangan dibacakan)
Skrip menambah trigger pada tabel `pendaftaran` yang membuat tiap `INSERT` tertidur sekitar 0,3 detik di dalam
transaksi. Kunci baris kelas ikut tertahan selama itu. Bukti yang tersedia: `pg_stat_activity` menampilkan
`wait_event` `PgSleep` pada `INSERT`; `EXPLAIN ANALYZE` pada `INSERT` (bungkus dengan `BEGIN` dan `ROLLBACK`)
menampilkan waktu trigger; `pg_trigger` mendaftar trigger. Jawaban baik menyimpulkan bahwa memperbesar pool atau
menambah server tidak menyentuh sebab. Petunjuk berjenjang: (1) "Lihat apa yang sedang dikerjakan database."
(2) "Kolom `wait_event` di `pg_stat_activity` berkata apa?" (3) "Periksa trigger pada tabel itu."
