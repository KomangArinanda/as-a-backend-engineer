# Break-it

Hanya di lab. Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos
review hasil dan fungsi bantu terdefinisi. Jangan beri tahu mentee isi `rusak.sh` sebelum ia mendiagnosis.

## Bekal (jelaskan sebelum mulai)
- **Break-it:** sesuatu dirusak dengan sengaja, lalu mentee mencari sebabnya. Belum ketemu itu wajar.
- `sh $A/rusak.sh 1` menjalankan skrip perusak; isinya jangan dibuka dulu.
- `app.log` adalah catatan kerja server. `grep` mengambil potongan yang cocok, `sort` mengurutkan, dan
  `uniq -c` menghitung baris yang sama. Tanda `|` meneruskan hasil ke perintah berikutnya.

## Skenario 1: "Layar pesanan lambat hanya untuk pelanggan besar"
- **Prasyarat:** lab berjalan (`mulai`), resolver sesuai K3.
- **Sabotase (perintah):**
  ```
  ukur
  sh $A/rusak.sh 1
  ukur
  ```
  Beri tahu mentee: "Tidak ada kode yang berubah. Seorang pelanggan bisnis sekarang punya ratusan
  pesanan, dan layarnya perlu beberapa detik. Cari sebabnya."
- **Gejala:** dari kurang lebih `byte=1086`, `sql=26` menjadi `byte=43411`, `sql=1026`, dan beberapa detik
  (di mesin uji kurang lebih 6 detik).
- **Petunjuk 1 (penuntun):** `sql=` pada hasil `ukur` adalah jumlah perintah ke database untuk satu
  request. Bagaimana angka itu berubah ketika pesanannya bertambah?
- **Petunjuk 2 (arah):** Kelompokkan baris `SQL` di `app.log` (`grep -o 'SQL .*' app.log | sort | uniq -c`),
  lalu cocokkan tiap kelompok dengan satu resolver.
- **Akar masalah:** resolver `@SchemaMapping` dipanggil sekali untuk tiap benda induknya, dan tiap
  panggilan bertanya sendiri ke database: 1 (daftar) + 205 (pelanggan) + 205 (item) + 615 (produk).
  Sesudah mentee menjelaskannya, beri nama resminya: **N+1**, satu query untuk daftar ditambah query
  lagi untuk tiap isinya.
- **Perbaikan benar:** jelaskan idenya dulu: seperti titip belanja, kumpulkan semua nomor lalu beli sekali
  jalan. `@BatchMapping` membuat resolver menerima seluruh daftar induk sekaligus. Tiap fungsi melakukan:
  (1) kumpulkan nomor yang dibutuhkan, (2) ambil semuanya dengan satu query (`IN (...)` berarti "salah
  satu dari daftar ini"), (3) pasangkan hasilnya ke tiap induk dalam `Map` (pasangan kunci dan nilai).
  `stream()...collect()` adalah cara Java mengolah isi daftar. Mentee boleh menyalin kodenya. Ganti ketiga resolver di
  `PesananGraphql.java` (query milik tugas mandiri dipertahankan):
  ```java
  @BatchMapping
  public Map<Data.Pesanan, Data.Pelanggan> pelanggan(List<Data.Pesanan> pesanan) {
      var menurutId = data.pelangganBanyak(pesanan.stream().map(Data.Pesanan::pelangganId).distinct().toList())
              .stream().collect(Collectors.toMap(Data.Pelanggan::id, Function.identity()));
      return pesanan.stream().collect(Collectors.toMap(Function.identity(), p -> menurutId.get(p.pelangganId())));
  }

  @BatchMapping
  public Map<Data.Pesanan, List<Data.Item>> item(List<Data.Pesanan> pesanan) {
      var menurutPesanan = data.itemBanyak(pesanan.stream().map(Data.Pesanan::id).toList())
              .stream().collect(Collectors.groupingBy(Data.Item::pesananId));
      return pesanan.stream().collect(Collectors.toMap(Function.identity(),
              p -> menurutPesanan.getOrDefault(p.id(), List.of())));
  }

  @BatchMapping
  public Map<Data.Item, Data.Produk> produk(List<Data.Item> item) {
      var menurutId = data.produkBanyak(item.stream().map(Data.Item::produkId).distinct().toList())
              .stream().collect(Collectors.toMap(Data.Produk::id, Function.identity()));
      return item.stream().collect(Collectors.toMap(Function.identity(), i -> menurutId.get(i.produkId())));
  }
  ```
  Import: `java.util.Map`, `java.util.function.Function`, `java.util.stream.Collectors`, dan
  `org.springframework.graphql.data.method.annotation.BatchMapping`. Lalu `mulai`, `sh $A/rusak.sh 1`,
  dan `ukur`: `byte=43411`, `sql=4`, jauh di bawah satu detik.
  **Bukan perbaikan:** menambah server, menambah sambungan ke database, atau meminta klien menghapus field.
- **Pemulihan lab:**
  ```
  mulai
  ```
  Database ada di memori, jadi data kembali ke awal saat aplikasi dimulai ulang.
- **Pertanyaan pencegahan:** "Pemeriksaan apa yang akan menangkap hal ini sebelum pelanggan besar datang?"

## Skenario 2: "Aplikasi lama menampilkan total yang salah"
- **Bekal:** aplikasi di ponsel tidak otomatis diperbarui; sebagian orang masih memakai versi lama padahal
  server sudah baru. Di lab, versi lama ditiru dengan menyalin hasil build ke `klien-lama`.
  `sed -i.bak 's/lama/baru/' berkas` mengganti teks di berkas dan menyimpan salinan `.bak`.
- **Prasyarat:** skenario 1 sudah dipulihkan, `PesananRpc.java` sesuai K2 untuk method daftar.
- **Sabotase (perintah):**
  ```
  mulai && ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
  mkdir -p klien-lama && cp -R target/classes klien-lama/
  klien klien-lama/classes
  sh $A/rusak.sh 2
  mulai
  klien klien-lama/classes
  ```
  Beri tahu mentee: "`klien-lama` adalah aplikasi yang sudah terpasang di ponsel pelanggan. Pembuat server
  baru saja memasang versi server yang baru. Tidak ada error di mana pun."
- **Gejala:** sebelum rilis `total=90000`, sesudahnya `total=15000`, `grpc-status` tetap `0`.
- **Petunjuk 1 (penuntun):** Apakah klien lama dan server membaca kontrak yang sama?
- **Petunjuk 2 (arah):** Bandingkan `cadangan/pesanan.proto` dengan `src/main/proto/pesanan.proto`, lalu
  ingat apa yang dikirim di kabel untuk tiap field.
- **Akar masalah:** nomor field `4` milik `total` dipakai ulang untuk `ongkos_kirim`. Di kabel hanya nomor
  dan tipe yang dikirim, jadi klien lama membaca ongkos kirim sebagai total.
- **Perbaikan benar:** kembalikan `int64 total = 4;` beserta pengisiannya, dan beri field baru nomor baru.
  ```
  sh $A/rusak.sh pulih
  sed -i.bak '/^message Pesanan {/,/^}/ s/int64 total = 4;/int64 total = 4;\
    int64 ongkos_kirim = 5;/' src/main/proto/pesanan.proto
  sed -i.bak 's/\.setTotal(b\.total()))/.setTotal(b.total()).setOngkosKirim(15000))/' src/main/java/lab/idp/pesanan/PesananRpc.java
  rm src/main/proto/pesanan.proto.bak src/main/java/lab/idp/pesanan/PesananRpc.java.bak
  mulai && klien klien-lama/classes
  ```
  Hasilnya `total=90000` lagi. Bila field memang harus dihapus, tulis `reserved 4;` dan
  `reserved "total";` di message itu supaya compiler menolak pemakaian ulang.
  **Bukan perbaikan:** memaksa semua pengguna memperbarui aplikasi.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih && mulai
  ```
- **Pertanyaan pencegahan:** "Bagaimana perubahan `.proto` yang merusak klien lama ketahuan sebelum sampai ke pengguna?"
