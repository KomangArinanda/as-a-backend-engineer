# K5. Environment Variable [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Environment variable adalah pasangan nama dan nilai yang dibawa sebuah process, sering dipakai untuk pengaturan tanpa mengubah kode.
- **Mekanisme:** `NAMA=nilai` (tanpa spasi) membuat variabel milik shell itu saja. `export NAMA` menandainya agar disalin ke process anak. Salinan terjadi saat anak dinyalakan; anak tidak bisa mengubah milik induk. Terminal lain adalah shell lain, bukan anak. Agar selalu ada, tulis `export` di `~/.bashrc` (bash) atau `~/.zshrc` (zsh, umum di macOS); atau simpan di berkas lalu muat dengan `. ./berkas`. `PATH` adalah variabel berisi daftar folder tempat shell mencari perintah.
- **Analogi:** Catatan yang difotokopi untuk asisten saat ia mulai bekerja. Analogi berhenti di sini: asisten tidak bisa memberi tahu Anda lewat fotokopi itu.
- **Contoh konkret:** `NAMA_KANTIN=Kopma ./sapa.sh` memberi nilai hanya untuk satu kali jalan.
- **Salah kaprah umum:** (1) "Sekali ditetapkan, berlaku untuk seluruh komputer." (2) "Environment variable tempat aman untuk rahasia." Ia bisa terbaca oleh program yang mewarisinya.
- **Pendalaman:** [S] Aplikasi backend sering membaca alamat database dan kata sandi dari sini, sehingga satu program bisa dipakai di banyak komputer.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda menjalankan `MODE=uji ./pengingat.sh`, dan `pengingat.sh` memanggil `kirim.sh`. Apakah `kirim.sh` melihat `MODE`? Apakah shell Anda melihatnya sesudah program selesai?
- **Pertanyaan varian:** Berkas `atur.sh` berisi `MODE=uji` tanpa `export`, lalu dimuat dengan `. ./atur.sh`. Program yang dinyalakan sesudahnya tidak melihat `MODE`. Mengapa?
- **Kriteria tuntas:** `kirim.sh` melihatnya karena ia anak dari anak dan mewarisi salinan; shell tidak, karena nilai itu hanya diberikan ke program tersebut. Varian: `.` membuatnya menjadi variabel shell, tetapi tanpa `export` tidak disalin ke anak.
- **Jawaban keliru yang lazim:** "`MODE` sekarang tersimpan di komputer."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah `export`, Anda mengisi ulang `NAMA_KANTIN=Kopma` tanpa mengetik `export` lagi. Apa yang dicetak skrip?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-06/coba
  printf '%s\n' '#!/bin/sh' 'echo "Halo, $NAMA_KANTIN"' > sapa.sh
  chmod u+x sapa.sh
  NAMA_KANTIN="Kantin Teknik"
  echo "$NAMA_KANTIN"
  ./sapa.sh
  export NAMA_KANTIN
  ./sapa.sh
  NAMA_KANTIN=Kopma
  ./sapa.sh
  unset NAMA_KANTIN
  ```
- **Hasil diharapkan:** `echo` mencetak `Kantin Teknik`; `./sapa.sh` berturut-turut mencetak `Halo, ` (kosong), `Halo, Kantin Teknik`, lalu `Halo, Kopma` karena tanda export tetap berlaku.
- **Gerbang 2:** Mentee menyebut induk, anak, dan peran `export`.
