# Debrief

## Jelaskan balik
1. Dengan kata sendiri: kenapa `BEGIN ... COMMIT` di sekeliling "baca, hitung, tulis"
   tidak mencegah oversell di isolation level bawaan, dan apa yang sebenarnya dijamin
   transaksi (ACID) dan tidak dijamin?
2. Bandingkan atomic `UPDATE` bersyarat, `SELECT ... FOR UPDATE`, dan optimistic locking
   dengan kolom `version`: apa yang masing-masing "bayar" (menunggu, kerja ulang, atau
   kompleksitas), dan kapan kamu memilih tiap-tiapnya?
3. Apa arti error `40001` dan `40P01`, apa yang aplikasi wajib lakukan, dan satu
   anomali yang tetap lolos di Repeatable Read PostgreSQL walau phantom tidak.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Endpoint pembelian tiket kadang menjual 503 dari 500 tiket di
  produksi, tapi tidak pernah di staging. Kodenya: baca `available_quota`, kalau cukup
  `UPDATE ... SET available_quota = ?` dengan angka yang dihitung di Java, lalu simpan
  order. Semuanya sudah `@Transactional`, dan tidak ada error di log. Seminggu
  kemudian, fitur transfer saldo mulai melaporkan 'deadlock detected' beberapa kali
  sehari di jam sibuk." Jelaskan penyebab kedua masalah, bukti yang kamu kumpulkan
  (dengan perintah, bukan tebakan), tiga perbaikan untuk masalah tiket, dan pilih satu
  dengan alasan. Lalu perbaikan untuk transfer, dan apa yang kamu ubah di tim supaya
  tidak terulang.
- **Kriteria tuntas:** (1) Penyebab oversell: baca-hitung-tulis dengan jarak antara
  baca dan tulis. Banyak request membaca kuota yang sama, lalu menimpa dengan nilai
  usang (lost update), jadi terjual melebihi stok tanpa error. Staging tidak punya
  pesaing, jadi jendela balapan tidak pernah dieksekusi. `@Transactional` hanya
  membungkus `BEGIN`/`COMMIT` dan tidak mengunci bacaan di Read Committed. Bukti: tes
  dengan dua sesi atau banyak klien serentak, dan invarian `kuota + terjual = stok`
  yang tidak terpenuhi. (2) Tiga perbaikan: atomic `UPDATE ... SET quota = quota - n
  WHERE id = ? AND quota >= n` dengan cek jumlah baris; `SELECT ... FOR UPDATE` lalu
  tulis; optimistic dengan `version` dan retry. Pilihan boleh bebas, tetapi harus
  beralasan: untuk satu baris panas, atomic `UPDATE` paling sederhana dan paling
  murah. Menyebut biaya tiap pilihan: menunggu lock, retry storm, kewajiban memeriksa
  hasil. Bukan perbaikan: `sleep`, retry acak, memperbesar stok. (3) Deadlock: transfer
  yang berlawanan arah mengunci baris dalam urutan berbeda. Perbaikan: kunci baris dalam
  urutan konsisten (urutkan id) sebelum mengubah, bukan menaikkan `deadlock_timeout`.
  Bukti: `pg_stat_activity`, log server, atau reproduksi dua sesi. (4) Pencegahan
  tim: tes konkurensi untuk invarian, `CHECK` sebagai jaring pengaman, retry untuk
  `40001` dan `40P01`, review kode untuk urutan lock. Bonus: menyebut
  `lock_timeout` dan `idle_in_transaction_session_timeout`, dan menjelaskan
  kenapa Serializable dengan retry juga bisa jadi pilihan (dengan harganya). Bonus
  lain: kolom `version` di Track 4 dikenal sebagai `@Version` di JPA.
