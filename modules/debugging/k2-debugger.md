# K2. Breakpoint dan Step di Debugger [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Debugger menjalankan program, menjedanya di baris pilihan, dan memperlihatkan isi variabel pada saat itu.
- **Mekanisme:** Compile dengan `javac -g`. Pasang breakpoint, jalankan; program berhenti **sebelum** baris itu dikerjakan. `next` mengerjakan satu baris, `step` masuk ke method, `step up` keluar, `cont` lanjut. `locals` dan `print` memperlihatkan nilai.
- **Analogi:** Seperti tombol jeda pada video. Analogi berhenti di sini: debugger tidak bisa memutar mundur.
- **Contoh konkret:** `jdb NamaClass`, `stop at Tukar:5`, `run`, `locals`, `next`. Di IDE: klik di sebelah nomor baris, lalu pilih Debug. TODO(verify): langkah IDE tidak dijalankan.
- **Salah kaprah umum:** (1) "Saat berhenti di suatu baris, baris itu sudah dikerjakan." (2) "Debugger menunjukkan baris yang salah." Anda yang membandingkan nilai dengan harapan.
- **Pendalaman:** [S] `stop in Kelas.method` memasang breakpoint di awal method; `where` memperlihatkan urutan pemanggilan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Program berhenti di breakpoint pada baris `x = x * 2;` dan `print x` menampilkan 5. Berapa nilai `x` sebelum baris itu dikerjakan dan sesudah `next`?
- **Pertanyaan varian:** Anda memasang breakpoint di dalam sebuah `if`, menjalankan `run`, dan program selesai tanpa pernah berhenti. Apa yang Anda pelajari darinya?
- **Kriteria tuntas:** Sebelum: 5 (baris belum dikerjakan); sesudah `next`: 10. Varian: baris itu tidak pernah dicapai, sehingga periksa kondisi `if` dan nilai yang dipakainya.
- **Jawaban keliru yang lazim:** "Sudah 10 saat berhenti." "Debuggernya rusak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program `Tukar` ingin menukar `kiri=3` dan `kanan=8`. Sebelum menjalankan: berapa isi keduanya sesudah baris 5, dan sesudah baris 6?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/debugging/coba
  cd ~/labs/dasar/debugging/coba
  cp <path-repo>/modules/debugging/aset/contoh/Tukar.java .
  javac -g Tukar.java
  jdb Tukar
  # di dalam jdb, ketik satu per satu:
  # stop at Tukar:5 | run | locals | next | locals | next | locals | cont
  ```
- **Hasil diharapkan:** Berhenti di baris 5 dengan `kiri = 3`, `kanan = 8`; sesudah `next` `kiri = 8`, `kanan = 8`; di akhir tercetak `kiri=8 kanan=8`. Nilai 3 hilang karena ditimpa. Perbaikan: simpan dulu di variabel ketiga.
- **Gerbang 2:** Mentee menyebut baris tempat nilai 3 hilang berdasarkan keluaran `locals`, bukan dari membaca kode saja.
