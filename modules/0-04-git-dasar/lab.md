# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/0-04`.

## Hasil akhir
Program kasir menjadi repository dengan riwayat yang jelas, tanpa berkas rahasia, punya remote lokal
`kasir-gudang.git`, dan sudah dikerjakan dari dua folder: `kasir` dan `kasir-rumah`.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring. Jika mengandung spasi, apit seluruh path dengan
tanda kutip.

```
mkdir -p ~/labs/dasar/0-04
cd ~/labs/dasar/0-04
sh <path-repo>/modules/0-04-git-dasar/aset/siapkan.sh
cd kasir
sh kasir.sh
```

Skrip membuat folder `kasir` berisi: `kasir.sh` (program yang menampilkan daftar harga),
`daftar-harga.txt`, `kata-sandi.txt` (rahasia **palsu**, anggap asli), dan `kasir.log` (berkas
sementara). Anda tidak perlu memahami isi program; `sh kasir.sh` menjalankannya.

## Aturan yang harus berlaku di akhir
- `kata-sandi.txt` dan `kasir.log` tetap ada di folder `kasir`, tetapi tidak pernah ada di commit mana pun.
- Ada `.gitignore` yang ter-commit.
- Riwayat `main` berisi minimal empat commit dengan pesan yang menjelaskan isinya.
- Harga `Kopi 8000` dibuat di branch `menu-baru`, lalu di-merge ke `main`.
- Baris `echo "Terima kasih"` di akhir `kasir.sh` ditulis dan di-commit dari `kasir-rumah`.
- `kasir`, `kasir-rumah`, dan `kasir-gudang.git` berakhir pada commit yang sama.

## Langkah
1. Jadikan `kasir` sebuah repository dengan branch `main`, lalu atur nama dan email untuk repository ini.
2. Sebelum `git add` yang pertama, tentukan berkas mana yang tidak boleh dicatat. Periksa dengan `git status`.
3. Buat commit pertama, lalu commit `.gitignore` bila belum ikut.
4. Tambahkan menu di branch `menu-baru`. Lihat perubahannya dengan `git diff` sebelum commit, lalu merge.
5. Buat bare repository `../kasir-gudang.git`, jadikan remote, dan push.
6. Clone menjadi `../kasir-rumah`, atur nama dan email, ubah `kasir.sh`, commit, dan push.
7. Kembali ke `kasir`, ambil perubahannya, jalankan `sh kasir.sh`.
8. Tambah satu harga lagi di `kasir`, commit, push, lalu samakan `kasir-rumah`.

## Petunjuk khusus modul
- `not a git repository`: "Anda sedang berada di folder mana? Di mana `.git` berada?"
- `Author identity unknown`: "Pengaturan tadi dibuat untuk repository yang mana?"
- `kata-sandi.txt` muncul di `git status`: "Berkas apa yang memberi tahu Git untuk mengabaikan sesuatu?"
- Rahasia sudah telanjur ter-commit dan belum di-push: karena ini latihan, mulai ulang dari folder `kasir`
  yang baru (ganti nama folder lama, jalankan `siapkan.sh` lagi) dan bahas mengapa commit baru saja
  tidak cukup.
- `src refspec main does not match any`: "Apakah sudah ada commit? Apa nama branch Anda?"
