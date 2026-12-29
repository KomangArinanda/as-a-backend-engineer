# K3. Branch Sederhana [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** *branch* adalah jalur riwayat yang diberi nama. Commit baru menambah jalur yang sedang aktif, sehingga percobaan tidak mengubah jalur utama (`main`). *Merge* memasukkan perubahan satu branch ke branch yang sedang aktif.
- **Mekanisme:** `git switch -c nama` membuat branch dari commit sekarang lalu pindah. `git switch main` mengganti isi working tree sesuai commit terakhir `main`. `git merge nama` dijalankan dari branch tujuan. Bila kedua branch mengubah baris yang sama, terjadi *conflict*: Git menandai berkasnya dan menunggu Anda memilih; `git merge --abort` membatalkan.
- **Analogi:** menulis coretan di salinan draf sebelum memindahkannya ke naskah utama. Bedanya: branch bukan folder salinan; berkas di folder yang sama berganti isi saat pindah.
- **Contoh konkret:** `git switch -c diskon`, commit, `git switch main`, `git merge diskon`.
- **Salah kaprah umum:** (1) "Branch adalah salinan folder." (2) "Berkas yang hilang setelah pindah branch berarti terhapus." (3) "Merge dijalankan dari branch yang ingin dikirim."
- **Pendalaman:** [S] Commit atau buang perubahan sebelum berpindah branch, agar tidak terbawa atau ditolak.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda membuat satu commit di branch `promo`, pindah ke `main`, lalu menjalankan `git branch -d promo` tanpa merge. Menurut Anda, apa yang sebaiknya dilakukan Git, dan mengapa?
- **Pertanyaan varian:** Bagaimana bila `promo` sudah di-merge ke `main`?
- **Kriteria tuntas:** Git menolak (`not fully merged`) karena commit itu hanya bisa dicapai lewat `promo`; menghapus nama berarti kehilangan jalan ke pekerjaan tersebut. Varian: branch dihapus, karena commit-nya sudah menjadi bagian `main`.
- **Jawaban keliru yang lazim:** "Branch terhapus beserta berkasnya dari `main`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah merge, apakah `git log --oneline` memuat commit tambahan bertuliskan "merge"?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-04/latihan
  git switch -c diskon
  echo "Diskon 10 persen" > diskon.txt
  git add diskon.txt
  git commit -m "Tambah diskon"
  git switch main
  ls
  git merge diskon
  ls
  git log --oneline
  git branch -d diskon
  git branch
  ```
- **Hasil diharapkan:** `ls` pertama tidak memuat `diskon.txt`, sesudah merge memuatnya; `merge` menulis `Fast-forward`; `log` bertambah hanya commit `Tambah diskon`, tanpa commit merge; `branch` akhir hanya `* main`.
- **Gerbang 2:** Mentee menjelaskan: `main` belum bergerak sejak `diskon` dibuat, jadi Git cukup memajukan `main` ke commit yang sama (*fast-forward*).
