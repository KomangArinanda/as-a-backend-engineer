# Break-it

Hanya di lab (`~/labs/spring/4-08`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.
`C=src/main/java/lab/idp/toko/web`.

## Skenario 1: "Ditolak, tapi dapur tetap memasak"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-08 && C=src/main/java/lab/idp/toko/web
  cp $A/breakit/KateringController.java $C/
  nyala
  lihat() { pm -tAc "SELECT (SELECT count(*) FROM orders WHERE order_no LIKE 'KTR-%') AS order_katering, sisa FROM stok WHERE produk = 'Nasi Goreng'"; }
  lihat; api '/katering?porsi=30' -X POST; lihat
  ```
  Beri tahu mentee: "Pelanggan katering 30 porsi ditolak. Tapi dapur melihat ordernya, dan stok
  nasi goreng berkurang. Kodenya sudah `@Transactional`."
- **Gejala:** jawaban `409`, tetapi order katering bertambah satu dan stok turun 30.
- **Petunjuk 1 (penuntun):** Exception apa yang dilempar, dan turunan dari apa?
- **Petunjuk 2 (arah):** Apa aturan rollback bawaan untuk jenis itu? Buktikan lewat log
  `JpaTransactionManager`.
- **Akar masalah:** `KuotaDapurException extends Exception`. Bawaannya checked exception tetap
  commit.
- **Perbaikan benar:** `@Transactional(rollbackFor = KuotaDapurException.class)`, atau jadikan
  exception itu turunan `RuntimeException` (desain yang konsisten untuk seluruh tim). Periksa
  porsi **sebelum** menulis apa pun juga baik, tetapi aturan rollback tetap harus benar.
  **Bukan perbaikan:** `try-catch` kosong, atau menghapus order secara manual di `catch`.
  Bukti: ulangi `lihat; api '/katering?porsi=30' -X POST; lihat`, angkanya tidak berubah; porsi 2
  tetap berhasil.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/KateringController.java
  pm -c "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE order_no LIKE 'KTR-%')" -c "DELETE FROM orders WHERE order_no LIKE 'KTR-%'" -c "UPDATE stok SET sisa = 100 WHERE produk = 'Nasi Goreng'"
  ```
- **Pertanyaan pencegahan:** "Bagaimana reviewer menangkap `throws` checked di method
  transaksional sebelum sampai produksi?"

## Skenario 2: Server "menggantung" saat ramai
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** pool kecil meniru server yang koneksinya dibatasi.
  ```
  cp $A/breakit/KonfirmasiController.java $C/
  KECIL='--spring.datasource.hikari.maximum-pool-size=4 --spring.datasource.hikari.connection-timeout=3000'
  nyala $(echo $KECIL)
  banjir() { seq 8 | xargs -P 8 -I{} curl -s -m 60 -o /dev/null -w '%{http_code} %{time_total}s\n' -H 'Content-Type: application/json' -d '[1,2,3]' localhost:$APP_PORT/konfirmasi; }
  api /konfirmasi -H "$J" -d '[1,2,3]'
  banjir
  ```
  Beri tahu mentee: "Konfirmasi pembayaran lancar kalau dicoba sendiri. Saat banyak kasir
  menekan tombol bersamaan, semuanya diam beberapa detik lalu `500`. Database santai."
- **Gejala:** satu request `200`. Delapan bersamaan: diam kurang lebih tiga detik, sebagian besar
  `500` (jumlahnya bisa berbeda), log `Connection is not available` dan
  `CannotCreateTransactionException`.
- **Petunjuk 1 (penuntun):** Baca angka di pesan itu: `total`, `active`, `waiting`. Siapa yang
  memegang koneksinya?
- **Petunjuk 2 (arah):** Berapa koneksi yang dibutuhkan **satu** request pada puncaknya?
- **Akar masalah:** transaksi luar memegang satu koneksi selama loop (ditambah panggilan bank).
  Tiap iterasi meminta koneksi **kedua** untuk `REQUIRES_NEW`. Saat semua koneksi dipegang
  transaksi luar, tidak ada yang bisa maju.
- **Perbaikan benar:** ubah struktur: audit konfirmasi adalah bagian dari konfirmasi, jadi biarkan
  ikut transaksi yang sama (hapus `REQUIRES_NEW`). Kalau audit harus selamat, tulis di luar
  transaksi utama. Panggilan bank juga sebaiknya di luar transaksi. Ulangi `banjir`: delapan
  `200`, pool tetap empat. **Bukan perbaikan:** menaikkan pool atau timeout. Dengan pool 9 dan 16
  request bersamaan, macet yang sama muncul lagi.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/KonfirmasiController.java
  pm -c "DELETE FROM audit_log WHERE aksi = 'KONFIRMASI'" -c "UPDATE orders SET status = CASE WHEN id % 3 = 0 THEN 'PAID' ELSE 'PENDING' END WHERE id <= 50"
  ```
- **Pertanyaan pencegahan:** "Metrik pool apa yang kamu pasang alarmnya, dan uji beban seperti
  apa yang menemukan ini sebelum rilis?"
