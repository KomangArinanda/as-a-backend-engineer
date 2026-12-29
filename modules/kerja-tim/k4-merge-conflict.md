# K4. Merge conflict [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** *merge conflict* terjadi bila Git tidak dapat memutuskan sendiri cara menggabungkan dua perubahan, umumnya karena baris yang sama diubah berbeda. Keputusannya ada pada manusia.
- **Mekanisme:** Git menulis penanda `<<<<<<<`, `=======`, `>>>>>>>` di berkas. Bagian atas adalah versi branch yang sedang aktif, bagian bawah versi yang digabungkan. Edit berkas sampai berisi hasil yang benar tanpa penanda, jalankan program, `git add`, lalu `git commit`. `git merge --abort` membatalkan.
- **Analogi:** dua orang mengedit nomor yang sama di daftar hadir kertas; petugas harus bertanya maksud keduanya. Bedanya: Git menandai tempatnya persis.
- **Salah kaprah umum:** (1) "Conflict berarti ada yang rusak atau salah." (2) "`git add` memeriksa bahwa conflict sudah benar." (3) "Hasil penyelesaian harus persis salah satu versi."
- **Pendalaman:** [S] Menggabungkan `main` ke branch kerja secara sering membuat conflict kecil.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Di berkas jadwal piket, penanda conflict memperlihatkan versi Anda `Senin: Rina, pukul 07` dan versi teman `Senin: Dodi, pukul 08`. Sebutkan urutan langkah Anda sampai merge selesai, termasuk yang Anda lakukan sebelum mengedit.
- **Pertanyaan varian:** Bagaimana bila Anda bingung di tengah jalan dan ingin kembali ke keadaan sebelum merge?
- **Kriteria tuntas:** membaca kedua versi dan mencari maksud masing-masing (bila perlu bertanya), menulis hasil yang benar, menghapus penanda, memeriksa atau menjalankan, `git add`, `git commit`. Varian: `git merge --abort`.
- **Jawaban keliru yang lazim:** "Hapus saja salah satu bagian supaya cepat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah conflict, apakah `git status` menyatakan merge selesai, dan apa yang terlihat di berkas?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/kerja-tim/coba-k4
  cd ~/labs/dasar/kerja-tim/coba-k4
  git init -q -b main
  git config user.name "Anda"
  git config user.email anda@example.com
  echo "Senin: Ani" > piket.txt && git add piket.txt && git commit -m "Jadwal"
  git switch -c ganti
  echo "Senin: Budi" > piket.txt && git commit -am "Piket Budi"
  git switch main
  echo "Senin: Ani, pukul 07" > piket.txt && git commit -am "Tambah jam"
  git merge ganti
  git status
  cat piket.txt
  ```
- **Hasil diharapkan:** `CONFLICT (content)`; `status` menulis `You have unmerged paths`; berkas memuat penanda dan kedua versi. Lanjutkan: tulis `Senin: Budi, pukul 07`, `git add piket.txt`, `git commit --no-edit`.
- **Gerbang 2:** Mentee menyelesaikan conflict itu dan menjelaskan mengapa hasilnya memuat maksud kedua commit.
