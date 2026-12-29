# K3. Code review [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** *code review* adalah orang lain membaca perubahan sebelum digabungkan untuk menemukan kesalahan, menjaga keterbacaan, dan berbagi pengetahuan.
- **Mekanisme:** peninjau membaca deskripsi, membaca diff, mencoba program termasuk kasus tepi, lalu berkomentar pada baris tertentu dengan alasan dan saran, dan memutuskan menyetujui atau meminta perubahan. Penulis membalas tiap komentar: memperbaiki, atau menjelaskan alasannya.
- **Analogi:** teman membaca esai Anda sebelum dikumpulkan. Bedanya: kode bisa dijalankan, sehingga peninjau tidak cukup membaca.
- **Salah kaprah umum:** (1) "Review berarti mencari kesalahan orang." (2) "Kalau sudah disetujui, tanggung jawab pindah ke peninjau." (3) "Komentar harus selalu dituruti."
- **Pendalaman:** [S] Tandai komentar opsional dengan kata `saran:` agar berbeda dari yang wajib.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda meninjau kode penghitung denda perpustakaan. Penulisnya senior yang Anda segani, dan menurut Anda hasilnya salah bila buku dikembalikan tepat pada hari jatuh tempo, tetapi Anda belum yakin. Tulis komentar yang akan Anda kirim, dan sebutkan apa yang Anda lakukan sebelum mengirimnya.
- **Pertanyaan varian:** Sekarang Anda penulisnya, dan peninjau menulis `ini jelek`. Bagaimana Anda membalas?
- **Kriteria tuntas:** mencoba kasus itu lebih dulu; komentar menyebut baris, masukan, hasil yang didapat dan yang diharapkan, berupa pertanyaan atau saran tanpa menilai orang. Varian: meminta contoh konkret, bagian mana dan mengapa, tanpa membalas dengan nada serupa.
- **Jawaban keliru yang lazim:** "Diam saja karena ia senior."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Perintah `sh denda.sh 0` seharusnya mencetak 0. Menurut Anda apa yang dicetak setelah membaca kodenya?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/kerja-tim/coba-k3
  cd ~/labs/dasar/kerja-tim/coba-k3
  printf 'terlambat=$1\nif [ "$terlambat" -ge 0 ]; then echo 1000; else echo 0; fi\n' > denda.sh
  cat denda.sh
  sh denda.sh 0
  sh denda.sh 3
  ```
- **Hasil diharapkan:** keduanya mencetak `1000`; untuk 0 hari seharusnya 0 (`-ge` berarti lebih besar **atau sama**).
- **Gerbang 2:** Mentee menulis satu komentar review lengkap: baris, masukan, hasil, harapan, saran.
