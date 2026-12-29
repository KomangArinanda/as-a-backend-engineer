# K4. Mempersempit Masalah dan Bertanya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kurangi data dan kode sampai tersisa bagian terkecil yang masih memunculkan masalah. Bila tetap buntu, kirim pertanyaan yang bisa diulang orang lain.
- **Mekanisme:** Pastikan masalah bisa diulang; bagi dua data atau kode; uji tiap bagian; teruskan pada bagian yang gagal. Pertanyaan yang baik memuat tujuan, harapan, kenyataan (teks utuh), contoh kecil, dan yang sudah dicoba.
- **Analogi:** Seperti mencari lampu hias yang putus dengan membagi rangkaian. Analogi berhenti di sini: bug bisa berasal dari gabungan dua bagian.
- **Contoh konkret:** Enam data, separuh diuji, lalu separuh dari yang gagal.
- **Salah kaprah umum:** (1) "Tangkapan layar terpotong sudah cukup." (2) Mengubah banyak hal sekaligus sehingga tidak tahu mana yang berpengaruh.
- **Pendalaman:** [S] Contoh kecil yang lengkap dan bisa dijalankan disebut minimal reproducible example.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Program gagal saat memproses 64 data dan Anda menduga satu data rusak. Bagaimana mencarinya, dan kira-kira berapa kali percobaan?
- **Pertanyaan varian:** Anda memotong program menjadi contoh kecil, lalu errornya hilang. Apakah usaha itu sia-sia? Jelaskan.
- **Kriteria tuntas:** Menguji separuh, lalu separuh dari bagian yang gagal; sekitar 6 kali (64, 32, 16, 8, 4, 2, 1). Varian: tidak sia-sia; penyebabnya ada pada bagian yang dibuang, kembalikan sedikit demi sedikit.
- **Jawaban keliru yang lazim:** "Periksa 64 data satu per satu."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Struk di kertas menyebut 12000, 8000, 15000, 7000, 9000, 11000, 6000, 13000 dengan total 81000. `Belanja` mencetak angka lain. Berapa kali membagi dua yang Anda butuhkan untuk menemukan data yang salah?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/debugging/coba
  cd ~/labs/dasar/debugging/coba
  cp <path-repo>/modules/debugging/aset/contoh/Belanja.java .
  javac -g Belanja.java
  java Belanja
  nano Belanja.java   # sisakan separuh data, compile, jalankan, ulangi
  ```
- **Hasil diharapkan:** Awalnya `Total: 180000`. Empat data pertama: 42000 (cocok dengan struk). Empat terakhir: 138000 (struk 39000). Dua pembagian lagi menunjuk data keenam, `110000` yang seharusnya `11000`. Tiga pembagian.
- **Gerbang 2:** Mentee menunjukkan catatan tiap percobaan, lalu menulis pertanyaan lima bagian seandainya ia belum menemukannya.
