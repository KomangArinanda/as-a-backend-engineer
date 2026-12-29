# Review hasil

Dijalankan sesudah mentee selesai, dari folder proyek dengan `. $A/bantu.sh` sudah dimuat. Tabel hanya
membaca berkas. Berkas ini hanya untuk mentor.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Enam bagian rancangan | `grep -cE '^## [1-6]\.' RANCANGAN.md` | `6` |
| Estimasi diisi | `grep -cE 'double .*= 0;' Estimasi.java` | `0` |
| Baris kegagalan | `sed -n '/^## 5/,/^## 6/p' RANCANGAN.md \| grep -c '^\|'` | `6` atau lebih (termasuk dua baris kepala tabel) |
| ADR lengkap | `grep -cE '^## (Konteks\|Keputusan\|Alternatif\|Konsekuensi\|Risiko)' ADR.md` | `5` |
| Judul ADR diisi | `grep -c '<keputusan>' ADR.md` | `0` |
| Keadaan awal dicatat | `grep -c 'gagal$' sebelum.txt` | `6` |
| Janji lulus | `grep -c 'lulus$' sesudah.txt` | `6` |

## Uji perilaku (menulis, hanya di database lab)

    nyala
    bash $A/uji.sh

Semua `J1` sampai `J6` wajib `lulus`.

## Kunci estimasi (hanya mentor)

    post_rata_rata=65.3
    puncak_total=980
    penyimpanan_mb=89.6
    bandwidth_mb_per_detik=15.7
    bersamaan=49

Rumus: POST rata-rata = 8.000 x 0,7 x 7 / 600. Puncak = POST rata-rata x 3 x (1 + 4). Penyimpanan =
8.000 x 7 x 8 x 200 byte. Bandwidth = POST rata-rata x 3 x 4 x 20.000 byte. Bersamaan = puncak x 0,05.

## Rubrik rancangan
Cukup bila: mutu berangka; tiap data punya satu pemilik; `terisi` diputuskan di database, bukan di cache;
minimal satu kegagalan "request diulang" dan satu "database lambat atau mati"; ADR menolak microservices dan
antrean untuk tahap ini dengan alasan dari angka (puncak ratusan request per detik, satu tim, satu transaksi)
dan menyebut fakta yang akan mengubahnya. Jawaban lain diterima bila alasannya memakai angka.

Tahap 7: mentee harus menyebut bahwa satu laptop dengan database dibatasi setengah CPU, tanpa GET, tanpa
jaringan, dan beban singkat, tidak membuktikan kapasitas puncak. Bukti untuk batas pertama misalnya
`pg_stat_activity`, pemakaian CPU, atau antrean pool.

## Contoh acuan untuk `ambil` (hanya mentor)
Urutannya: kunci baris kelas (`SELECT kuota, terisi ... FOR UPDATE`), kosong berarti `TIDAK_ADA`; sudah ada
pendaftaran berarti `SUDAH`; `terisi >= kuota` berarti `PENUH`; lalu `INSERT` dan `UPDATE terisi`. Ditambah
unique index `(mahasiswa, kelas_id)` di `sql/tambahan.sql`. Acuan ini lulus `J1` sampai `J6`. Tanpa
`FOR UPDATE`, `J1`, `J2`, dan `J3` gagal saat diuji.
