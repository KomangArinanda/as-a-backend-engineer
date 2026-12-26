# K3. SNAPSHOT dan release dalam praktik [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `-SNAPSHOT` berarti "versi yang masih dikerjakan": isinya boleh berubah walau
  nomornya sama. Versi tanpa `-SNAPSHOT` adalah **release**, yang dianggap **tidak boleh berubah**
  setelah diterbitkan. Kalau ada perbaikan, terbitkan nomor baru mengikuti semantic versioning
  (bug: PATCH, fitur kompatibel: MINOR, perubahan yang merusak: MAJOR).
- **Mekanisme:** Untuk SNAPSHOT, `install` ulang menimpa isi di repository lokal, dan build
  konsumen berikutnya memakai isi terbaru tanpa mengubah `pom`. Untuk release, Maven
  menganggap isinya tetap, jadi ia tidak memeriksa ulang. Menimpa release membuat dua tempat
  memiliki isi berbeda dengan nomor yang sama, dan itu nyaris mustahil dilacak. Untuk repository
  remote, SNAPSHOT diperiksa pembaruannya berkala, dan `-U` memaksa pemeriksaan ulang.
- **Terbukti di percobaan:** dengan gudang berbentuk folder, `1.0.0` yang ditimpa tidak
  diambil ulang oleh komputer yang sudah menyimpannya, juga dengan `-U`. Komputer baru
  mendapat isi baru. Akibatnya versi sama, isi beda; jalan keluarnya nomor baru.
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
- **Pertanyaan varian:** Di laptopmu release `1.1.0` terlanjur kamu timpa dan belum
  dibagikan ke siapa pun. Apa risikonya, dan kapan keadaan ini menjadi berbahaya?
- **Kriteria tuntas:** `2.0.0`: perubahan paling berat yang menentukan, dan mengganti nama
  method merusak kode lama (konsumen gagal compile, `cannot find symbol`, sampai kodenya
  disesuaikan). Varian: di satu komputer risikonya kecil selama konsumen dibangun ulang,
  tetapi menjadi berbahaya begitu ada komputer lain yang sudah menyimpan isi lama, karena
  nomornya sama dan release tidak diambil ulang. Kebiasaan yang benar tetap nomor baru.
- **Jawaban keliru yang lazim:** "`1.4.3`, karena ada perbaikan bug."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kalau kamu mengubah isi `Greeter` lalu `install` ulang
  tanpa mengubah nomor versi, apakah `catalog-service` langsung memakai isi baru? Bagaimana
  kalau versinya sudah release?
- **Perintah:**
  ```
  cd ~/labs/greeting-lib
  # ubah teks di Greeter (mis. "Selamat datang, "), lalu:
  ./mvnw -q install
  echo 'System.out.println(id.lab.greeting.Greeter.greet("Dina"));' | jshell --class-path ~/.m2/repository/id/lab/greeting-lib/1.0.0-SNAPSHOT/greeting-lib-1.0.0-SNAPSHOT.jar
  ```
  Lalu naikkan ke release: ubah `<version>` jadi `1.1.0`, tambahkan method `farewell`,
  `./mvnw -q install`, dan di `catalog-service` ubah versi dependency jadi `1.1.0`:
  ```
  cd ~/labs/catalog-service
  ./mvnw dependency:tree | grep greeting-lib
  ```
- **Hasil diharapkan:** `jshell` mencetak `Selamat datang, Dina!`. Pesan yang
  tercetak sudah berubah tanpa mengganti nomor versi. Setelah naik versi, `dependency:tree`
  menampilkan `greeting-lib:jar:1.1.0:compile`.
- **Gerbang 2:** Jelaskan kenapa perubahan pada SNAPSHOT langsung terasa, sedangkan untuk
  release kamu harus menaikkan nomor dan mengubah dependency pemakainya.
