# K2. Log, Diff, dan `.gitignore` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `git log` menampilkan daftar commit dari yang terbaru. `git diff` menampilkan baris yang berubah. `.gitignore` adalah berkas berisi pola nama yang tidak perlu ditawarkan Git untuk dicatat.
- **Mekanisme:** `git diff` membandingkan working tree dengan staging area; `git diff --staged` membandingkan staging area dengan commit terakhir. Baris berawalan `+` ditambahkan, `-` dihapus. `.gitignore` hanya berpengaruh pada berkas yang belum dilacak; berkas yang sudah pernah di-commit tetap dilacak. `git restore <berkas>` membuang perubahan working tree yang belum di-add dan tidak dapat dibatalkan.
- **Analogi:** `log` seperti buku kas, `diff` seperti membandingkan dua lembar fotokopi dengan stabilo. `.gitignore` seperti daftar barang yang tidak dicatat saat inventaris; analogi berhenti di sini: barang yang sudah tercatat tidak terhapus dari buku.
- **Contoh konkret:** `.gitignore` berisi `*.log` mengabaikan semua berkas yang namanya berakhiran `.log`.
- **Salah kaprah umum:** (1) "`git diff` kosong berarti tidak ada perubahan." (2) "`.gitignore` menghapus berkas." (3) "Kata sandi aman asal repository-nya pribadi."
- **Pendalaman:** [S] `git show <hash>` menampilkan isi satu commit. `git check-ignore -v <berkas>` menunjukkan pola yang membuat berkas diabaikan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `.gitignore` berisi satu baris `*.log`. Dari `toko.log`, `toko.log.txt`, dan `log/catatan.txt`, mana yang diabaikan? Jelaskan alasannya.
- **Pertanyaan varian:** Bagaimana dengan `data/transaksi.log`?
- **Kriteria tuntas:** hanya `toko.log`, karena pola mencocokkan nama yang **berakhiran** `.log`; `toko.log.txt` berakhiran `.txt`, dan `log` di sini nama folder. Varian: diabaikan, karena pola tanpa `/` berlaku di semua subfolder.
- **Jawaban keliru yang lazim:** "Semua, karena ada kata log."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah `.gitignore` dibuat, apakah `git status --short` menjadi kosong?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-04/latihan
  echo "Es teh 5000" >> menu.txt
  git diff
  git add menu.txt
  git diff
  git diff --staged
  git commit -m "Tambah es teh"
  git log --oneline
  echo "catatan sementara" > debug.log
  git status --short
  echo "*.log" > .gitignore
  git status --short
  git add .gitignore
  git commit -m "Abaikan berkas log"
  git status --short
  echo "salah ketik" >> menu.txt
  git restore menu.txt
  cat menu.txt
  ```
- **Hasil diharapkan:** `diff` pertama memuat `+Es teh 5000`; `diff` kedua kosong; `diff --staged` memuat baris itu lagi; `log --oneline` dua baris (hash mentee pasti berbeda); `status --short` berturut-turut `?? debug.log`, lalu `?? .gitignore`, lalu kosong; `cat` menampilkan dua baris tanpa `salah ketik`.
- **Gerbang 2:** Mentee menjelaskan mengapa `.gitignore` sendiri muncul dan perlu di-commit.
