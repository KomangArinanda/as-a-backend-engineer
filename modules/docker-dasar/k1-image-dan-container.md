# K1. Image dan Container [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Image adalah paket beku berisi program beserta semua berkas yang ia butuhkan. Container adalah image yang sedang dijalankan. Dari satu image dapat dibuat banyak container. Perubahan berkas di dalam container tidak mengubah image.
- **Mekanisme:** `docker run` menyiapkan lapisan tulis milik container di atas image, lalu menyalakan satu process di dalamnya. Container berhenti bila process utamanya selesai. Container berbagi kernel Linux komputer (di macOS dan Windows, kernel milik mesin virtual kecil yang dijalankan Docker), sehingga lebih ringan daripada mesin virtual penuh.
- **Analogi:** Image seperti cetakan kue, container seperti kue yang jadi. Analogi berhenti di sini: kue tidak bisa dimatikan lalu dinyalakan lagi.
- **Contoh konkret:** `docker run --rm nginx:alpine ls /tmp` membuat container, menjalankan `ls`, lalu menghapus container itu (`--rm`).
- **Salah kaprah umum:** (1) "Container adalah mesin virtual." (2) "Mengubah berkas di container berarti mengubah image."
- **Pendalaman:** [S] `docker ps -a` juga menampilkan container yang sudah berhenti.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan Anda masuk ke container yang sedang jalan, memperbaiki salah ketik pada halaman web di sana, lalu mengirim image-nya ke dosen. Apa yang dosen lihat, dan mengapa?
- **Pertanyaan varian:** Anda menjalankan `docker run --rm <image> <perintah yang membuat berkas laporan>`. Sesudah selesai, Anda mencari berkas itu di komputer Anda. Apa yang Anda temukan?
- **Kriteria tuntas:** Dosen melihat versi lama karena perubahan hanya ada di lapisan container itu, image tidak berubah; perbaikan harus masuk ke berkas sumber lalu image dibangun ulang. Varian: tidak ada, karena berkas dibuat di dalam container (bukan di komputer) dan `--rm` menghapus container-nya.
- **Jawaban keliru yang lazim:** "Image otomatis ikut terbarui."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Container pertama membuat berkas di `/tmp`. Apakah container kedua dari image yang sama melihatnya?
- **Perintah:**
  ```
  docker run --rm nginx:alpine sh -c 'echo halo > /tmp/catatan.txt; ls /tmp'
  docker run --rm nginx:alpine ls /tmp
  docker image ls nginx:alpine
  ```
- **Hasil diharapkan:** perintah pertama mencetak `catatan.txt`; perintah kedua tidak mencetak apa pun; perintah ketiga menampilkan satu image (ukuran bisa berbeda). Pertama kali, Docker mengunduh image lebih dulu.
- **Gerbang 2:** Mentee menyebut bahwa tiap `run` membuat container baru yang berangkat dari isi image yang sama.
