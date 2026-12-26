# K3. SNAPSHOT dan release dalam praktik [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `-SNAPSHOT` berarti "versi yang masih dikerjakan": isinya boleh berubah walau
  nomornya sama. Versi tanpa `-SNAPSHOT` adalah **release**, yang dianggap **tidak boleh berubah**
  setelah diterbitkan. Kalau ada perbaikan, terbitkan nomor baru mengikuti semantic versioning
  (bug: PATCH, fitur kompatibel: MINOR, perubahan yang merusak: MAJOR).
- **Mekanisme:** `install` di komputermu **selalu menimpa** berkas versi itu di `~/.m2`, baik
  SNAPSHOT maupun release, dan build konsumen berikutnya memakai isi baru tanpa mengubah `pom`.
  Yang tidak diambil ulang adalah **salinan release yang diunduh dari remote**: Maven menganggap
  release tetap. SNAPSHOT dari remote diperiksa berkala, dan `-U` memaksa pemeriksaan sekarang.

  | Keadaan versi release `1.1.0` | Isi yang dipakai konsumen |
  |---|---|
  | `install` ulang di komputer yang sama | isi baru, sesudah konsumen dibangun ulang |
  | sudah terunduh dari remote, lalu isi di remote diganti | tetap isi lama, juga dengan `-U` |

  Karena itu menimpa release yang sudah dibagikan membuat komputer berbeda memegang isi berbeda
  dengan nomor sama. `~/.m2` tidak melarangmu; larangannya janji ke pemakai.
- **Terbukti di percobaan:** `1.1.0` di-`install` dua kali dengan teks berbeda, konsumen yang
  dibangun ulang mencetak teks kedua. Release di server tiruan yang isinya diganti tidak diunduh
  ulang, juga dengan `-U`. Komputer tanpa salinan mendapat isi baru.
- **Analogi:** SNAPSHOT itu draf yang masih di meja editor. Release itu buku yang sudah dicetak:
  kalau ada salah ketik, terbitkan edisi baru, jangan mengganti isi buku yang sudah beredar.
- **Contoh konkret:** kamu menambah method `farewell` lalu menaikkan versi dari `1.0.0` ke `1.1.0`.
- **Salah kaprah umum:** (1) "Menimpa versi yang sama itu praktis." Itu sumber bug yang sulit dilacak.
  (2) "SNAPSHOT cocok untuk produksi." Isinya bisa berubah, jadi tidak boleh. (3) "Nomor versi
  dipilih bebas." Mengikuti makna MAJOR.MINOR.PATCH membuat pemakai bisa menebak risikonya.
- **Pendalaman:** [S] `./mvnw -U`, `versions:set` (TODO(verify)). [B] versi range dan pra-rilis.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Library kamu versi `1.4.2`. Dalam satu kali terbit kamu memperbaiki satu
  bug dan mengganti nama method `greet` menjadi `welcome`. Nomor apa yang kamu pakai, dan
  apa yang dialami pemakai yang naik ke versi itu?
- **Pertanyaan varian:** Tim lain sudah memakai `1.1.0`. Kamu hanya membetulkan salah ketik di Javadoc.
  Timpa `1.1.0` atau terbitkan nomor baru? Nomor berapa?
- **Kriteria tuntas:** `2.0.0`: perubahan paling berat yang menentukan, dan mengganti nama method merusak kode
  lama (`cannot find symbol` sampai disesuaikan). Varian: `1.1.1`. Release yang sudah dibagikan
  tidak diubah, sekecil apa pun, karena mesin yang sudah menyimpannya tidak mengunduh ulang.
- **Jawaban keliru yang lazim:** "`1.4.3`, karena ada perbaikan bug."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kamu akan memasang SNAPSHOT dengan "Selamat datang",
  naik ke `1.1.0`, lalu menimpa `1.1.0` dengan "Pagi". Sesudah itu, jar `1.0.0-SNAPSHOT` di
  `~/.m2` menyapa apa, dan kenapa?
- **Perintah:**
  ```
  cd ~/labs/greeting-lib
  # ubah teks di Greeter jadi "Selamat datang, ", lalu:
  ./mvnw -q install
  echo 'System.out.println(id.lab.greeting.Greeter.greet("Dina"));' | jshell --class-path ~/.m2/repository/id/lab/greeting-lib/1.0.0-SNAPSHOT/greeting-lib-1.0.0-SNAPSHOT.jar
  ```
  Naikkan ke release: ubah `<version>` library jadi `1.1.0`, `./mvnw -q install`, ubah versi
  dependency di `catalog-service` jadi `1.1.0`. Lalu ganti teks jadi `"Pagi, "` **tanpa** mengganti
  versi, `install` lagi:
  ```
  cd ~/labs/greeting-lib && ./mvnw -q install
  echo 'System.out.println(id.lab.greeting.Greeter.greet("Dina"));' | jshell --class-path ~/.m2/repository/id/lab/greeting-lib/1.1.0/greeting-lib-1.1.0.jar
  cd ~/labs/catalog-service && ./mvnw -q clean package -DskipTests
  ./mvnw dependency:tree | grep greeting-lib
  ```
  Uji prediksi: jalankan lagi perintah jshell pertama (jar `1.0.0-SNAPSHOT`). Sesudahnya
  kembalikan teks ke `"Selamat datang, "` dan `install` library sekali lagi.
- **Hasil diharapkan:** jshell pertama mencetak `Selamat datang, Dina!`. Sesudah `1.1.0` ditimpa,
  jshell pada jar `1.1.0` mencetak `Pagi, Dina!` dan `dependency:tree` tetap menampilkan
  `greeting-lib:jar:1.1.0:compile`. Jar `1.0.0-SNAPSHOT` masih `Selamat datang, Dina!`: tiap
  versi punya folder sendiri.
- **Gerbang 2:** Jelaskan kenapa `install` ulang mengubah `1.1.0` di komputermu, padahal rekan
  yang mengunduh `1.1.0` dari gudang bersama tidak akan mendapat perubahan itu. Jawaban yang
  hanya menyebut "SNAPSHOT berubah, release tidak" belum cukup: bedakan lokal dari remote.
