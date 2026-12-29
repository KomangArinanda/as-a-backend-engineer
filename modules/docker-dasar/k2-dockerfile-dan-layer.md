# K2. Dockerfile dan Layer [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Dockerfile adalah berkas teks berisi langkah membuat image. `docker build` menjalankannya dari atas ke bawah. Hasil tiap langkah disimpan sebagai layer dan dapat dipakai ulang (cache).
- **Mekanisme:** `FROM` memilih image dasar, `WORKDIR` memilih folder kerja, `COPY` memasukkan berkas, `RUN` menjalankan perintah saat build, `CMD` mencatat perintah bawaan saat container dinyalakan. Docker memakai ulang layer bila instruksi dan berkas yang dipakainya tidak berubah. Begitu satu layer dibuat ulang, semua layer di bawahnya juga dibuat ulang.
- **Analogi:** Resep yang tiap langkahnya difoto; kalau langkah 3 berubah, foto langkah 3 ke bawah diambil ulang. Analogi berhenti di sini: Docker membandingkan berkas, bukan ingatan juru masak.
- **Contoh konkret:** Dockerfile `FROM nginx:alpine` dengan satu `RUN` dan satu `COPY`.
- **Salah kaprah umum:** (1) "`RUN` dan `CMD` sama saja." (2) "Mengubah berkas sumber otomatis mengubah image."
- **Pendalaman:** [S] Berkas `.dockerignore` mencegah berkas tertentu ikut dikirim ke proses build.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Seseorang menulis `RUN java App` sebagai baris terakhir Dockerfile untuk aplikasi server, bukan `CMD`. Apa yang terjadi saat `docker build`?
- **Pertanyaan varian:** Sebaliknya, `javac App.java` dipindahkan dari `RUN` ke `CMD` (sebelum `java App`). Apa bedanya ketika lima container dinyalakan dari image itu?
- **Kriteria tuntas:** `RUN` dijalankan saat build, sehingga server menyala di tengah build dan build tidak pernah selesai; perintah menyalakan aplikasi tempatnya di `CMD`. Varian: compile diulang di tiap container, start lebih lambat, dan kesalahan compile baru ketahuan saat dijalankan.
- **Jawaban keliru yang lazim:** "Server langsung bisa diakses sesudah build."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah build, Anda mengubah `pesan.txt` lalu langsung `docker run` lagi. Teks mana yang tampil?
- **Perintah:** buat berkas `Dockerfile` di folder `coba` dengan editor (mis. `nano Dockerfile`), isinya:
  ```
  FROM nginx:alpine
  RUN echo "dibuat saat build" > /asal.txt
  COPY pesan.txt /pesan.txt
  CMD ["cat", "/asal.txt", "/pesan.txt"]
  ```
  ```
  cd ~/labs/docker-dasar/coba
  printf 'Halo dari build pertama\n' > pesan.txt
  docker build -t coba-pesan .
  docker run --rm coba-pesan
  printf 'Pesan sudah diubah\n' > pesan.txt
  docker run --rm coba-pesan
  docker build --progress=plain -t coba-pesan .
  docker run --rm coba-pesan
  ```
- **Hasil diharapkan:** dua `run` pertama mencetak `dibuat saat build` dan `Halo dari build pertama`. Pada build kedua, langkah `RUN` bertanda `CACHED` sedangkan `COPY` tidak. `run` terakhir mencetak `Pesan sudah diubah`.
- **Gerbang 2:** Mentee membedakan waktu build dari waktu run, dan menjelaskan mengapa `RUN` tidak diulang.
