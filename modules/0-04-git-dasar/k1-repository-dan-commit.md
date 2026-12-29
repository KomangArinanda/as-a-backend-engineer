# K1. Repository, Staging, dan Commit [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** version control mencatat riwayat isi berkas. Sebuah *repository* adalah folder yang riwayatnya dicatat Git (catatannya ada di subfolder `.git`). *Working tree* adalah berkas yang Anda lihat dan ubah. *Staging area* adalah daftar isi yang akan masuk catatan berikutnya. *Commit* adalah satu catatan permanen berisi keadaan semua berkas yang dilacak, lengkap dengan penulis, waktu, dan pesan.
- **Mekanisme:** `git init` membuat `.git`. `git add` menyalin isi berkas saat itu ke staging area. `git commit -m` membungkus isi staging area menjadi commit. `git status` menunjukkan posisi tiap berkas. Menyimpan berkas di editor tidak sama dengan commit.
- **Analogi:** menyiapkan paket kiriman: barang di meja (working tree), barang yang sudah masuk kardus (staging), kardus yang disegel dan diberi label (commit). Bedanya: `git add` menyalin, barangnya tetap ada di meja.
- **Contoh konkret:** `git add menu.txt` lalu `git commit -m "Tambah menu pertama"`.
- **Salah kaprah umum:** (1) "Git menyimpan otomatis setiap kali berkas disimpan." (2) "`git add` sudah menyimpan ke riwayat." (3) "Git dan GitHub sama."
- **Pendalaman:** [S] `git config user.name` tanpa `--global` hanya berlaku di repository itu; dengan `--global` berlaku untuk semua repository pengguna tersebut.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda commit hari Senin. Selasa sampai Kamis Anda mengubah berkas dan menyimpannya di editor berkali-kali tanpa perintah Git. Jumat isinya rusak tertimpa. Versi mana yang bisa diambil dari Git, dan mengapa?
- **Pertanyaan varian:** Bagaimana bila pada Rabu Anda menjalankan `git add` pada berkas itu, tanpa commit, lalu tidak menjalankan `git add` lagi?
- **Kriteria tuntas:** hanya versi commit Senin yang ada di riwayat, karena riwayat bertambah hanya lewat commit, bukan lewat menyimpan berkas. Varian: isi saat `git add` Rabu masih ada di staging area, tetapi belum menjadi riwayat.
- **Jawaban keliru yang lazim:** "Semua versi ada karena folder itu sudah repository."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa yang dijawab Git bila commit dijalankan sekali lagi tanpa mengubah apa pun?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/0-04/latihan
  cd ~/labs/dasar/0-04/latihan
  git init -b main
  git config user.name "Nama Anda"
  git config user.email "anda@example.com"
  echo "Nasi goreng 15000" > menu.txt
  git status
  git add menu.txt
  git status
  git commit -m "Tambah menu pertama"
  git commit -m "Coba lagi"
  git status
  ```
- **Hasil diharapkan:** `status` pertama menampilkan `menu.txt` di bawah `Untracked files`; kedua di bawah `Changes to be committed`; commit pertama melaporkan `1 file changed, 1 insertion(+)`; commit kedua tidak membuat apa pun (`nothing to commit, working tree clean`); `status` terakhir sama.
- **Gerbang 2:** Mentee menjelaskan bahwa commit mengambil isi staging area, dan tidak ada yang baru di sana.
