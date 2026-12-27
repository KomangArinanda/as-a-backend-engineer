# Break-it

Hanya di lab (`~/labs/spring/4-03`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `REPO` terisi,
dan `jalan`, `pm`, `reseed` terdefinisi. Aplikasi lab berhenti sendiri setelah runner selesai,
jadi tidak ada proses yang perlu dihentikan. Jangan beri tahu mentee isi sabotase
sebelum dia mencoba mendiagnosis.

## Skenario 1: Perubahan yang hilang tanpa error
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-03
  reseed
  cp $REPO/modules/4-03-jpa-internals/aset/breakit/PersistenceContextDemo.java src/main/java/lab/idp/toko/latihan/
  ./mvnw -q -DskipTests compile
  jalan --latihan=slide
  pm -t -c "SELECT full_name FROM customers WHERE id = 1"
  ```
  Beri tahu mentee: "Ini demo dari slide Hibernate. Komentar di kodenya bilang perubahan
  nama menjadi `UPDATE` saat commit, dan nama pelanggan 1 harus menjadi `Budi S`. Tidak ada
  error, tetapi database tidak berubah. Cari penyebabnya dan perbaiki sampai `Budi S` tersimpan."
- **Gejala:** Dua `select`, **tanpa** `update`. `>> c: Pelanggan 1`, `>> transaksi selesai`, lalu
  `psql` menjawab `Pelanggan 1`. Tidak ada exception di log.
- **Petunjuk 1 (penuntun):** Kapan Hibernate memeriksa entity mana yang berubah, dan
  entity mana saja yang ia periksa? (K3.)
- **Petunjuk 2 (arah):** Baca urutan baris di dalam transaksi. Apa yang terjadi pada `a`
  tepat sebelum baris `find` kedua?
- **Akar masalah:** `a.setFullName("Budi S")` mengubah entity managed, tetapi `UPDATE` baru
  ditulis saat flush. Sebelum itu, `em.clear()` melepas semua entity dari persistence context,
  jadi `a` detached. Saat commit, tidak ada yang dibandingkan dan tidak ada `UPDATE`.
  Komentar di tutorial lama salah. Bentuk lain dari bug yang sama ada di K3 percobaan D:
  `findById` di luar transaksi lalu `set...` tanpa `save`.
- **Perbaikan benar:** Kirim perubahan sebelum melepas: `em.flush();` tepat sebelum
  `em.clear();`, atau buang `em.clear()` kalau tidak perlu. Kalau memang entity detached
  harus disimpan, sambungkan lagi di dalam transaksi: `a = em.merge(a)` (atau `repo.save(a)`).
  **Bukan perbaikan:** `em.persist(a)` (melempar `Detached entity passed to persist`), menambah
  `@Transactional` (transaksinya sudah ada), dan memeriksa lewat `psql` sebelum commit.
  Bukti: jalankan ulang, harus ada baris `update`, `>> c: Budi S`, dan `psql` menjawab `Budi S`.
- **Pemulihan lab:**
  ```
  rm src/main/java/lab/idp/toko/latihan/PersistenceContextDemo.java
  reseed
  ./mvnw -q -DskipTests compile
  ```
- **Pertanyaan pencegahan:** "Bagaimana kamu menemukan ini sebelum produksi? Kenapa `save`
  tidak ada di metode yang benar-benar menyimpan?" (Tes yang memeriksa database sesudah
  transaksi selesai, bukan objeknya. Review kode mencari `clear`, `detach`, dan entity yang
  keluar dari metode transaksional lalu diubah. Track 5.)

## Skenario 2: LazyInitializationException di laporan
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-03
  cp $REPO/modules/4-03-jpa-internals/aset/breakit/Laporan*.java src/main/java/lab/idp/toko/latihan/
  ./mvnw -q -DskipTests compile
  lari --latihan=laporan | grep -E '^(>>|org.hibernate.Lazy)' | cut -c1-150
  ```
  Beri tahu mentee: "Tim menambah `LaporanService.ringkas(id)` yang menampilkan nomor order
  dan jumlah itemnya. Pemanggilnya sudah dites dengan tangan di satu tempat dan jalan. Kali
  ini ia melempar exception. Cari penyebabnya dan perbaiki, **tanpa** mengubah relasi di entity."
- **Gejala:** Tidak ada baris `>>`. Yang tercetak: `org.hibernate.LazyInitializationException:
  Cannot lazily initialize collection of role 'lab.idp.toko.Order.items' ... (no session)`.
- **Petunjuk 1 (penuntun):** Di baris mana koleksinya diambil, dan apakah persistence
  context-nya masih ada di saat itu? (K4.)
- **Petunjuk 2 (arah):** `findById` memakai transaksinya sendiri. Kapan transaksi itu selesai,
  dan apa nasib `Order` yang ia kembalikan?
- **Akar masalah:** `repo.findById` membuka dan menutup transaksi sendiri. Sesudah ia kembali,
  `Order` detached, dan `getItems()` (LAZY) tidak bisa memuat. Di tempat lain kodenya "jalan"
  karena dipanggil di dalam transaksi yang sudah terbuka.
- **Perbaikan benar:** Baca di dalam satu transaksi: `@Transactional(readOnly = true)` pada
  `ringkas` (impor `org.springframework.transaction.annotation.Transactional`). Atau query yang
  membawa relasinya (pratinjau 4-04): di `OrderRepository`
  `@Query("select o from Order o join fetch o.items where o.id = :id") Optional<Order> findComplete(@Param("id") long id);`
  dan `ringkas` memanggilnya. Keduanya cetak `ORD-0001: 2 item`.
  **Bukan perbaikan:** `fetch = FetchType.EAGER` di `items` (error hilang, tetapi
  `findAll` 50 order menjadi 51 SQL sebelum kamu membaca apa pun: coba `jalan --latihan=k4`),
  dan `spring.jpa.open-in-view` (hanya ada di aplikasi web, menyembunyikan masalah, dan menahan koneksi).
  Bukti: ulangi `lari` tadi: satu `select` order, satu `select` item (atau satu `join`), lalu `>> ORD-0001: 2 item`.
- **Pemulihan lab:**
  ```
  rm src/main/java/lab/idp/toko/latihan/Laporan*.java
  ```
  Kalau kamu menambah `findComplete`, hapus juga dari `OrderRepository`.
- **Pertanyaan pencegahan:** "Kenapa kode ini lolos tes manualmu? Aturan tim untuk metode
  yang membaca relasi?" (Batas transaksi di service, bukan di pemanggil. Tes yang
  memanggil service apa adanya, bukan dari dalam transaksi tes. Track 5.)
