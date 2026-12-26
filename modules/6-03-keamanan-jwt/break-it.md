# Break-it

Hanya di lab (`~/labs/spring/6-03`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.
`S=src/main/java/lab/idp/toko`. Berkas sabotase disalin, lalu dihapus saat Pemulihan.

## Skenario 1: Order dibaca dengan token buatan sendiri
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-03 && S=src/main/java/lab/idp/toko; mkdir -p $S/keamanan
  cp $A/breakit/MobileSecurityConfig.java $S/keamanan/
  nyala
  PALSU=$(ALG=none ISS=ngawur UMUR=-999 token 2 ADMIN)
  api /api/v1/orders/102 -H "$(pakai $PALSU)"
  api /api/v1/orders/102 -H "$(pakai $PALSU)" -H 'X-Client: mobile'
  ```
  Beri tahu mentee: "Log menunjukkan order pelanggan 2 dibaca oleh 'admin' yang tidak pernah kita
  terbitkan tokennya. Permintaannya membawa header `X-Client: mobile`."
- **Gejala:** token yang sama `401` tanpa header itu, `200` dengannya.
- **Petunjuk 1 (penuntun):** Berapa `SecurityFilterChain` di aplikasimu?
  (`grep -rn 'SecurityFilterChain' src/main/java`)
- **Petunjuk 2 (arah):** Bandingkan apa yang dilakukan filter itu dengan daftar periksa K2.
- **Akar masalah:** chain kedua berprioritas lebih tinggi, cocok untuk header yang dikendalikan
  klien, dan filternya hanya **mendekode** payload: tanpa signature, algoritma, `exp`, `iss`, `aud`.
- **Perbaikan benar:** hapus chain dan filter itu; klien mobile memakai chain utama dengan token
  yang sah. **Bukan perbaikan:** menambah cek `exp` saja ke filter itu, atau mengganti nama header.
  Bukti: kedua perintah menjadi `401`.
- **Pemulihan lab:**
  ```
  mati; rm -f $S/keamanan/MobileSecurityConfig.java
  nyala; api /api/v1/orders/102 -H "$(pakai $PALSU)" -H 'X-Client: mobile' | tail -1; mati
  ```
- **Pertanyaan pencegahan:** "Tes apa yang gagal begitu ada jalur yang menerima token tanpa
  signature, di header apa pun?"

## Skenario 2: Struk milik orang lain
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-03 && S=src/main/java/lab/idp/toko
  cp $A/breakit/StrukController.java $S/order/
  nyala
  api /api/v1/orders/102 -H "$(pakai $(token 1))"
  api /api/v1/orders/102/struk -H "$(pakai $(token 1))"
  ```
  Beri tahu mentee: "Pelanggan 1 mengunggah tangkapan layar struk milik orang lain. Semua endpoint
  wajib login, dan pemeriksaan keamanan lulus."
- **Gejala:** order `102` dijawab `404`, struknya `200` berisi data pelanggan 2.
- **Petunjuk 1 (penuntun):** Endpoint mana saja yang mengambil order dari repository?
  (`grep -rn 'findById' src/main/java`)
- **Petunjuk 2 (arah):** `isAuthenticated()` menjawab pertanyaan yang mana dari K4?
- **Akar masalah:** endpoint baru hanya memastikan pemanggil sudah login, tidak membandingkan
  pemilik order.
- **Perbaikan benar:** satu method pengambil order yang memeriksa pemilik (atau admin), dipakai
  `GET /{id}` dan struk. Bukti: pelanggan 1 mendapat `404`, pelanggan 2 dan admin `200`.
  **Bukan perbaikan:** menyembunyikan tombol di aplikasi, atau id acak.
- **Pemulihan lab:** endpoint struk boleh dibuang.
  ```
  mati; rm -f $S/order/StrukController.java
  nyala; api /api/v1/orders/102/struk -H "$(pakai $(token 1))" | tail -1; mati
  ```
  Status akhir `404`.
- **Pertanyaan pencegahan:** "Bagaimana tes dengan dua pengguna memaksa tiap endpoint baru
  membuktikan cek kepemilikannya?"
