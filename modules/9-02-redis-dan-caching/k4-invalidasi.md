# K4. Invalidasi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Invalidasi adalah membuang atau memperbarui salinan cache ketika
  data sumber berubah. Setiap jalur yang menulis data wajib melakukannya. TTL
  hanyalah batas atas lama basi bila invalidasi terlewat.
- **Mekanisme:** Urutan yang lazim: tulis database, pastikan commit, lalu `DEL`.
  Membuang lebih aman daripada memperbarui nilai, karena dua penulis yang
  memperbarui cache bisa datang dengan urutan terbalik. `DEL` sebelum commit
  berbahaya: pembaca lain bisa mengisi cache dengan data lama di sela itu.
  Sesudah commit pun masih ada celah: pembaca yang sudah membaca data lama
  dapat menyimpannya setelah `DEL`. Celah itu kecil, dan TTL membatasinya. Di
  Spring, bila penulisan berada dalam `@Transactional`, jalankan `DEL` pada
  `afterCommit`. Bila `DEL` gagal, catat dan coba lagi, atau terima basi sampai
  TTL habis. Satu data bisa muncul di banyak key (detail, daftar, pencarian).
- **Analogi:** Mencabut pengumuman lama di papan setelah jadwal berubah.
  Analogi berhenti di sini: ada orang yang sedang menyalin pengumuman lama dan
  menempelkannya lagi sesaat kemudian.
- **Contoh konkret:** `PUT` harga mengubah baris lalu `DEL produk:v1:7`. Skrip
  impor yang menulis langsung ke database harus membuang key yang sama.
- **Salah kaprah umum:** (1) "TTL sudah cukup sebagai invalidasi." Hanya bila
  bisnis menerima data basi selama itu. (2) "Hanya endpoint aplikasi yang
  mengubah data." Job, migrasi, dan perbaikan manual juga menulis. (3) "`DEL`
  dulu, baru update, pasti aman."
- **Pendalaman:** [B] Invalidasi lewat outbox atau change data capture, sehingga
  semua penulisan ke database menghasilkan event.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Penulisan ke database utama, pembacaan saat miss dari read
  replica yang tertinggal beberapa detik. Urutan sudah commit lalu `DEL`.
  Mengapa harga lama masih bisa bertahan, dan apa pilihan Anda?
- **Pertanyaan varian:** `DEL` dijalankan, lalu ternyata transaksi database
  di-rollback. Apa dampaknya, dan mengapa berbeda bila yang dilakukan adalah
  menulis nilai baru ke cache?
- **Kriteria tuntas:** Miss sesudah `DEL` membaca replica yang belum menerima
  perubahan, lalu menyimpannya sampai TTL habis; isi cache dari primary, `DEL`
  kedua setelah jeda, atau TTL pendek. Varian: `DEL` hanya menimbulkan satu miss
  tambahan; menulis nilai baru meninggalkan data yang tidak pernah ada di
  database.
- **Jawaban keliru yang lazim:** "`FLUSHALL` setiap ada perubahan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pembaca mengambil harga lama. Penulis
  mengubah database dan menjalankan `DEL`. Baru kemudian pembaca menyimpan
  nilainya. Apa isi cache?
- **Perintah:**
  ```
  lama=$(pm -At -c "SELECT harga FROM produk WHERE id = 8")    # pembaca: miss, baca database
  pm -q -c "UPDATE produk SET harga = 9999 WHERE id = 8"       # penulis: commit
  rc DEL latihan:harga:8                                       # penulis: invalidasi
  rc SET latihan:harga:8 "$lama" EX 300                        # pembaca: terlambat mengisi
  pm -At -c "SELECT harga FROM produk WHERE id = 8"
  rc GET latihan:harga:8
  pm -q -c "UPDATE produk SET harga = 10800 WHERE id = 8"
  rc DEL latihan:harga:8
  ```
- **Hasil diharapkan:** Database `9999.00`, cache `10800.00`. Cache basi sampai
  TTL habis, walaupun penulis sudah benar.
- **Gerbang 2:** Invalidasi mengecilkan jendela basi, tidak selalu menutupnya.
  Selalu beri TTL, dan putuskan berapa lama basi yang dapat diterima.
