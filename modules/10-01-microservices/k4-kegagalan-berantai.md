# K4. Kegagalan berantai, timeout, retry, dan jawaban cadangan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Satu layanan kecil melambat, lalu seluruh aplikasi ikut tidak menjawab.
- **Inti:** *Cascading failure* adalah gangguan yang menjalar ke pemanggil karena pekerjanya habis untuk menunggu.
  Penahannya: batas waktu, jawaban cadangan, retry yang dibatasi, dan pemutus.
- **Istilah:** *thread pool* (kumpulan pekerja yang jumlahnya terbatas), *timeout* (batas waktu menunggu),
  *connect timeout* (menunggu sambungan), *read timeout* (menunggu jawaban), *fallback* (jawaban cadangan),
  *retry* (mencoba lagi), *circuit breaker* (berhenti mencoba sementara sesudah gagal berkali-kali).
- **Analogi:** Kasir yang menunggu telepon gudang sementara antrean memanjang. Analogi berhenti di sini: kasir
  manusia berinisiatif menutup telepon, program hanya melakukannya bila diberi batas.
- **Mekanisme:**
  1. A memanggil B, B memanggil C. C melambat.
  2. Thread B menunggu C sampai habis; thread A menunggu B sampai habis.
  3. Request yang tidak butuh C pun antre, karena tidak ada thread kosong.
  4. Timeout membebaskan thread; fallback membuat jawaban tetap berguna.
  5. Batas pemanggil harus lebih panjang daripada batas yang dipanggil ditambah kerjanya, agar fallback sempat
     sampai.
  6. Retry menambah beban; lakukan di satu lapis, sedikit, berjeda, dan hanya untuk operasi idempotent.
- **Contoh:** tiga percobaan di dua lapis mengubah 10 request pengguna menjadi 90 request ke layanan sakit.
- **Salah kaprah:** "Timeout panjang lebih aman." "Retry menyelesaikan gangguan." "Fallback untuk apa saja";
  stok dan pembayaran tidak boleh dikarang.
- **Rangkuman:** selalu pasang timeout; fallback hanya untuk yang boleh kira-kira; retry dibatasi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Halaman film memanggil service rekomendasi (bisa lambat) dan service tiket. Service rekomendasi
  menggantung. Apa yang Anda pasang, dan apa yang ditampilkan?
- **Pertanyaan varian:** Service A memanggil dua service berurutan, tiap panggilan berbatas 2 detik
  dan punya cadangan. Pemanggil A menyerah sesudah 3 detik. Keduanya menggantung. Apa yang diterima pemanggil A?
- **Kriteria tuntas:** timeout pendek pada panggilan rekomendasi, bagian itu dikosongkan atau diisi daftar umum,
  tiket tetap jalan. Varian: tidak ada jawaban, karena A baru
  selesai sekitar detik ke-4; batasnya perlu dipendekkan atau panggilannya dijalankan bersamaan.
- **Jawaban keliru yang lazim:** "Tambah retry sampai berhasil."

## Hands-on
- **Persiapan penjelasan:** `gudang.py` adalah service tiruan di port 59012. Berkas `gudang.lambat` berisi lama
  tundaan. `curl -m 1` berarti menyerah sesudah 1 detik. Pastikan `mati` sudah dijalankan.
- **Prediksi (pertanyaan ke mentee):** Dengan tundaan 5 detik, apa yang dicetak `ukur -m 1`?
- **Perintah:**
  ```
  python3 gudang.py > gudang.log 2>&1 & G=$!
  sleep 1
  ukur() { curl -s -o /dev/null -w '%{http_code} %{time_total}\n' "$@" localhost:59012/estimasi; }
  ukur
  echo 5 > gudang.lambat
  ukur
  ukur -m 1
  rm gudang.lambat
  kill $G; wait $G 2>/dev/null
  ```
- **Hasil diharapkan:** `200` dalam sekejap, `200` sesudah sekitar 5 detik, lalu `000` sesudah sekitar 1 detik
  (`000` berarti tidak ada jawaban yang diterima).
- **Gerbang 2:** Batas waktu tidak mempercepat gudang; ia menentukan berapa lama penanya tertahan.
