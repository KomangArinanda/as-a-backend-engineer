# K2. Round robin dan least connections [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Algoritma menentukan instance mana yang mendapat request berikutnya.
- **Mekanisme:** Round robin memberi giliran berurutan, sesuai `weight`. Least connections memilih instance dengan koneksi aktif paling sedikit (juga memperhitungkan `weight`), sehingga instance yang lambat, yang menahan koneksinya lebih lama, mendapat lebih sedikit. Hash (`ip_hash`, `hash`) memetakan kunci yang sama ke instance yang sama.
- **Analogi:** Round robin membagi kartu satu per satu. Least connections memilih antrean kasir yang paling pendek.
- **Salah kaprah umum:** (1) "Round robin berarti bebannya sama." Jumlah request sama, biaya tiap request dan kecepatan instance tidak. (2) "Least connections mengukur CPU." Ia hanya menghitung koneksi aktif yang diketahui proxy itu.
- **Pendalaman:** [S] `random two least_conn`, consistent hashing. [B] Algoritma berbasis latensi (EWMA).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dengan least connections, instance yang baru menyala langsung mendapat sebagian besar request, lalu latensinya melonjak beberapa menit. Jelaskan dan usulkan pencegahan.
- **Pertanyaan varian:** Bagaimana bila satu instance rusak dan menjawab error dalam 1 milidetik?
- **Kriteria tuntas:** Instance baru belum punya koneksi sehingga selalu terpilih, sementara ia belum hangat (JIT, cache, pool); pencegahan: warm-up sebelum didaftarkan, naikkan porsi bertahap (`weight`/slow start). Varian: koneksinya cepat selesai sehingga terlihat paling longgar dan menarik traffic; perlu health check yang mengeluarkannya.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `app2` dibuat lambat 1 detik per request. Dari 40 request dengan 4 berjalan bersamaan, berapa bagian `app2` pada round robin dan pada least connections?
- **Perintah:**
  ```
  cd ~/labs/track8/8-02
  curl -s -X POST 'http://127.0.0.1:58821/admin/tunda?ms=1000'
  banyak
  sed -i 's/upstream aplikasi {/&\n    least_conn;/' nginx/conf.d/upstream.conf
  muat
  banyak
  curl -s -X POST 'http://127.0.0.1:58821/admin/tunda?ms=0'
  sed -i 's/least_conn;//; s/app1:8080;/app1:8080 weight=3;/' nginx/conf.d/upstream.conf
  muat
  siapa 20
  sed -i 's/ weight=3//' nginx/conf.d/upstream.conf
  muat
  ```
- **Hasil diharapkan:** Round robin: 20 dan 20, total kurang lebih 5-6 detik. Least connections: `app1` mendapat sebagian besar (kurang lebih 36-38 dari 40), total turun menjadi kurang lebih 1-2 detik. `weight=3`: 15 `app1` dan 5 `app2`.
- **Gerbang 2:** Minta mentee menjelaskan dari mana least connections tahu bahwa `app2` lambat.
