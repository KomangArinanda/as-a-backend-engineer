# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/kerja-tim`.

Anda bekerja berdua. `tim.git` adalah repository bersama (tiruan GitHub), `anda` adalah clone Anda, dan
`rekan` adalah clone rekan Anda. Pekerjaan rekan dijalankan oleh skrip; Anda bekerja di folder `anda`.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring. Jika mengandung spasi, apit seluruh path dengan
tanda kutip.

```
mkdir -p ~/labs/dasar/kerja-tim
cd ~/labs/dasar/kerja-tim
sh <path-repo>/modules/kerja-tim/aset/siapkan.sh
cd anda
sh kasir.sh 10000 3
```

Di dalam `kasir.sh`, `$1` dan `$2` adalah nilai pertama dan kedua yang diberikan kepada program atau fungsi,
dan `$(( ... ))` menghitung bilangan bulat. `if [ "$a" -ge 10 ]; then ...; else ...; fi` menjalankan bagian
pertama bila `a` lebih besar atau sama dengan 10.

## Bagian A: perubahan Anda
1. Buat branch `fitur-diskon` dari `main`.
2. Lengkapi **hanya** fungsi `hitung_diskon`. Coba dengan beberapa masukan, termasuk yang tepat di batas.
3. Lihat `git diff`, lalu commit dengan pesan yang menjelaskan isinya.
4. Ubah baris terakhir menjadi `echo "Terima kasih. Diskon Anda: $diskon"`. Commit terpisah.
5. Push branch: `git push -u origin fitur-diskon`.
6. Isi `../pr/deskripsi.md`. Periksa usulan Anda dengan `git log --oneline main..fitur-diskon` dan
   `git diff main...fitur-diskon`.

## Bagian B: meninjau pekerjaan rekan
```
cd ~/labs/dasar/kerja-tim
sh <path-repo>/modules/kerja-tim/aset/rekan.sh struk
cd anda
git fetch
git log --oneline main..origin/fitur-struk
git diff main...origin/fitur-struk
```
Coba programnya (`git switch fitur-struk`, jalankan, lalu kembali ke `fitur-diskon`). Tulis ulasan di
`../pr/ulasan.md`.

## Bagian C: main sudah berubah
```
cd ~/labs/dasar/kerja-tim
sh <path-repo>/modules/kerja-tim/aset/rekan.sh salam
cd anda
git switch fitur-diskon
git fetch
git merge origin/main
```
7. Selesaikan sehingga maksud Anda **dan** maksud rekan sama-sama berlaku. Jalankan program, lalu `git add kasir.sh` dan
   `git commit --no-edit`.
8. Push branch, lalu gabungkan PR (di GitHub ini berupa tombol; di lab Anda lakukan sendiri):
```
git switch main
git pull
git merge --no-ff fitur-diskon -m "Gabungkan fitur-diskon"
git push
```

## Bagian D: rapikan
9. Di branch baru `rapikan-diskon` dari `main`, beri nama pada angka batas dan persentase diskon. Keluaran
   program tidak boleh berubah. Commit, push, gabungkan ke `main` seperti langkah 8, lalu push.

## Petunjuk khusus modul
- `not a git repository`: "Anda sedang berada di folder mana?"
- Keluaran `Total bayar:` salah: "Masukan apa yang Anda coba, dan apa harapan Anda untuk masukan itu?"
- Masih ada `<<<<<<<`: "Bagian mana yang ditambahkan Git, dan mana yang Anda maksudkan sebagai isi?"
- Editor terbuka saat commit merge: gunakan `git commit --no-edit`.
