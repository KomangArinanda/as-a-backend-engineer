# Permintaan: pengisian KRS daring

**KRS** adalah daftar kelas yang diambil mahasiswa untuk satu semester. Bagian akademik meminta sistem baru.

## Cerita dari bagian akademik
"Pengisian dibuka hari Senin pukul 08.00. Semua orang ingin kelas favorit, jadi semuanya masuk bersamaan.
Tahun lalu ada kelas berkapasitas 40 yang terisi 57. Ada mahasiswa yang menekan tombol dua kali lalu
kelasnya tercatat ganda. Ada juga yang tidak tahu apakah pilihannya tersimpan."

## Angka untuk estimasi
| Hal | Angka |
|---|---|
| mahasiswa aktif | 8.000 |
| yang masuk pada 10 menit pertama | 70% |
| kelas yang dipilih tiap mahasiswa | 7 (satu POST per kelas) |
| perbandingan GET dan POST | 4 GET untuk tiap 1 POST |
| puncak dibanding rata-rata jendela | 3 kali |
| ukuran satu baris pendaftaran | 200 byte (belum termasuk index) |
| data disimpan | 8 semester, semua mahasiswa memilih tiap semester |
| ukuran jawaban satu GET daftar kelas | 20.000 byte |
| lama satu request diproses (sasaran) | 0,05 detik |

## Janji sistem
- **J1** Jumlah peserta sebuah kelas tidak pernah melebihi kuotanya.
- **J2** Seorang mahasiswa tidak pernah tercatat dua kali di kelas yang sama.
- **J3** Angka `terisi` sebuah kelas selalu sama dengan jumlah pendaftarnya.
- **J4** Mengulang permintaan untuk kelas yang sudah diambil dijawab 200 (`sudah`), bukan galat.
- **J5** Kelas penuh dijawab 409. Kelas yang tidak ada dijawab 404.
- **J6** Pada beban lab (600 request, 40 bersamaan) tidak ada galat server, dan p95 di bawah 1 detik.

## Di luar lingkup irisan yang Anda bangun
Login, prasyarat mata kuliah, batas SKS, jadwal bentrok, pembatalan, dan tampilan. Semuanya tetap boleh Anda
bahas di rancangan.
