# Review hasil

Dijalankan dari `~/labs/dasar/kerja-tim/anda` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Bersih, di `main` | `git status --short --branch` | hanya `## main...origin/main` |
| Branch kerja | `git branch --merged main` | memuat `fitur-diskon` dan `rapikan-diskon` |
| Commit terbaca | `git log --oneline` | pesan menjelaskan isi; diskon dan salam terpisah |
| Sudah di remote | `git rev-parse main origin/main` | dua hash sama |
| Diskon di bawah batas | `sh kasir.sh 10000 1` | `Total bayar: 10000` |
| Diskon tepat di batas | `sh kasir.sh 10000 5` | `Total bayar: 45000` |
| Diskon di atas batas | `sh kasir.sh 20000 3` | `Total bayar: 54000` |
| Conflict selesai benar | `sh kasir.sh 20000 3` | baris akhir memuat `sampai jumpa` dan `6000` |
| Tanpa sisa penanda | `git grep -nE '^(<<<<<<<\|=======\|>>>>>>>)'` | tidak ada keluaran |
| Deskripsi PR | `cat ../pr/deskripsi.md` | judul, isi perubahan, alasan, cara mencoba terisi |
| Ulasan | `cat ../pr/ulasan.md` | cocokkan dengan `petunjuk-mentor.md`; ada keputusan |
| Nama angka | `cat kasir.sh` | batas dan persentase diskon punya nama |

Di dalam tabel, `\|` ditulis `|` saat diketik.

Reviewer juga bertanya: apa beda PR dan `git pull`, mengapa Anda memilih isi itu saat conflict, dan satu
komentar ulasan mana yang paling penting.
