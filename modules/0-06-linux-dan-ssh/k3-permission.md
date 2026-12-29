# K3. Permission [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Permission adalah aturan siapa boleh melakukan apa pada sebuah berkas atau folder. Ada tiga hak (`r` baca, `w` ubah, `x` jalankan) untuk tiga kelompok (pemilik `u`, group `g`, lainnya `o`).
- **Mekanisme:** `ls -l` menampilkan misalnya `-rwxr--r--`: karakter pertama jenis (`-` berkas, `d` folder), lalu tiga untuk pemilik, tiga untuk group, tiga untuk lainnya. `chmod u+x` menambah hak jalankan bagi pemilik. Bentuk angka menjumlahkan `r`=4, `w`=2, `x`=1, misalnya `600`, `644`, `700`, `755`. Pada folder, `x` berarti boleh masuk dan mengakses isinya.
- **Analogi:** Lemari bersama di organisasi: ada yang boleh melihat, ada yang boleh mengubah. Analogi berhenti di sini: hak `x` pada berkas (boleh dijalankan sebagai program) tidak ada padanannya.
- **Contoh konkret:** `chmod u+x kirim.sh` lalu `./kirim.sh`. Baris pertama `#!/bin/sh` (shebang) memberi tahu program mana yang membaca skrip.
- **Salah kaprah umum:** (1) "`chmod 777` adalah cara cepat yang aman." (2) "Berkas yang berisi perintah otomatis boleh dijalankan."
- **Pendalaman:** [S] `sh kirim.sh` hanya memerlukan hak baca karena yang dijalankan adalah `sh`, bukan berkasnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Berkas `nilai.txt` menunjukkan `-rw----r--`, pemiliknya `dosen`, group-nya `asisten`. Bolehkah seorang asisten membacanya? Bagaimana dengan mahasiswa di luar group?
- **Pertanyaan varian:** Folder `tugas` berhak `drwx--x---`. Apa yang bisa dan tidak bisa dilakukan anggota group terhadap berkas di dalamnya yang boleh dibaca group?
- **Kriteria tuntas:** Asisten tidak boleh: kernel memakai tiga huruf group (`---`), bukan milik lainnya. Mahasiswa di luar group boleh membaca. Varian: tidak bisa melihat daftar nama (`r` tidak ada), tetapi bisa membuka berkas yang namanya sudah diketahui.
- **Jawaban keliru yang lazim:** "Asisten juga termasuk orang lain, jadi boleh."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah skrip bisa dijalankan, Anda mencabut hak baca (`chmod u-r`). Apakah `./kirim.sh` masih jalan?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-06/coba
  printf '%s\n' '#!/bin/sh' 'echo "Pesanan terkirim."' > kirim.sh
  chmod 644 kirim.sh
  ls -l kirim.sh
  ./kirim.sh
  sh kirim.sh
  chmod u+x kirim.sh
  ./kirim.sh
  chmod u-r kirim.sh
  ./kirim.sh
  chmod u+r kirim.sh
  ```
- **Hasil diharapkan:** Mula-mula `-rw-r--r--`; `./kirim.sh` gagal `Permission denied`; `sh kirim.sh` mencetak `Pesanan terkirim.`; sesudah `u+x` berhasil. Sesudah `u-r` gagal lagi, kurang lebih `cannot open ./kirim.sh: Permission denied`, karena `sh` harus membaca isinya.
- **Gerbang 2:** Mentee menjelaskan bahwa skrip memerlukan `r` dan `x`.
