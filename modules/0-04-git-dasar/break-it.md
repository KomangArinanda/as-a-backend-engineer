# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis.

## Skenario 1: "Kuncinya ada di tangan orang lain"
- **Prasyarat:** tugas mandiri selesai.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-04
  sh <path-repo>/modules/0-04-git-dasar/aset/rusak.sh 1
  cd breakit/1
  git clone gudang.git teman
  ls teman
  ```
  Ceritakan: "Folder `kerja` milik Anda, `gudang.git` remote bersama, dan `teman` adalah apa yang diterima
  anggota baru. Anda yakin sudah meminta Git mengabaikan berkas kunci pembayaran."
- **Gejala:** `ls teman` memuat `kunci-pembayaran.txt`, padahal `cat teman/.gitignore` menyebut berkas itu.
- **Petunjuk 1 (penuntun):** Kapan berkas itu pertama kali masuk riwayat, dan kapan diabaikan?
- **Petunjuk 2 (arah):** Bandingkan `git log --oneline -- kunci-pembayaran.txt` dengan `git log --oneline`.
- **Akar masalah:** kunci sudah di-commit sebelum ditulis di `.gitignore`. `.gitignore` tidak berlaku untuk
  berkas yang sudah dilacak, dan commit itu sudah di-push.
- **Perbaikan benar:** (1) katakan dan lakukan lebih dulu: **ganti kuncinya** di layanan pemberi kunci,
  karena yang sudah terkirim harus dianggap bocor; di lab cukup menulis nilai baru. (2) Berhenti
  melacaknya dan kirim perbaikannya:
  ```
  cd ~/labs/dasar/0-04/breakit/1/kerja
  git rm --cached kunci-pembayaran.txt
  git commit -m "Berhenti melacak berkas kunci"
  git push
  echo "KUNCI-BARU-LATIHAN" > kunci-pembayaran.txt
  git status --short
  git log --oneline -- kunci-pembayaran.txt
  ```
  `git rm --cached` mengeluarkan berkas dari pencatatan tanpa menghapusnya dari folder. `status` kosong.
  `log` masih memuat dua commit: kunci lama **tetap terbaca** di riwayat, misalnya dengan
  `git show <hash commit "Tambah daftar harga">:kunci-pembayaran.txt`. Menulis ulang riwayat ada di luar
  cakupan modul dan tidak menarik kembali salinan yang sudah diambil orang.
  **Bukan perbaikan:** menghapus berkas lalu commit dan menganggap masalah selesai; menghapus folder `.git`.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-04
  sh <path-repo>/modules/0-04-git-dasar/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Apa yang Anda baca sebelum setiap commit agar ini ketahuan lebih awal?"

## Skenario 2: "Kiriman ditolak"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/0-04
  sh <path-repo>/modules/0-04-git-dasar/aset/rusak.sh 2
  cd breakit/2/kerja
  git push
  ```
  Ceritakan: "Anda baru menambah ucapan terima kasih dan ingin mengirimnya."
- **Gejala:** `! [rejected]        main -> main (fetch first)` dan `error: failed to push some refs`.
- **Petunjuk 1 (penuntun):** Menurut pesan itu, apa yang ada di remote tetapi tidak ada pada Anda?
- **Petunjuk 2 (arah):** Perintah mana yang membawa commit dari remote ke komputer Anda?
- **Akar masalah:** teman sudah push lebih dulu. Menerima push Anda apa adanya akan membuang commit-nya.
- **Perbaikan benar:**
  ```
  git pull --no-rebase --no-edit
  git log --oneline --graph
  cat daftar-harga.txt
  sh kasir.sh
  git push
  ```
  `--no-rebase` menyatakan penggabungan dilakukan dengan merge; `--no-edit` memakai pesan bawaan tanpa
  membuka editor. `log` memuat commit teman, commit Anda, dan satu commit merge. `daftar-harga.txt` memuat
  `Es teh 5000`, program mencetak `Terima kasih`, dan push diterima. **Bukan perbaikan:**
  `git push --force`, yang menghapus commit teman dari remote.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/0-04
  sh <path-repo>/modules/0-04-git-dasar/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Kapan sebaiknya Anda menjalankan `git pull` saat bekerja berdua?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
