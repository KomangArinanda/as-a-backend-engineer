# Break-it

Hanya di folder lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah
lolos review hasil. Jangan beri tahu mentee isi `aset/rusak.sh` sebelum ia mendiagnosis.

## Skenario 1: "Sudah aku tambahkan"
- **Prasyarat:** review lolos, perbaikan sudah di-push, server mentee sedang menyala di terminal A
  (`cd ~/labs/dasar/0-99/papan`, lalu `./jalankan.sh`).
- **Sabotase (perintah):** di terminal B:
  ```
  cd ~/labs/dasar/0-99
  sh <path-repo>/modules/0-99-checkpoint/aset/rusak.sh 1
  ```
  Ceritakan: "Sari bilang sudah menambah jadwal ujian susulan dan sudah di-commit. Folder kerjanya ada di
  `~/labs/dasar/0-99/breakit/sari` (anggap itu laptopnya, Anda boleh ikut melihat). Jadwal itu belum muncul
  di papan."
- **Gejala:** `curl http://127.0.0.1:58995/` tetap menampilkan empat pengumuman. `git pull` di `papan`
  menjawab `Already up to date.`
- **Petunjuk 1 (penuntun):** Jadwal itu harus melewati tempat mana saja sampai tampil di layar Anda?
- **Petunjuk 2 (arah):** Jalankan `git status` di folder Sari. Sesudah data sampai, kapan program membaca
  berkasnya?
- **Akar masalah:** dua hal. Commit Sari hanya ada di komputernya karena belum di-push. Server membaca
  berkas hanya saat dinyalakan, sehingga `git pull` saja belum mengubah tampilan.
- **Perbaikan benar:** di folder Sari `git push`; di `papan` `git pull`; di terminal A `Ctrl`+`C` lalu
  `./jalankan.sh`; buktikan dengan `curl`: muncul `5. Ujian susulan hari Senin pukul 09.00.`
  **Bukan perbaikan:** mengetik ulang jadwal itu di `papan`.
- **Pemulihan lab:** `Ctrl`+`C` di terminal A, lalu:
  ```
  cd ~/labs/dasar/0-99
  sh <path-repo>/modules/0-99-checkpoint/aset/rusak.sh pulih
  ```
  Folder `breakit` hanya diganti nama. Commit Sari tetap ada di gudang lab.
- **Pertanyaan pencegahan:** "Apa yang diperiksa sebelum mengatakan 'sudah aku tambahkan'?"

Sesudah modul selesai, bersihkan dengan `siapkan.sh bersihkan` (lihat `lab.md`).
