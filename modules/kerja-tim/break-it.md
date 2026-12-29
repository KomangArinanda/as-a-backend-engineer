# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis.

## Skenario 1: "Kemarin sudah saya kirim"
- **Prasyarat:** tugas mandiri selesai.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/kerja-tim
  sh <path-repo>/modules/kerja-tim/aset/rusak.sh 1
  cd breakit/1/rekan
  cat daftar-harga.txt
  ```
  Ceritakan: "Anda bekerja di `anda`, rekan di `rekan`. Rekan berkata: kemarin saya menaikkan harga kopi
  menjadi 6000 dan sudah push. Hari ini harganya lama lagi."
- **Gejala:** daftar harga memuat `Kopi susu 5000`.
- **Petunjuk 1 (penuntun):** Apakah commit rekan ada di riwayat? Lihat `git log --oneline --graph`.
- **Petunjuk 2 (arah):** Temukan commit merge, lalu `git show --remerge-diff <hash merge>` (perlu Git yang
  cukup baru; alternatif: `git diff <hash merge>^2 <hash merge>`).
- **Akar masalah:** saat menyelesaikan conflict, isi berkas ditulis hanya dengan versi Anda. Commit rekan
  tetap ada di riwayat, tetapi isinya tidak terbawa ke hasil merge, dan hasil itu sudah di-push.
- **Perbaikan benar:** commit baru yang memuat kedua maksud, tanpa menulis ulang riwayat:
  ```
  cd ~/labs/dasar/kerja-tim/breakit/1/anda
  printf 'Nasi uduk 10000\nKopi susu 6000\nTeh 3000\n' > daftar-harga.txt
  git commit -am "Kembalikan kenaikan harga kopi"
  git push
  git -C ../rekan pull
  cat ../rekan/daftar-harga.txt
  ```
  **Bukan perbaikan:** `git push --force`, atau `git revert` pada commit merge tanpa memahami akibatnya.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/kerja-tim
  sh <path-repo>/modules/kerja-tim/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Apa yang Anda periksa sebelum meng-commit hasil penyelesaian conflict?"

## Skenario 2: "Padahal diff-nya bersih"
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/dasar/kerja-tim
  sh <path-repo>/modules/kerja-tim/aset/rusak.sh 2
  cd breakit/2/anda
  cat bayar.sh
  git diff HEAD^1 HEAD
  ```
  Ceritakan: "PR `fitur-bayar` sudah ditinjau dan digabungkan. Hari ini penyedia pembayaran mengirim surel:
  kunci `KUNCI-PALSU-LATIHAN-5521` milik Anda terbaca di repository tim."
- **Gejala:** `bayar.sh` dan diff gabungan tidak memuat kunci itu.
- **Petunjuk 1 (penuntun):** Diff membandingkan dua keadaan. Ada berapa keadaan di antaranya?
- **Petunjuk 2 (arah):** `git log --all --oneline -S"KUNCI-PALSU-LATIHAN-5521"`, lalu `git show` hasilnya.
- **Akar masalah:** kunci di-commit di branch, lalu dihapus pada commit berikutnya. Diff akhir bersih,
  tetapi commit lama ikut digabungkan dan di-push, sehingga siapa pun yang clone bisa membacanya.
- **Perbaikan benar:** (1) lebih dulu **ganti kuncinya** di layanan pemberi kunci dan beri tahu tim; yang
  sudah terkirim dianggap bocor. (2) Simpan kunci baru di berkas yang diabaikan:
  ```
  cd ~/labs/dasar/kerja-tim/breakit/2/anda
  echo "kunci.env" > .gitignore
  git add .gitignore
  git commit -m "Abaikan berkas kunci"
  git push
  echo "KUNCI_BAYAR=KUNCI-BARU-LATIHAN" > kunci.env
  git status --short
  ```
  Riwayat lama masih memuat kunci lama; setelah diganti, kunci itu tidak berguna lagi. Menulis ulang
  riwayat di luar cakupan modul dan tidak menarik salinan yang sudah diambil orang.
  **Bukan perbaikan:** menghapus baris lalu commit lagi, atau menghapus branch `fitur-bayar` saja.
- **Pemulihan lab:**
  ```
  cd ~/labs/dasar/kerja-tim
  sh <path-repo>/modules/kerja-tim/aset/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Apa yang Anda periksa sebelum push pertama sebuah branch?"

`pulih` tidak menghapus apa pun: folder `breakit` diganti nama menjadi `breakit-selesai-<angka>`.
