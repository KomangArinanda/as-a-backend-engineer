# Break-it

Hanya di lab (laptop atau VPS). Jalankan skill `preflight` (kategori Break-it) dulu.
Pastikan tugas mandiri sudah lolos review hasil.

Sabotase dilakukan skrip `aset/rusak.sh` supaya penyebabnya tidak terbaca dari perintah.
Berikan ke mentee hanya baris perintahnya (ganti `<repo>` dengan path clone ini), dan jangan
buka atau tampilkan isi skrip. Cadangannya ada di `~/labs/.cadangan-breakit/1-02/`.

## Skenario 1: Versi yang tidak pernah dipasang
- **Prasyarat:** `catalog-service` memakai `greeting-lib` versi `1.1.0` dan build berhasil.
- **Sabotase (perintah):**
  ```
  bash <repo>/modules/1-02-library-sendiri/aset/rusak.sh 1
  cd ~/labs/catalog-service && ./mvnw clean package
  ```
- **Gejala:** `BUILD FAILURE`, "Could not resolve dependencies" dan "Could not find artifact
  id.lab:greeting-lib:jar:1.2.0 in central". Sesudahnya folder `1.2.0` muncul di repository
  lokal, isinya hanya berkas `*.lastUpdated` (catatan gagal), bukan jar.
- **Petunjuk 1 (penuntun):** Artifact dengan versi berapa yang dicari, dan di mana Maven mencarinya?
- **Petunjuk 2 (arah):** Lihat isi `~/.m2/repository/id/lab/greeting-lib/`. Versi apa saja
  yang benar-benar ada?
- **Akar masalah:** Dependency menunjuk versi yang tidak pernah di-`install`.
- **Perbaikan benar:** Samakan versi dengan yang terpasang, atau `install` versi yang dimaksud.
- **Pemulihan lab:** `bash <repo>/modules/1-02-library-sendiri/aset/rusak.sh pulih`, lalu
  `cd ~/labs/catalog-service && ./mvnw clean package`
- **Pertanyaan pencegahan:** "Bagaimana kamu mengecek versi apa yang tersedia sebelum
  menulisnya di pom?"

## Skenario 2: Library yang hanya ada di komputerku
- **Prasyarat:** pom sudah dipulihkan, build berhasil.
- **Sabotase (perintah):** (meniru komputer rekanmu)
  ```
  bash <repo>/modules/1-02-library-sendiri/aset/rusak.sh 2
  cd ~/labs/catalog-service && ./mvnw clean package
  ```
- **Gejala:** `BUILD FAILURE` karena `greeting-lib` tidak ditemukan, padahal tidak ada yang
  diubah di project ("Could not find artifact id.lab:greeting-lib:jar:1.1.0 in central").
- **Petunjuk 1 (penuntun):** Apa yang berbeda antara kondisi sekarang dan kondisi 5 menit lalu
  saat build masih berhasil?
- **Petunjuk 2 (arah):** Cek `find ~/.m2/repository/id/lab -type f`. Berkas apa yang ada, apa
  yang tidak ada, dan siapa yang seharusnya menaruhnya di sana?
- **Akar masalah:** Library hanya pernah dipasang ke repository lokal. Di komputer tanpa
  salinan itu, tidak ada yang bisa menyediakannya.
- **Perbaikan benar:** Di dunia nyata: terbitkan library ke repository yang bisa diakses
  semua pemakai (modul 1-03). Di lab: pulihkan folder.
- **Pemulihan lab:** `bash <repo>/modules/1-02-library-sendiri/aset/rusak.sh pulih`, lalu
  `cd ~/labs/catalog-service && ./mvnw clean package`. Skrip menyingkirkan dulu folder `id/lab`
  buatan build yang gagal, jadi folder asli tidak bersarang di dalamnya.
- **Pertanyaan pencegahan:** "Kalau timmu ada 5 orang, bagaimana semua bisa memakai library ini?"
