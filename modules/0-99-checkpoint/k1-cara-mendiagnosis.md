# K1. Cara bekerja saat sesuatu tidak jalan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saat menerima program yang tidak jalan, yang pertama Anda miliki hanyalah gejala, yaitu apa yang
  terlihat salah. Penyebabnya belum diketahui. Cara kerja yang aman: amati, buat dugaan yang bisa salah,
  cari bukti, ubah satu hal, lalu amati lagi dengan cara yang sama.
- **Mekanisme:** (1) Tulis apa yang seharusnya terjadi dan apa yang sebenarnya terjadi. (2) Baca pesan
  dari baris pertama. (3) Buat dugaan berbentuk kalimat yang bisa dibuktikan salah. (4) Jalankan perintah
  yang hanya membaca untuk mengujinya. (5) Ubah satu hal. (6) Ulangi pengamatan yang sama. (7) Catat.
  Satu program bisa mempunyai lebih dari satu masalah, sehingga pesan baru setelah perbaikan sering kali
  berarti kemajuan.
- **Analogi:** Lampu kamar mati. Anda tidak langsung mengganti seluruh instalasi: cek lampu lain, sakelar,
  lalu bohlam. Analogi ini berhenti di satu titik: komputer biasanya menuliskan pesan, bohlam tidak.
- **Contoh konkret:** "Total belanja salah" menjadi "`java Kasir 2 1` seharusnya 34000, yang tampil 19000".
  Kalimat kedua bisa diulang dan diperiksa.
- **Salah kaprah umum:** (1) "Pesan error-nya sudah hilang, berarti sudah benar." Program bisa jalan dengan
  hasil yang salah. (2) "Ubah beberapa hal sekaligus supaya cepat." Anda tidak tahu mana yang berpengaruh.
  (3) "Kalau di komputer orang lain jalan, komputer saya yang rusak."
- **Pendalaman:** [S] `git log` dan `git show <hash>` menjawab "apa yang berubah, kapan, oleh siapa".

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Program pengingat tagihan milik teman hanya salah pada akhir bulan. Hari ini tanggal 12
  dan Anda belum berhasil membuat kesalahannya muncul. Apa yang Anda kerjakan sekarang, dan apa yang Anda
  katakan kepada teman?
- **Pertanyaan varian:** Anda punya dua dugaan, tetapi satu-satunya pemeriksaan yang terpikir harus menghapus
  berkas data teman yang hanya ada satu. Apa yang Anda lakukan?
- **Kriteria tuntas:** Utama: tidak mengaku sudah beres; mengumpulkan bahan pembeda (masukan, tanggal,
  keluaran yang salah), mencoba meniru keadaannya pada salinan, dan menyebut apa yang belum diketahui.
  Varian: tidak menghapus data asli; menguji pada salinan, atau meminta izin pemilik dengan cara
  mengembalikannya.
- **Jawaban keliru yang lazim:** "Ubah saja bagian tanggalnya, nanti dilihat akhir bulan."

## Hands-on
Latihan dengan contoh lain: nomor antrean yang urutannya tampak aneh. `sort` mengurutkan baris sebuah berkas.
- **Prediksi (pertanyaan ke mentee):** Berkas berisi `9`, `10`, `2` pada tiga baris. Urutan apa yang
  dikeluarkan `sort`?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/0-99/coba
  cd ~/labs/dasar/0-99/coba
  printf '%s\n' 9 10 2 > antrean.txt
  cat antrean.txt
  sort antrean.txt
  sort -n antrean.txt
  ```
- **Hasil diharapkan:** `cat` menampilkan `9`, `10`, `2`. `sort` menampilkan `10`, `2`, `9`. `sort -n`
  menampilkan `2`, `9`, `10`.
- **Gerbang 2:** `sort` biasa membandingkan teks huruf demi huruf, sehingga `1` mendahului `2`. Opsi `-n`
  membandingkan sebagai angka. Tanpa pesan error sekalipun, hasil bisa tidak sesuai maksud. Minta mentee
  menyebut dugaan, bukti, dan satu hal yang diubah.
