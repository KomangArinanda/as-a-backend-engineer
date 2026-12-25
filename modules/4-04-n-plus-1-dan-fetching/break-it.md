# Break-it

Hanya di lab (`~/labs/spring/4-04`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `REPO` terisi,
dan `jalan`, `pm`, `reseed`, `besar` terdefinisi. Aplikasi berhenti sendiri setelah runner
selesai. Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Daftar order yang lambat
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-04
  reseed
  cp $REPO/modules/4-04-n-plus-1-dan-fetching/aset/breakit/Daftar*.java src/main/java/lab/idp/toko/latihan/
  ./mvnw -q -DskipTests compile
  jalan --latihan=daftar | grep '^>>'
  ```
  Beri tahu mentee: "`GET /orders` (ditiru runner ini) makin lambat tiap minggu. Tidak ada
  error. Temukan penyebabnya, buktikan dengan angka, dan perbaiki sampai jumlah query tetap."
- **Gejala:** `>> GET /orders | SQL=101 | entity=225 | ... | baris=50`.
- **Petunjuk 1 (penuntun):** Dari 101 query itu, ada berapa **bentuk** yang berbeda? Saring
  log dan hitung per tabel. (K1.)
- **Petunjuk 2 (arah):** Relasi mana yang dibaca `DaftarRunner` sesudah query pertama
  selesai, dan bagaimana query itu bisa membawanya sekalian?
- **Akar masalah:** `DaftarRepo.daftar()` hanya mengambil order. Nama pelanggan dan jumlah
  item dimuat lazy, satu query per order untuk masing-masing: 1 + 50 + 50.
- **Perbaikan benar:** `@Query("select o from Order o join fetch o.customer left join fetch
  o.items order by o.id")` di `DaftarRepo`, atau `@EntityGraph(attributePaths = {"customer",
  "items"})` di method itu. **Bukan perbaikan:** `fetch = FetchType.EAGER` di entity (query
  JPQL tetap diikuti `select` terpisah per relasi, `SQL=101` juga, dan semua pemakai `Order`
  ikut menanggungnya), dan cache (L2 tidak mengurangi query pertama kali, menambah risiko data
  basi). Bukti: ulangi `jalan` tadi: `SQL=1`, `baris=50` sama.
- **Pemulihan lab:**
  ```
  rm src/main/java/lab/idp/toko/latihan/Daftar*.java
  ./mvnw -q -DskipTests compile
  ```
- **Pertanyaan pencegahan:** "Bagaimana kamu tahu ini sebelum datanya besar?" (Hitung
  statement di tes atau review, mis. statistics harus konstan terhadap jumlah data. Track 5.)

## Skenario 2: Halaman 10 order yang memakan memori
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-04
  besar
  cp $REPO/modules/4-04-n-plus-1-dan-fetching/aset/breakit/Halaman*.java src/main/java/lab/idp/toko/latihan/
  ./mvnw -q -DskipTests compile
  jalan --latihan=halaman | grep -E '^>>|HHH'
  ```
  Beri tahu mentee: "Halaman 'order dengan item termahal' hanya menampilkan 10 baris, query-nya
  cuma dua, tetapi lambat dan memorinya naik. Data produksi 20 ribu order. Cari penyebabnya
  dan perbaiki tanpa mengubah isi halaman."
- **Gejala:** `HHH90003004: ... applying in memory`, lalu `SQL=2 | entity=70050`, `ms` ribuan,
  `total=20000` dan 10 order. Catat daftar `[id:jumlah]` untuk pembanding.
- **Petunjuk 1 (penuntun):** Berapa entity dimuat untuk menampilkan 10 baris? Lihat SQL-nya:
  ada `offset` atau `fetch first`?
- **Petunjuk 2 (arah):** Urutan halaman memakai kolom siapa? Kapan database bisa tahu 10
  order mana yang dimaksud, dan kapan harus membaca semuanya?
- **Akar masalah:** `join fetch o.items` digabung `order by i.unitPrice` dan pagination.
  Urutan bergantung pada koleksi yang di-fetch, jadi Hibernate tidak bisa memotong di SQL: ia
  memuat seluruh hasil join lalu mengambil 10 di memori.
- **Perbaikan benar (dua langkah):** di `HalamanRepo`, query id saja:
  `select o.id from Order o join o.items i group by o.id order by max(i.unitPrice) desc, o.id`
  (`Page<Long>`, `countQuery` `select count(o) from Order o`), lalu
  `select o from Order o join fetch o.customer join fetch o.items where o.id in :ids`, dan susun
  ulang di Java sesuai urutan id. Alternatif: halaman tanpa fetch koleksi dengan
  `order by (select max(i.unitPrice) from OrderItem i where i.order = o) desc, o.id` ditambah
  batch fetch. **Bukan perbaikan:** EAGER, cache, memperbesar heap, atau mengurangi ukuran
  halaman (tetap memuat semua). Bukti: tidak ada `HHH90003004`, `entity=` puluhan, `total` dan
  daftar `[id:jumlah]` sama dengan sebelumnya.
- **Pemulihan lab:**
  ```
  rm src/main/java/lab/idp/toko/latihan/Halaman*.java
  reseed
  ./mvnw -q -DskipTests compile
  ```
- **Pertanyaan pencegahan:** "Kenapa lolos di laptop dengan 50 order? Pengaman apa yang bisa
  dipasang?" (`hibernate.query.fail_on_pagination_over_collection_fetch=true`, uji dengan data
  sebesar produksi, dan alarm pada `HHH90003004`.)
