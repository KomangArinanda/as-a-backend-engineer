# K2. Round robin dan least connections [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Dua kasir mendapat giliran pelanggan yang sama banyak, tetapi satu kasir jauh lebih lambat. Antreannya terus memanjang.
- **Inti:** Aturan memilih instance disebut algoritma. Round robin bergiliran. Least connections memilih yang sedang mengerjakan paling sedikit.
- **Istilah baru:** algoritma, round robin, least connections; lalu weight, hash.
- **Mekanisme:** Round robin tidak melihat keadaan instance, sehingga instance lambat tetap mendapat giliran. Least connections menghitung request yang sudah dikirim tetapi belum dijawab. Instance lambat menyimpan hitungan itu lebih lama, sehingga lebih jarang dipilih. `weight` memberi porsi lebih besar kepada instance yang lebih kuat. Hash mengirim kunci yang sama ke instance yang sama.
- **Analogi:** Round robin seperti membagi kartu satu per satu. Least connections seperti memilih antrean terpendek. Analogi berhenti di sini: proxy hanya tahu antrean yang ia buat sendiri.
- **Salah kaprah umum:** (1) "Round robin berarti bebannya sama." Yang sama hanya jumlahnya. (2) "Least connections mengukur kesibukan komputer." Ia hanya menghitung request yang belum selesai.
- **Pendalaman:** [S] `random two least_conn`. [B] EWMA.

## Cek pemahaman (gerbang 1)
Ajukan sesudah penjelasan. Jangan bacakan kriteria tuntas.
- **Pertanyaan:** Ada tiga instance. A sedang mengerjakan 2 request, B 0, dan C 1. Tiga request baru datang berurutan dan belum ada satu pun yang selesai. Ke mana masing-masing dikirim dengan least connections? Sebutkan hitungan akhirnya.
- **Pertanyaan varian:** Bagaimana bila memakai round robin yang gilirannya sedang di A?
- **Kriteria tuntas:** Request 1 ke B (B menjadi 1). Request 2 dan 3 mengisi B dan C yang sama-sama 1, urutannya boleh mana saja. Hasil akhir 2, 2, 2. Varian: A, B, C berurutan, hasil 3, 1, 2.

## Hands-on
- **Sebelum mulai:** `/admin/tunda?ms=1000` adalah tombol lab yang membuat satu instance menunggu 1000 milidetik (1 detik) sebelum menjawab. `banyak` mengirim 40 request, empat berjalan bersamaan, lalu menghitung siapa yang menjawab.
- **Prediksi (pertanyaan ke mentee):** `app2` dibuat lambat. Dari 40 request, berapa bagiannya pada round robin dan pada least connections?
- **Perintah 1, round robin dengan satu instance lambat.**
  ```
  cd ~/labs/track8/8-02
  curl -s -X POST 'http://127.0.0.1:58821/admin/tunda?ms=1000'
  banyak
  ```
- **Perintah 2, ganti ke least connections.** Satu baris baru: `least_conn;`.
  ```
  cat > nginx/conf.d/upstream.conf <<'EOF'
  upstream aplikasi {
      least_conn;
      server app1:8080;
      server app2:8080;
  }
  EOF
  muat
  banyak
  ```
- **Perintah 3, kembalikan kecepatan, lalu coba weight.**
  ```
  curl -s -X POST 'http://127.0.0.1:58821/admin/tunda?ms=0'
  cat > nginx/conf.d/upstream.conf <<'EOF'
  upstream aplikasi {
      server app1:8080 weight=3;
      server app2:8080;
  }
  EOF
  muat
  siapa 20
  ```
- **Perintah 4, kembalikan ke susunan biasa.**
  ```
  cat > nginx/conf.d/upstream.conf <<'EOF'
  upstream aplikasi {
      server app1:8080;
      server app2:8080;
  }
  EOF
  muat
  ```
- **Hasil diharapkan:** Round robin: 20 dan 20, kurang lebih 5-6 detik. Least connections: `app1` kurang lebih 36-38 dari 40, kurang lebih 1-2 detik. `weight=3`: 15 `app1` dan 5 `app2`.
- **Gerbang 2:** Minta mentee menjelaskan dari mana least connections tahu bahwa `app2` lambat.
