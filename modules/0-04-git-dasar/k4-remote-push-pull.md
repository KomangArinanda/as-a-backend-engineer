# K4. Remote, Push, dan Pull [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** *remote* adalah alamat repository lain yang menyimpan salinan riwayat; nama bawaannya `origin`. `push` mengirim commit Anda ke sana, `pull` mengambil commit dari sana lalu menggabungkannya, `clone` membuat salinan baru. *Bare repository* hanya berisi riwayat tanpa working tree, cocok sebagai tempat bersama. GitHub menyediakan tempat seperti itu di internet.
- **Mekanisme:** commit hanya ada di komputer Anda sampai di-push. `origin/main` adalah catatan lokal tentang posisi remote pada komunikasi terakhir. Push hanya diterima bila tidak membuang commit yang sudah ada di remote; karena itu ambil dulu perubahan orang lain.
- **Analogi:** buku catatan bersama di loker: Anda menulis di buku sendiri, lalu menyalin halaman baru ke buku loker. Bedanya: Git tidak menyinkronkan apa pun tanpa perintah.
- **Contoh konkret:** `git push -u origin main` sekali di awal; sesudahnya cukup `git push` dan `git pull`.
- **Salah kaprah umum:** (1) "Commit sudah berarti terkirim." (2) "Perubahan teman muncul sendiri." (3) "Git hanya bisa dipakai dengan GitHub."
- **Pendalaman:** [S] `git remote -v` menampilkan alamat remote.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda membuat branch `diskon`, commit di sana, kembali ke `main`, lalu menjalankan `git push`. Teman menjalankan `git pull` di `main`. Apakah ia mendapat diskon itu? Jelaskan.
- **Pertanyaan varian:** Bagaimana bila `diskon` sudah di-merge ke `main` sebelum `git push`?
- **Kriteria tuntas:** tidak, karena yang dikirim hanya branch `main` yang aktif, sedangkan commit diskon hanya ada di branch `diskon` di komputer Anda. Varian: ya, karena commit itu sudah menjadi bagian `main`.
- **Jawaban keliru yang lazim:** "Push mengirim semua yang pernah di-commit."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa jawaban `git pull` bila dijalankan dua kali berturut-turut?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-04
  git init --bare -b main latihan-gudang.git
  cd latihan
  git remote add origin ../latihan-gudang.git
  git push -u origin main
  cd ..
  git clone latihan-gudang.git latihan-rumah
  cd latihan-rumah
  git config user.name "Nama Anda"
  git config user.email "anda@example.com"
  echo "Kopi 8000" >> menu.txt
  git add menu.txt
  git commit -m "Tambah kopi"
  git push
  cd ../latihan
  cat menu.txt
  git pull
  cat menu.txt
  git pull
  ```
- **Hasil diharapkan:** sebelum `pull`, `menu.txt` di `latihan` belum memuat `Kopi 8000`; sesudahnya memuat; `pull` kedua menulis `Already up to date.`
- **Gerbang 2:** Mentee menunjukkan urutan perjalanan commit: `latihan-rumah`, lalu `latihan-gudang.git`, lalu `latihan`.

## GitHub asli (opsional)
Buat repository **kosong** dan **private** di GitHub, lalu ganti alamat pada `git remote add` dengan alamat dari halaman repository itu. GitHub meminta token atau SSH key, bukan kata sandi akun; ikuti https://docs.github.com/get-started/git-basics/about-remote-repositories . TODO(verify): tidak diuji. Jangan push berkas rahasia atau folder lab Break-it.
