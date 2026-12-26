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
- **Prediksi (pertanyaan ke mentee):** Setelah kredensial benar, apa yang berubah di halaman
  repository GitHub-mu setelah `deploy`? Lalu apa yang Maven lakukan saat project lain meminta
  library yang tidak ada di `~/.m2`?
- **Perintah (token JANGAN dicetak atau ditempel ke chat):**
  ```
  # mentee membuat token di web GitHub, lalu di terminal sendiri:
  read -s GITHUB_TOKEN && export GITHUB_TOKEN
  export GITHUB_ACTOR=<username-github>
  ```
  `~/.m2/settings.xml` (cek dulu apakah sudah ada, jangan menimpa):
  ```
  <settings>
    <servers>
      <server>
        <id>github</id>
        <username>${env.GITHUB_ACTOR}</username>
        <password>${env.GITHUB_TOKEN}</password>
      </server>
    </servers>
  </settings>
  ```
  ```
  chmod 600 ~/.m2/settings.xml
  cd ~/labs/greeting-lib && ./mvnw -q deploy
  ```
  Lalu pakai dari project lain: tambahkan `<repositories>` di `catalog-service/pom.xml`,
  hapus salinan lokal, dan build:
  ```
  <repositories>
    <repository>
      <id>github</id>
      <url>https://maven.pkg.github.com/<owner>/greeting-lib</url>
    </repository>
  </repositories>
  ```
  ```
  rm -rf ~/.m2/repository/id/lab/greeting-lib
  cd ~/labs/catalog-service && ./mvnw -q clean package
  find ~/.m2/repository/id/lab/greeting-lib -name '*.jar'
  ```
- **Hasil diharapkan:** TODO(verify): belum dijalankan. `deploy` berhasil dan paket muncul di tab
  Packages repository GitHub. Build `catalog-service` berhasil dan jar `greeting-lib` kembali
  ada di `~/.m2`, kali ini diunduh dari GitHub Packages.
- **Gerbang 2:** Jelaskan kenapa jar bisa kembali ke `~/.m2` padahal kamu menghapusnya, dan
  kenapa token tidak terlihat di file mana pun di project.
