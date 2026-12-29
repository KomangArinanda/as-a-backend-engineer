# K1. Sistem Operasi dan Linux [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Sistem operasi adalah program yang mengelola komputer dan menjadi perantara antara program lain dan perangkat keras. Linux adalah salah satu sistem operasi, yang banyak dipakai di server.
- **Mekanisme:** Bagian intinya disebut kernel: ia mengatur memori, prosesor, berkas, dan jaringan. Program tidak menyentuh perangkat keras langsung, melainkan meminta kepada kernel. Shell adalah program yang membaca perintah Anda. Distribusi (misalnya Ubuntu) adalah kernel Linux beserta program dan package manager-nya.
- **Analogi:** Pengelola gedung kos: penghuni tidak menyambung listrik sendiri, melainkan meminta kepada pengelola. Analogi berhenti di sini: kernel melayani jutaan permintaan per detik dan tidak bisa ditawar.
- **Contoh konkret:** `uname -s` menyebut kernel; `/etc/os-release` menyebut distribusi.
- **Salah kaprah umum:** (1) "Linux itu aplikasi terminal." (2) "Semua Linux sama persis." Distribusi berbeda dapat memakai package manager berbeda.
- **Pendalaman:** [S] macOS bukan Linux, tetapi sama-sama keluarga mirip Unix, sehingga banyak perintahnya serupa.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Teman berkata, "Aplikasi musik saya menulis sendiri langsung ke chip penyimpanan." Menurut cara kerja sistem operasi, apa yang sebenarnya terjadi, dan mengapa dibuat demikian?
- **Pertanyaan varian:** Dua program ingin memakai kamera pada saat yang sama. Siapa yang memutuskan, dan mengapa bukan program itu sendiri?
- **Kriteria tuntas:** Program meminta kepada kernel, yang lalu mengakses perangkat. Alasan: ada satu pihak yang mengatur pembagian dan menegakkan aturan akses. Varian: kernel (sistem operasi) yang memutuskan, dengan alasan serupa.
- **Jawaban keliru yang lazim:** "Shell yang menyimpan berkasnya." Shell hanya menerjemahkan perintah.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah membuat `jadwal.txt`, Anda menulis lagi ke `Jadwal.txt`. Berapa berkas yang tampil, dan apa isi `jadwal.txt`?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-06/coba
  uname -s
  uname -r
  head -n 3 /etc/os-release     # Linux dan WSL2
  sw_vers                       # macOS
  whoami
  echo "Ujian: Senin" > jadwal.txt
  echo "Ujian: Rabu" > Jadwal.txt
  ls
  cat jadwal.txt
  ```
- **Hasil diharapkan:** `uname -s` mencetak `Linux` (macOS: `Darwin`, TODO(verify)); `uname -r` nomor rilis kernel; `head` nama distribusi; `whoami` nama user. Di Linux `ls` menampilkan `jadwal.txt` dan `Jadwal.txt`, dan `cat jadwal.txt` tetap `Ujian: Senin`. TODO(verify): di macOS umumnya hanya ada satu berkas.
- **Gerbang 2:** Mentee menjelaskan bahwa nama berkas di Linux membedakan huruf besar dan kecil.
