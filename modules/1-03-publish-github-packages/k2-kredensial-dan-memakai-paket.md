# K2. Kredensial di settings.xml dan memakai paket remote [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kredensial (username dan token) ditulis di `~/.m2/settings.xml`, **bukan** di
  `pom.xml`, karena pom ikut di-commit dan dibaca semua orang. Token tidak ditulis polos: ia
  dirujuk dari environment variable.
- **Mekanisme:** `settings.xml` punya `<server>` dengan `id` yang sama dengan repository.
  Nilai password diisi `${env.GITHUB_TOKEN}` sehingga token hanya ada di environment.
  Token dibuat di GitHub: personal access token **classic** (satu-satunya yang diterima GitHub
  Packages), scope `write:packages` untuk publish dan `read:packages` untuk memakai.
  Untuk **memakai** paket, project pemakai menambahkan `<repositories>` ke URL yang sama
  (atau `https://maven.pkg.github.com/<owner>/*`), dan juga butuh `<server>` yang sama
  bila paketnya privat. Selanjutnya resolusi Maven sama seperti sebelumnya.
- **Analogi:** pom itu papan pengumuman, `settings.xml` itu dompetmu. Kunci tidak ditempel di papan.
- **Contoh konkret:** `catalog-service` menarik `greeting-lib:1.1.0` dari GitHub Packages
  setelah salinan lokalnya dihapus.
- **Salah kaprah umum:** (1) "Taruh token di pom supaya CI jalan." Itu membocorkannya ke
  seluruh riwayat Git. (2) "Token yang terlanjur ter-commit cukup dihapus dari file."
  Ia sudah ada di riwayat: harus dicabut (revoke) dan dibuat ulang. (3) "Token boleh dibagikan di chat."
- **Terbukti di percobaan** (server tiruan lokal): pemakai meminta pom dulu, mendapat 401, lalu
  mengulang dengan kredensial. Build kedua tidak mengunduh apa pun. Versi yang pernah dicari
  sebelum terbit meninggalkan `*.lastUpdated`; build berikutnya gagal tanpa bertanya ke server
  (`This failure was cached`) sampai dipaksa dengan `-U`.
- **Pendalaman:** [S] `chmod 600 ~/.m2/settings.xml`. [B] enkripsi password Maven.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah langkah di pipeline mencetak `settings.xml` yang nilainya sudah diisi, dan log
  itu bisa dibaca seluruh perusahaan. Apa yang kamu lakukan, berurutan?
- **Pertanyaan varian:** Rekanmu gagal mengunduh library padahal `settings.xml`-nya sama persis denganmu dan
  memakai `${env.GITHUB_TOKEN}`. Sebutkan dua kemungkinan penyebab di mesinnya.
- **Kriteria tuntas:** Cabut token di GitHub dulu (anggap sudah bocor), buat token baru, simpan sebagai secret
  pipeline, lalu hentikan langkah yang mencetaknya. Menghapus log saja tidak cukup. Varian:
  `GITHUB_TOKEN` tidak diset di shell-nya (Maven mengirim teks `${env.GITHUB_TOKEN}` apa
  adanya), atau tokennya tidak punya izin `read:packages` atau sudah kedaluwarsa.
- **Jawaban keliru yang lazim:** "Hapus file lalu commit lagi."

## Hands-on
Lanjutan K1, masih dengan server tiruan. Kredensial ditaruh di berkas terpisah
`~/labs/settings-latihan.xml` (dipakai lewat `-s`), jadi `~/.m2/settings.xml` tidak disentuh.
Versi untuk GitHub ada di `lab.md`.
- **Prediksi (pertanyaan ke mentee):** Sesudah `catalog-service` berhasil mengunduh library, kamu
  menjalankan `unset LATIHAN_TOKEN` lalu build lagi. Berhasil atau gagal, dan kenapa?
- **Perintah (token JANGAN dicetak atau ditempel ke chat).** Buat `~/labs/settings-latihan.xml`:
  ```
  <settings>
    <servers>
      <server>
        <id>latihan</id>
        <username>mentee</username>
        <password>${env.LATIHAN_TOKEN}</password>
      </server>
    </servers>
  </settings>
  ```
  Kirim, lalu kirim **sekali lagi** tanpa mengubah apa pun:
  ```
  chmod 600 ~/labs/settings-latihan.xml
  export LATIHAN_TOKEN=$(cat ~/labs/repo-tiruan/token)
  cd ~/labs/greeting-lib && ./mvnw -q -s ~/labs/settings-latihan.xml deploy
  ./mvnw -q -s ~/labs/settings-latihan.xml deploy
  ```
  Pakai dari server. Tambahkan di `catalog-service/pom.xml`, di dalam `<project>`:
  ```
  <repositories>
    <repository>
      <id>latihan</id>
      <url>http://localhost:18103/</url>
    </repository>
  </repositories>
  ```
  ```
  mv ~/.m2/repository/id/lab/greeting-lib ~/labs/greeting-lib-cadangan
  cd ~/labs/catalog-service && ./mvnw -s ~/labs/settings-latihan.xml clean package -DskipTests
  unset LATIHAN_TOKEN
  ./mvnw -s ~/labs/settings-latihan.xml clean package -DskipTests
  export LATIHAN_TOKEN=$(cat ~/labs/repo-tiruan/token)
  ```
  **Catatan gagal dan `-U`.** Di `catalog-service`, ubah versi `greeting-lib` ke `1.3.0` (belum
  terbit) dan build. Lalu "rekanmu" menerbitkannya dari repository lokal yang terpisah:
  ```
  cd ~/labs/catalog-service && ./mvnw -q -s ~/labs/settings-latihan.xml clean package -DskipTests
  find ~/.m2/repository/id/lab/greeting-lib/1.3.0 -type f
  # ubah <version> greeting-lib jadi 1.3.0, lalu:
  cd ~/labs/greeting-lib && ./mvnw -q -s ~/labs/settings-latihan.xml -Dmaven.repo.local=$HOME/labs/m2-rekan clean deploy
  cd ~/labs/catalog-service && ./mvnw -q -s ~/labs/settings-latihan.xml clean package -DskipTests
  ./mvnw -q -s ~/labs/settings-latihan.xml -U clean package -DskipTests
  ```
  Sesudahnya kembalikan versi ke `1.1.0` di kedua `pom.xml`. Mengulang latihan dari awal: matikan
  server, `mv ~/labs/repo-tiruan ~/labs/repo-tiruan-lama`, lalu nyalakan lagi.
- **Hasil diharapkan** (terverifikasi dengan server tiruan): `deploy` pertama berhasil, kedua
  gagal `HTTP Status: 409`. Build pertama memuat `Downloaded from latihan`, dan log server
  menunjukkan 401 lalu 200. Build tanpa token tetap sukses tanpa menghubungi server. Versi
  `1.3.0`: gagal `Could not find artifact`, lalu `*.lastUpdated`; sesudah terbit masih gagal
  (`This failure was cached`, tanpa baris baru di log server); dengan `-U` sukses.
  Maven versi baru juga bisa menulis `WARNING … Using credentials of server … repositoryOrigins`
  pada build konsumen: itu peringatan, bukan kegagalan.
- **Gerbang 2:** Jelaskan kenapa build sesudah rekanmu menerbitkan masih gagal, dan siapa yang
  memutuskannya: server atau komputermu?
