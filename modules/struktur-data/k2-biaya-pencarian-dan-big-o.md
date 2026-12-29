# K2. Biaya pencarian dan Big-O [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Biaya** sebuah operasi adalah banyaknya langkah yang dibutuhkan. **Big-O** menyatakan bagaimana biaya itu tumbuh ketika jumlah data (n) membesar.
- **Mekanisme:** Periksa satu per satu (`ArrayList.contains`): O(n). Data terurut lalu dibelah dua (binary search): O(log n). `HashSet`/`HashMap` menghitung tempat dari isi key: rata-rata O(1). Membangun Set dari n data sendiri berbiaya O(n), dan memakai memori tambahan.
- **Analogi:** Mencari nama di tumpukan kertas acak, di kamus, dan di loker bernomor. Analogi berhenti di loker: beberapa key bisa jatuh ke tempat yang sama, sehingga O(1) adalah rata-rata.
- **Salah kaprah umum:** (1) "O(1) berarti instan." Artinya tidak tumbuh bersama n. (2) "Waktu sekali ukur adalah angka pasti." Waktu berubah antar mesin dan antar percobaan. (3) "Set selalu lebih baik." Untuk data kecil atau satu kali pencarian, belum tentu sepadan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah method memeriksa 3 kali pada data 300 ribu, lalu data tidak dipakai lagi. Teman Anda ingin membuat `HashSet` dahulu agar "O(1)". Bagaimana pendapat Anda, dengan perkiraan jumlah langkah?
- **Pertanyaan varian:** Sebuah operasi butuh 2 ms untuk 10 ribu data dan 200 ms untuk 1 juta data. Pola pertumbuhan apa yang paling cocok, dan apa yang terjadi pada 10 juta?
- **Kriteria tuntas:** Membandingkan: tiga pencarian linear paling banyak sekitar 900 ribu langkah, membangun Set 300 ribu langkah (masing-masing lebih mahal) ditambah memori, jadi keuntungannya kecil atau tidak ada; bila pencariannya ribuan kali, Set menang. Varian: kira-kira O(n), sekitar 2 detik.
- **Jawaban keliru yang lazim:** "HashSet selalu lebih cepat." "200 ms berarti O(n²)."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah menjalankan program sekali, mentee akan menambah ukuran `400_000`. Berapa kira-kira rata-rata langkah satu per satu dan belah dua untuk ukuran itu?
- **Perintah:**
  ```
  mkdir -p ~/labs/struktur-data/coba
  cd ~/labs/struktur-data/coba
  cp <path-repo>/modules/struktur-data/aset/contoh/Ukur.java .
  java -Xmx256m Ukur.java
  ```
- **Hasil diharapkan:** tiga baris: `n=1000 satu-satu=500 belah-dua=8`, `n=10000 satu-satu=4996 belah-dua=12`, `n=100000 satu-satu=49951 belah-dua=15`, masing-masing diakhiri `ketemu-di-set=1000`. Sesudah `400_000` ditambahkan ke daftar ukuran: `n=400000 satu-satu=199801 belah-dua=17`.
- **Gerbang 2:** Mentee menjelaskan kolom mana yang tumbuh sepuluh kali dan mana yang hanya bertambah sedikit, serta mengapa belah dua mensyaratkan data terurut.
