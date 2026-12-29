# K4. Membaca Berkas dan Mencari Bantuan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `cat` menampilkan seluruh isi, `head` beberapa baris awal, `tail` beberapa baris akhir, `less` membaca per layar. Bantuan perintah ada di `--help` dan `man`.
- **Mekanisme:** `cat` mengalirkan semua isi sekaligus sehingga bagian awal berkas panjang terdorong ke atas. `head -n 5` dan `tail -n 5` mengambil lima baris. `less` menahan tampilan: Spasi maju, `b` mundur, `/kata` mencari, `q` keluar. Ketiganya hanya membaca, tidak mengubah berkas.
- **Analogi:** `cat` seperti membentangkan gulungan sekaligus, `less` seperti membalik halaman. Analogi berhenti di sini: `less` tidak menyimpan penanda halaman.
- **Contoh konkret:** `tail -n 3 pengumuman.txt` untuk melihat tiga pengumuman terbaru bila yang baru ditambahkan di bawah.
- **Salah kaprah umum:** (1) "Layar penuh teks dan tidak bisa mengetik berarti komputer macet." Biasanya Anda di dalam `less` atau `man`; tekan `q`. (2) "Semua perintah punya `--help`." Di macOS banyak yang tidak; pakai `man`. TODO(verify).
- **Pendalaman:** [S] `wc -l` menghitung baris. [B] `man man` menjelaskan `man` sendiri.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda ingin menyimpan 10 baris terakhir `presensi.txt` ke berkas baru `ringkas.txt` tanpa mengubah aslinya. Susun perintahnya dan jelaskan tiap bagiannya.
- **Pertanyaan varian:** Bila `ringkas.txt` sudah berisi dan isinya tidak boleh hilang, apa yang diubah?
- **Kriteria tuntas:** `tail -n 10 presensi.txt > ringkas.txt`; `tail` hanya membaca aslinya, `>` mengalihkan keluaran ke berkas. Varian: pakai `>>`.
- **Jawaban keliru yang lazim:** Memakai `mv` atau `cp` yang menyalin seluruh berkas.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berkas berisi angka 1 sampai 100. Apa keluaran `tail -n 3`?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/0-01/latihan
  cd ~/labs/dasar/0-01/latihan
  seq 1 100 > angka.txt
  head -n 3 angka.txt
  tail -n 3 angka.txt
  wc -l angka.txt
  less angka.txt
  head --help
  man ls
  ```
- **Hasil diharapkan:** `1 2 3` (satu per baris); `98 99 100`; `100 angka.txt`; `less` menampilkan layar pertama dan keluar dengan `q`; `head --help` diawali baris `Usage:` (di macOS tidak didukung, TODO(verify)); `man ls` membuka manual, keluar dengan `q`. Bila muncul `man: command not found` atau halaman kosong, pakai `ls --help`.
- **Gerbang 2:** Mentee memilih alat baca yang cocok untuk tiga kebutuhan: awal, akhir, menyusuri.
