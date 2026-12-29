# K1. Branch kerja dan commit yang bisa dibaca [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** *branch kerja* adalah jalur riwayat untuk satu tugas, dibuat dari `main` terbaru. Commit yang baik berisi satu perubahan utuh dengan pesan yang menjelaskan isinya.
- **Mekanisme:** `git switch main`, `git pull`, lalu `git switch -c nama-tugas`. `git add` memilih perubahan, `git diff --staged` menampilkan pilihan itu, `git commit` mencatatnya. `git revert <hash>` membuat commit baru yang membalik satu commit.
- **Analogi:** satu kantong belanja untuk satu keperluan, dengan label. Bedanya: commit tidak bisa diisi ulang; perbaikan menjadi commit baru.
- **Salah kaprah umum:** (1) "Commit sebanyak mungkin sekali di akhir hari." (2) "Pesan commit tidak dibaca siapa pun." (3) "Branch kerja boleh dibuat dari branch mana saja."
- **Pendalaman:** [S] `git add -p` memilih sebagian isi berkas untuk satu commit.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Di aplikasi jadwal kuliah, dalam satu sore Anda memperbaiki salah ketik nama dosen, menambah fitur pengingat, dan mengganti warna tombol. Teman menyarankan satu commit berjudul `kerjaan hari ini`. Apa usul Anda, dan situasi apa yang menunjukkan manfaatnya?
- **Pertanyaan varian:** Perbaikan salah ketik itu ternyata harus segera dipakai, sedangkan pengingat belum selesai. Apa yang sebaiknya sudah Anda lakukan sejak awal?
- **Kriteria tuntas:** mengusulkan commit terpisah per tujuan dengan pesan yang menyebut perubahannya, serta memberi contoh konkret (membatalkan, meninjau, atau mengambil satu perubahan saja). Varian: perbaikan dan fitur berada di commit, sebaiknya juga branch, yang terpisah.
- **Jawaban keliru yang lazim:** "Satu commit lebih rapi karena riwayatnya pendek."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah `git revert` atas commit kedua, berapa commit yang tampil di `git log --oneline`, dan apa isi berkas `b.txt`?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/kerja-tim/coba-k1
  cd ~/labs/dasar/kerja-tim/coba-k1
  git init -q -b main
  git config user.name "Anda"
  git config user.email anda@example.com
  git switch -c tambah-salam
  echo halo > a.txt && git add a.txt && git commit -m "Tambah salam pembuka"
  echo dadah > b.txt && git add b.txt && git commit -m "Tambah salam penutup"
  git revert --no-edit HEAD
  git log --oneline
  ls
  ```
- **Hasil diharapkan:** tiga commit; yang teratas berawalan `Revert "Tambah salam penutup"`. `b.txt` tidak ada lagi, `a.txt` tetap ada.
- **Gerbang 2:** Mentee menjelaskan bahwa revert menambah catatan, tidak menghapus riwayat, dan hanya mudah karena commit-nya terpisah.
