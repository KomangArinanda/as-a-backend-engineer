# K4. Package Manager [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Package manager adalah program yang memasang, memperbarui, dan menghapus program lain dari sumber resmi. Satu bundel pemasangan disebut package.
- **Mekanisme:** Ada daftar package dari repository (sumber resmi). `apt update` menyegarkan daftar itu; `apt install` mengunduh package beserta dependency (package lain yang dibutuhkan). Mengubah sistem memerlukan `sudo`. Di Ubuntu dan Debian memakai `apt`; macOS umumnya memakai Homebrew (`brew`).
- **Analogi:** Toko aplikasi di ponsel, tetapi lewat perintah. Analogi berhenti di sini: package sering tidak punya tampilan, dan nama package tidak selalu sama dengan nama perintahnya.
- **Contoh konkret:** perintah `ssh-keygen` berasal dari package `openssh-client`.
- **Salah kaprah umum:** (1) "`apt update` memperbarui semua program." Ia hanya menyegarkan daftar. (2) "Menambah `sudo` memperbaiki semua galat."
- **Pendalaman:** [S] Memasang program di server yang dipakai orang lain perlu izin: ia mengubah sistem bersama.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah program jalan di laptop. Berkas programnya saja disalin ke server, lalu muncul galat bahwa sebuah pustaka tidak ada. Mengapa pemasangan lewat package manager menghindari masalah ini?
- **Pertanyaan varian:** Satu program Anda pasang lewat `apt`, satu lagi Anda unduh manual ke folder sendiri. Ada perbaikan keamanan. Mana yang ikut diperbarui oleh package manager, dan mengapa?
- **Kriteria tuntas:** Package manager memasang dependency yang dibutuhkan dan mencatatnya; menyalin berkas tidak membawa dependency. Varian: hanya yang lewat `apt`, karena hanya itu yang tercatat dan punya sumber repository.
- **Jawaban keliru yang lazim:** "Server-nya rusak; salin ulang saja."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Perintah `ls` berasal dari package bernama apa? Tebak dulu sebelum memeriksa.
- **Perintah:**
  ```
  command -v ls
  dpkg -S "$(command -v ls)"              # Linux Ubuntu/Debian
  apt-get -s install ssh-keygen           # -s = simulasi saja
  ```
- **Hasil diharapkan:** `/usr/bin/ls`; `coreutils: /usr/bin/ls` (di sebagian sistem jalurnya `/bin/ls`); simulasi diakhiri `E: Unable to locate package ssh-keygen`. macOS tidak punya `dpkg`; TODO(verify) padanannya dengan `brew`.
- **Gerbang 2:** Mentee membedakan nama perintah dan nama package.
