# Break-it

Hanya di lab (`~/labs/spring/6-01`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.
Semua berkas yang tertulis tetap di dalam folder lab. `W=src/main/java/lab/idp/berkas/web`.

## Skenario 1: Semua endpoint hilang setelah restart
- **Prasyarat:** tugas mandiri lolos review hasil, dan belum ada `application.properties` di akar
  proyek (`ls application.properties` gagal).
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-01 && W=src/main/java/lab/idp/berkas/web
  cp $A/breakit/ImporBerkasController.java $W/
  nyala
  sh $A/breakit/rekan1.sh
  api /api/v1/files/00000000-0000-0000-0000-000000000000
  mati; nyala
  api /api/v1/files/00000000-0000-0000-0000-000000000000
  ```
  Beri tahu mentee: "Semalam mitra memakai endpoint impor buatan rekanmu. Pagi ini aplikasi
  di-restart, dan sekarang semua endpoint `404`. Tidak ada commit baru."
- **Gejala:** sebelum restart `404` berbentuk Problem Details (`berkas tidak ditemukan`); sesudah
  restart `404` dengan bentuk lain, untuk semua URL.
- **Petunjuk 1 (penuntun):** Baca baris `Tomcat started` di `app.log`. Dari mana nilai itu datang,
  kalau `src/main/resources` tidak berubah? (`git` tidak membantu di sini; lihat akar proyek.)
- **Petunjuk 2 (arah):** Siapa yang menulis berkas itu, dan nama siapa yang dipakai?
  (`grep -rn getOriginalFilename src/main/java`)
- **Akar masalah:** `getOriginalFilename()` dipakai langsung sebagai path. `../../` keluar dari
  `data/upload` ke akar proyek, dan Spring Boot membaca `application.properties` di folder kerja
  dengan prioritas di atas yang ada di dalam aplikasi.
- **Perbaikan benar:** endpoint impor memakai service penyimpanan yang sama (nama UUID, periksa
  nama dan tipe), atau dibuang. Hapus juga berkas yang tertanam.
  ```
  mati; rm application.properties $W/ImporBerkasController.java
  nyala && api /api/v1/files/00000000-0000-0000-0000-000000000000; mati
  ```
  **Bukan perbaikan:** menghapus `application.properties` saja (bisa ditanam lagi), atau
  `replace("../", "")` pada nama.
- **Pemulihan lab:** perintah perbaikan di atas sudah mengembalikan keadaan.
- **Pertanyaan pencegahan:** "Kalau proses aplikasi hanya boleh menulis ke folder data, apa yang
  terjadi pada serangan ini?"

## Skenario 2: Foto profil yang menjalankan skrip
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-01 && W=src/main/java/lab/idp/berkas/web
  cp $A/breakit/AvatarController.java $W/
  nyala
  sh $A/breakit/rekan2.sh
  ```
  Beri tahu mentee: "Tim keamanan melaporkan: membuka foto profil salah satu pengguna menjalankan
  JavaScript di domain kita. Endpoint avatar 'hanya menerima gambar'."
- **Gejala:** upload diterima, URL `/publik/...html`, dan respons `Content-Type: text/html` berisi
  `<script>`.
- **Petunjuk 1 (penuntun):** Dari mana endpoint itu tahu berkasnya gambar? Siapa yang mengisi
  nilai itu?
- **Petunjuk 2 (arah):** Siapa yang memilih `Content-Type` saat berkas diambil lagi, dan
  berdasarkan apa?
- **Akar masalah:** percaya `Content-Type` klien; ekstensi dari nama klien; dan hasilnya disajikan
  langsung dari web root, yang menebak tipe dari ekstensi.
- **Perbaikan benar:** deteksi dari isi dengan allow-list (service yang sama), dan sajikan lewat
  endpoint unduh, bukan resource handler. Cara tercepat di lab: buang endpoint itu, hapus berkas
  publik, dan arahkan avatar ke `POST /api/v1/files`.
  ```
  mati; rm $W/AvatarController.java data/publik/*; rmdir data/publik
  nyala && api /api/v1/files -F 'file=@contoh/foto.html;type=image/png'; mati
  ```
  Jawabannya `415`. **Bukan perbaikan:** menolak ekstensi `.html` saja (`.svg`, `.xhtml`, dan
  lainnya tetap lolos), atau mengecek `getContentType()` lebih ketat.
- **Pemulihan lab:** perintah perbaikan di atas sudah mengembalikan keadaan.
- **Pertanyaan pencegahan:** "Aturan review apa yang menangkap folder upload yang ikut disajikan
  sebagai statis?"
