# K3. Rahasia dan dependency [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Kunci cadangan digantung di dinding, dan gembok yang dibeli
  ternyata model yang sudah diketahui bisa dibuka.
- **Inti:** Rahasia tidak ditulis di kode atau berkas yang dibagikan. Pustaka
  orang lain yang dipakai aplikasi harus diperiksa celahnya secara berkala.
- **Istilah:** *secret* (nilai yang memberi akses, misalnya password atau kunci),
  *dependency* (pustaka buatan orang lain), *CVE* dan *GHSA* (nomor resmi sebuah
  celah).
- **Analogi:** Kunci di bawah keset. Analogi berhenti di sini: salinan berkas
  bisa digandakan tanpa jejak, sehingga rahasia bocor harus diganti.
- **Mekanisme:**
  1. Rahasia dibaca dari variabel lingkungan atau secret manager.
  2. Rahasia yang pernah tertulis dianggap bocor: ganti nilainya (rotasi).
  3. Pemindai mencocokkan nama dan versi pustaka dengan basis data celah.
  4. Temuan diatasi dengan menaikkan versi atau membuang pustaka.
- **Contoh:** `jar` hanyalah arsip, isinya bisa dibaca siapa pun yang memegangnya.
- **Salah kaprah:** "Repo privat, jadi aman." "Sudah dihapus dari berkas, beres."
- **Rangkuman:** rahasia di luar kode; bocor berarti rotasi; pindai pustaka.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah web toko membaca kunci layanan pembayaran dari variabel lingkungan saat
  build, lalu menaruhnya di JavaScript yang diunduh browser. Apakah rahasianya
  aman, dan apa yang Anda ubah?
- **Pertanyaan varian:** Lingkungan latihan dan lingkungan yang dipakai pengguna memakai satu kunci API
  yang sama, lalu kunci di laptop latihan bocor. Apa akibatnya, dan apa yang Anda
  ubah?
- **Kriteria tuntas:** Tidak aman: apa pun yang dikirim ke browser bisa dibaca pengguna; pindahkan
  pemanggilan ke server, lalu rotasi kunci. Varian: data pengguna ikut terancam; rotasi
  kunci, lalu pakai kunci berbeda per lingkungan.
- **Jawaban keliru yang lazim:** "Sudah pakai variabel lingkungan, pasti aman."

## Hands-on
- **Persiapan penjelasan:** `./mvnw package` tidak diperlukan: berkas konfigurasi sudah disalin ke
  `target/classes`. Pemindai butuh internet.
- **Prediksi (pertanyaan ke mentee):** Apakah kunci admin terlihat di hasil build? Apakah ada pustaka bercelah?
- **Perintah:**
  ```
  ./mvnw -q -DskipTests compile
  grep kunci-admin target/classes/application.properties
  python3 pindai.py
  ```
- **Hasil diharapkan:** `lab.kunci-admin=kunci-admin-123`, lalu kurang lebih
  `TEMUAN org.apache.commons:commons-text ...` dan `1 punya celah yang sudah
  diketahui`. Jumlah pustaka dan nomor celah bisa berbeda seiring waktu.
- **Gerbang 2:** Hasil build membawa rahasia, dan pustaka yang tidak dipakai pun tetap terbawa.
