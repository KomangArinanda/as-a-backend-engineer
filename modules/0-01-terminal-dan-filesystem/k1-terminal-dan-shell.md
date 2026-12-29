# K1. Terminal dan Shell [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Terminal adalah jendela tempat Anda mengetik dan membaca teks. Shell adalah program di dalamnya yang membaca baris Anda, menjalankan perintahnya, lalu menampilkan hasil.
- **Mekanisme:** Shell menampilkan prompt, menunggu Enter, memecah baris pada spasi menjadi kata, memakai kata pertama sebagai nama perintah, dan menyerahkan kata sisanya sebagai argumen. Tanda kutip menyatukan beberapa kata menjadi satu argumen. Sesudah perintah selesai, prompt muncul lagi.
- **Analogi:** Terminal seperti loket, shell seperti petugas di baliknya yang hanya mengerti formulir dengan urutan tertentu. Analogi berhenti di sini: petugas manusia bisa menebak maksud yang salah tulis, shell tidak.
- **Contoh konkret:** `ls -l /` terdiri dari nama perintah `ls`, option `-l` (tampilan rinci), dan argumen `/`.
- **Salah kaprah umum:** (1) "Terminal dan shell sama." (2) "Tidak ada keluaran berarti gagal." Banyak perintah diam saat berhasil. (3) "Huruf besar dan kecil sama saja." Di Linux `ls` dan `LS` berbeda.
- **Pendalaman:** [S] `bash` umum di Linux, `zsh` bawaan macOS; perintah modul ini sama di keduanya. TODO(verify): perilaku di macOS.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Teman mengetik `ls -l/etc` (lupa spasi) dan mendapat pesan `invalid option`. Dengan cara shell membaca baris, jelaskan mengapa.
- **Pertanyaan varian:** Pada `ls -l /etc /tmp`, mana nama perintah, mana option, dan ada berapa argumen lainnya?
- **Kriteria tuntas:** Shell memecah pada spasi, jadi `-l/etc` menjadi satu kata; `ls` membacanya sebagai kumpulan option dan menolak karakter `/`. Perbaikan: beri spasi. Varian: `ls` perintah, `-l` option, `/etc` dan `/tmp` dua argumen.
- **Jawaban keliru yang lazim:** "Folder `/etc` tidak ada."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Menurut Anda, apa keluaran `echo halo     dunia` (banyak spasi)?
- **Perintah:**
  ```
  echo halo
  echo halo     dunia
  echo "halo     dunia"
  LS
  date
  ```
- **Hasil diharapkan:** `halo`; `halo dunia` (spasi berlebih hilang); `halo     dunia` (utuh); pesan `command not found` untuk `LS` (teksnya sedikit berbeda antar shell; di macOS `LS` bisa saja berjalan, TODO(verify)); tanggal dan jam saat ini.
- **Gerbang 2:** Mentee menjelaskan bahwa spasi adalah pemisah antar argumen, bukan bagian dari argumen, kecuali diapit kutip.
