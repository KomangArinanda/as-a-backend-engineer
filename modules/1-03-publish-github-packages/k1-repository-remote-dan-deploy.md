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
- **Catatan GitHub:** `artifactId` hanya huruf kecil, angka, dan tanda hubung. TODO(verify):
  GitHub Packages menolak kirim ulang release (diduga 409 seperti server tiruan).
- **Pendalaman:** [S] repository snapshot vs release. [B] mirror dan proxy ke Maven Central.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `./mvnw install` selalu sukses, tetapi `./mvnw deploy` berhenti dengan pesan bahwa
  `distributionManagement` tidak ada, padahal `settings.xml` sudah berisi token. Apa yang
  kurang, dan kenapa `install` tidak mengeluh?
- **Pertanyaan varian:** Sesudah mengirim library, kamu menghapus `~/.m2` dan `target/` di laptopmu. Apakah
  rekanmu masih bisa memakainya kalau tadi kamu `deploy`? Bagaimana kalau hanya `install`?
- **Kriteria tuntas:** `settings.xml` hanya menyimpan kredensial; tujuan kirim (`id` dan `url`) harus ada di
  `distributionManagement` pada pom. `install` hanya menyalin ke repository lokal, jadi tidak
  butuh tujuan remote. Varian: `deploy`: bisa, salinannya ada di repository remote.
  `install`: tidak, satu-satunya salinan ada di laptopmu.
- **Jawaban keliru yang lazim:** "`deploy` hanya perlu internet."

## Hands-on
- **Prasyarat:** buat repository GitHub **privat** bernama `greeting-lib` di akunmu (lewat web).
- **Prediksi (pertanyaan ke mentee):** Sebelum menjalankan: baris mana di keluaran yang akan
  memberi tahu alamat yang dicoba Maven, dan adakah berkas yang sempat tersimpan di GitHub?
- **Perintah:** tambahkan di `~/labs/greeting-lib/pom.xml`, di dalam `<project>`
  (ganti `<owner>` dengan username GitHub huruf kecil):
  ```
  <distributionManagement>
    <repository>
      <id>github</id>
      <url>https://maven.pkg.github.com/<owner>/greeting-lib</url>
    </repository>
  </distributionManagement>
  ```
  Lalu coba tanpa kredensial dulu (akan gagal, itu disengaja):
  ```
  cd ~/labs/greeting-lib && ./mvnw -q deploy
  ```
- **Hasil diharapkan:** Build berhasil sampai `install`, lalu gagal di goal `deploy` dengan
  `HTTP Status: 401`. Diuji dengan server tiruan; TODO(verify): pesan GitHub Packages sungguhan.
- **Gerbang 2:** Jelaskan kenapa gagalnya di tahap `deploy` dan bukan lebih awal.
