# K1. Repository remote, distributionManagement, dan deploy [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `deploy` adalah stasiun terakhir lifecycle. Ia mengirim jar dan pom ke **repository
  remote** yang dinamai di `pom.xml`, supaya bisa diakses komputer lain. `install` hanya ke `~/.m2`.
- **Mekanisme:** `pom.xml` library memuat `<distributionManagement><repository>` berisi `id`
  dan `url` tujuan. Untuk GitHub Packages, URL berbentuk
  `https://maven.pkg.github.com/<owner>/<repo>` dengan owner **huruf kecil**. Maven mencari
  kredensial di `settings.xml` pada `<server>` dengan `id` yang **sama persis**.
- **Analogi:** `install` menaruh buku di lemarimu, `deploy` mengirimnya ke perpustakaan umum.
  Perpustakaan tahu siapa kamu dari kartu anggota (kredensial).
- **Contoh konkret:** `greeting-lib` 1.1.0 dikirim ke repository `greeting-lib` milikmu di GitHub.
- **Salah kaprah umum:** (1) "`deploy` sama dengan `install` tapi online." Ia juga butuh
  tujuan dan kredensial. (2) "Release bisa dikirim ulang bila salah." Repository biasanya
  menolak menimpa release. (3) "`id` bebas." `id` di pom dan `settings.xml` harus identik.
- **Yang sampai di repository:** pom, jar, checksum (`.sha1`, `.md5`), dan `maven-metadata.xml`
  (daftar versi). Urutannya pom dan jar dulu, metadata paling akhir. `deploy` juga melewati `install`.
- **Terbukti di percobaan** (server tiruan lokal, bukan GitHub): tanpa `distributionManagement`
  gagal di goal deploy (`repository element was not specified`); tanpa kredensial `HTTP Status: 401`;
  kirim ulang release `HTTP Status: 409`. Tujuan `file://` menerima kiriman ulang dan menimpa.
- **Status HTTP:** `401` identitas tidak diterima, `403` dikenal tetapi tidak berizin, `409`
  versi sudah ada.
- **Catatan GitHub:** `artifactId` hanya huruf kecil, angka, dan tanda hubung. TODO(verify):
  GitHub Packages menolak kirim ulang release (diduga 409 seperti server tiruan).
- **Pendalaman:** [S] repository snapshot vs release. [B] mirror dan proxy ke Maven Central.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menyalin blok `distributionManagement` dari project tim lain. `deploy`
  sukses, tetapi timmu tidak menemukan library itu di repository mereka. Apa yang terjadi, dan
  dari mana kamu membuktikannya?
- **Pertanyaan varian:** Sesudah mengirim library, kamu menghapus `~/.m2` dan `target/` di laptopmu. Apakah
  rekanmu masih bisa memakainya kalau tadi kamu `deploy`? Bagaimana kalau hanya `install`?
- **Kriteria tuntas:** `url` di `distributionManagement` yang menentukan tujuan kirim, jadi library
  masuk ke repository tim lain. Buktinya baris `Uploading to` di log build. Perbaiki `url`, lalu
  `deploy` ulang. Varian: `deploy`: bisa, salinannya ada di repository remote. `install`: tidak,
  satu-satunya salinan ada di laptopmu.
- **Jawaban keliru yang lazim:** "`deploy` hanya perlu internet."

## Hands-on
Latihan ini tanpa GitHub: server tiruan di komputer mentee (`aset/RepoTiruan.java`) meminta
kredensial (401 bila salah) dan menolak menimpa release (409). Ganti `<repo>` dengan path clone.
- **Prasyarat:** `greeting-lib` versi `1.1.0` dari modul 1-02.
- **Prediksi (pertanyaan ke mentee):** `deploy` pertama sengaja tanpa kredensial. Menurut log
  server, berapa berkas yang dicoba dikirim sebelum Maven menyerah?
- **Perintah:** di **terminal kedua**, biarkan server ini tetap jalan sampai modul selesai:
  ```
  java -Xmx64m <repo>/modules/1-03-publish-github-packages/aset/RepoTiruan.java
  ```
  Di terminal pertama, tambahkan di `~/labs/greeting-lib/pom.xml`, di dalam `<project>`:
  ```
  <distributionManagement>
    <repository>
      <id>latihan</id>
      <url>http://localhost:18103/</url>
    </repository>
  </distributionManagement>
  ```
  ```
  cd ~/labs/greeting-lib && ./mvnw -q deploy
  ```
- **Hasil diharapkan:** Build berhasil sampai `install`, lalu gagal di goal `deploy` dengan
  `HTTP Status: 401`. Log server memuat dua baris: `PUT ….pom -> 401` dan `PUT ….jar -> 401`
  (Terverifikasi dengan server tiruan; TODO(verify): pesan GitHub Packages sungguhan.)
- **Gerbang 2:** Jelaskan kenapa gagalnya di tahap `deploy` dan bukan lebih awal.
