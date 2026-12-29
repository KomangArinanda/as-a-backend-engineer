# Review hasil

Dijalankan dari `~/labs/dasar/0-04/kasir` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Repository bersih | `git status --short` | tidak ada keluaran |
| Riwayat jelas | `git log --oneline` | minimal empat commit, pesannya menjelaskan isi |
| Berkas dilacak | `git ls-files` | `.gitignore`, `daftar-harga.txt`, `kasir.sh` saja |
| Rahasia tidak pernah masuk | `git log --all --oneline -- kata-sandi.txt kasir.log` | tidak ada keluaran |
| Berkas tetap ada | `ls kata-sandi.txt kasir.log` | keduanya tampil |
| Pola bekerja | `git check-ignore -v kata-sandi.txt kasir.log` | dua baris yang menunjuk `.gitignore` |
| Menu dari branch masuk | `git log --all --oneline -S"Kopi 8000"` | satu commit |
| Branch di-merge | `git branch --merged main` | memuat `menu-baru` (bila belum dihapus) dan `main` |
| Remote terpasang | `git remote -v` | `origin` menunjuk `kasir-gudang.git` |
| Tiga tempat sama | `git rev-parse main origin/main` | dua hash sama |
| | `git -C ../kasir-gudang.git rev-parse main` | hash yang sama |
| | `git -C ../kasir-rumah rev-parse main` | hash yang sama |
| Program jalan | `sh kasir.sh` | daftar harga lalu `Terima kasih` |

Reviewer juga bertanya: apa beda `git add` dan `git commit`, mengapa `.gitignore` ikut di-commit, dan apa
yang terjadi bila komputer rusak sebelum `git push`.
