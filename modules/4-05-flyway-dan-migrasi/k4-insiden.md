# K4. Insiden: checksum mismatch, migrasi gagal, repair, dan out-of-order [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tiga insiden paling sering: isi skrip lama berubah (**checksum mismatch**), skrip gagal
  di tengah, dan skrip bernomor kecil muncul belakangan (**out-of-order**). Di semua kasus aplikasi
  menolak start. Itu pengaman, bukan bug.
- **Mekanisme:** *Checksum:* kembalikan skrip ke isi semula, perubahan baru jadi skrip baru.
  *Gagal di tengah:* PostgreSQL punya DDL transaksional, jadi satu skrip biasa batal seluruhnya
  dan tidak tercatat. Perbaiki skripnya, start lagi. Skrip **tanpa transaksi**
  (`executeInTransaction=false`, K6) tidak punya jaring itu: sebagian perubahan tertinggal.
  Riwayat **bisa** mencatat `success = f` (mis. `CONCURRENTLY`, K6), bisa juga tidak mencatat apa
  pun (percobaan 3). Jadi periksa skema, jangan hanya riwayat. Bersihkan sisanya dengan tangan;
  kalau ada baris `f`, sesudah itu `repair`.
  **`repair`** hanya mengubah **tabel riwayat** (hapus baris gagal, samakan checksum), tidak
  menyentuh skema. *Out-of-order:* cabang lama di-merge sesudah nomor lebih besar jalan.
  Ganti nomornya. `spring.flyway.out-of-order=true` membolehkannya, dengan harga urutan tiap
  database bisa berbeda.
- **Analogi:** `repair` itu mengoreksi buku catatan gudang, bukan memindahkan barang. Kalau catatan
  "dikoreksi" padahal barangnya belum beres, kamu hanya menyembunyikan selisih.
- **Contoh konkret:** Hands-on: keempatnya.
- **Salah kaprah umum:** (1) "`repair` memperbaiki database." (2) "Hapus baris riwayat supaya skrip
  jalan lagi." Perubahan yang sudah ada akan bentrok, atau data rusak. (3) "Nyalakan `out-of-order`
  permanen biar tidak ribet." (4) Kapan `repair` boleh: sesudah sisa skrip gagal dibersihkan, atau
  checksum berubah tanpa mengubah efek SQL dan sudah disepakati tim.
- **Pendalaman:** [S] `ignore-migration-patterns`. [B] roll-forward vs restore dari backup.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Produksi menolak start: `Migration checksum mismatch for migration version 3`.
  Apa yang kamu periksa dan lakukan, urut?
- **Pertanyaan varian:** Kalau pesannya `Detected failed migration to version 3`, apa bedanya?
- **Kriteria tuntas:** Cari di riwayat git siapa mengubah `V3` dan apa isinya, kembalikan ke versi
  yang jalan, tulis perubahan sebagai versi baru, uji di salinan. Jangan hapus riwayat atau `clean`.
  Varian: skrip sebagian jalan; lihat skema nyata, bersihkan sisanya, `repair`, perbaiki, ulang.
- **Jawaban keliru yang lazim:** "Jalankan `repair`, beres." Skema dan skrip jadi tidak cocok.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Skrip dua statement, yang kedua salah. Apakah statement
  pertama tertinggal? Sama atau beda kalau transaksinya dimatikan?
- **Perintah:** (lanjut; folder migrasi hanya berisi `V1` dan `R__`)
  ```
  M=src/main/resources/db/migration
  dbbaru fly_k4; build && lari
  # 1. checksum: hanya menambah komentar
  cp $M/V1__skema_awal.sql V1.asli
  echo "-- dirapikan" >> $M/V1__skema_awal.sql
  build && lari
  lari --perawatan=repair --spring.jpa.hibernate.ddl-auto=none
  cp V1.asli $M/V1__skema_awal.sql; build && lari
  lari --perawatan=repair --spring.jpa.hibernate.ddl-auto=none
  ```
  ```
  # 2. gagal di tengah, transaksional
  printf 'ALTER TABLE customers ADD COLUMN kota TEXT;\nALTER TABLE customers ADD COLUMN email TEXT;\n' > $M/V2__dua_kolom.sql
  build && lari; riwayat; pm -c '\d customers'
  # 3. skrip yang sama, tanpa transaksi
  echo "executeInTransaction=false" > $M/V2__dua_kolom.sql.conf
  build && lari; riwayat; pm -c '\d customers'
  lari
  pm -c "ALTER TABLE customers DROP COLUMN kota"
  rm $M/V2__dua_kolom.sql $M/V2__dua_kolom.sql.conf
  ```
  ```
  # 4. out-of-order
  echo "SELECT 1;" > $M/V4__dari_cabang_b.sql; build && lari
  echo "SELECT 1;" > $M/V3__dari_cabang_a.sql; build && lari
  lari --spring.flyway.out-of-order=true; riwayat
  rm $M/V3__dari_cabang_a.sql $M/V4__dari_cabang_b.sql V1.asli; build
  ```
- **Hasil diharapkan:** **1:** `Migration checksum mismatch for migration version 1` dengan angka
  `Applied to database` dan `Resolved locally`. `repair` mencetak
  `>> repair: [Aligned applied migration checksums]`. Sesudah berkas dikembalikan, mismatch
  **muncul lagi**: riwayat sekarang mengikuti versi berkomentar. `repair` kedua membereskannya.
  Database rekanmu bisa berada di salah satu dari dua keadaan itu.
  **2:** `failed! Changes successfully rolled back.` Tidak ada baris `2`, tidak ada `kota`.
  **3:** `[non-transactional] failed! Please restore backups and roll back ...`. Riwayat tetap
  **tanpa** baris `2`, tetapi kolom `kota` **tertinggal**. Start berikutnya gagal dengan error
  lain: `column "kota" of relation "customers" already exists`. `repair` tidak bisa membantu;
  kamu yang membuang kolomnya.
  **4:** `Detected resolved migration not applied to database: 3.` Dengan `out-of-order`,
  `3` jalan bertanda `[out of order]` dan `rank`-nya sesudah `4`.
- **Gerbang 2:** Kalau mentee mau `repair` di langkah 1: tanya apa yang terjadi di laptop rekan
  yang databasenya dibangun dari skrip baru. Kalau mentee mencari baris `f` di langkah 3: ajak ia
  membandingkan `riwayat` dengan `\d customers`.
