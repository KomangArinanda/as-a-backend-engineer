# K3. Migrasi yang aman: aditif, expand/contract, dan backfill [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Saat deploy, aplikasi **lama** dan **baru** sering hidup bersamaan, dan kamu mungkin
  harus rollback aplikasi. Jadi skema baru harus tetap diterima kode lama. Caranya
  **expand lalu contract**: tambah dulu, pindahkan, baru hapus di rilis lain.
- **Mekanisme:** Rilis 1 (*expand*): `ADD COLUMN` yang boleh kosong. Rilis 2: kode baru menulis
  kolom itu, data lama diisi (*backfill*). Rilis 3 (*contract*): baru `NOT NULL`, atau hapus kolom
  lama, sesudah tidak ada kode yang memakainya. Backfill harus **idempoten**: `WHERE kolom IS NULL`,
  jadi diulang tidak merusak. Kolom lama yang `NOT NULL` harus
  dilepas `NOT NULL`-nya sebelum kode berhenti menulisnya. Backfill di dalam migrasi hanya untuk data kecil. Update jutaan baris
  dalam satu transaksi mengunci baris lama sekali, memperlambat start aplikasi, dan lebih baik jadi
  job bertahap di luar Flyway.
- **Analogi:** Mengganti jembatan: bangun yang baru di sebelahnya, pindahkan lalu lintas, baru
  bongkar yang lama. Berhenti di sini: data di jembatan lama harus kamu salin, ia tidak pindah sendiri.
- **Contoh konkret:** Hands-on: kolom telepon di tabel yang sudah berisi.
- **Salah kaprah umum:** (1) "Rename kolom itu perubahan kecil." Semua kode lama langsung patah.
  (2) "Tambah `NOT NULL` sekalian." Gagal di tabel berisi. (3) "Kalau salah, edit skrip yang tadi."
  Skrip yang sudah jalan tidak diubah, buat skrip baru.
- **Pendalaman:** [S] `ADD CONSTRAINT ... NOT VALID` lalu `VALIDATE CONSTRAINT` supaya lock
  pendek. [B] dual write dan backfill bertahap.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `customers.phone_number` (boleh kosong, sudah ada nilai kembar) diminta jadi wajib dan unik.
  Kode yang sedang jalan bisa mendaftar tanpa nomor dan tidak memeriksa kembar. Deploy bergulir, dan
  aplikasi harus bisa di-rollback satu rilis. Susun rilis demi rilis. Apa yang patah kalau aturan
  ketatnya dipasang di rilis pertama?
- **Pertanyaan varian:** Rekan menulis `ALTER TABLE orders ADD COLUMN source VARCHAR(10) NOT NULL
  DEFAULT 'WEB'` untuk tabel yang berisi. Apakah migrasinya lolos? Apakah `INSERT` kode lama tetap
  jalan? Kapan cara ini tetap salah?
- **Kriteria tuntas:** Rilis pertama di skema: migrasi gagal karena data kosong atau kembar, dan sesudah
  data bersih pun `INSERT` kode lama tanpa nomor atau dengan nomor kembar ditolak. Urutannya: (1) kode
  mewajibkan nomor dan menolak kembar, skema tetap. (2) Sesudah tidak ada instance lama: bereskan data
  lama dengan aturan yang disepakati pemilik data, idempoten, lalu hitung sisa kosong dan kembar = 0.
  (3) Di rilis berikutnya pasang `NOT NULL` dan index unik (tabel sibuk: `CONCURRENTLY`); rollback
  satu rilis tetap aman karena kode sebelumnya sudah memenuhi aturan. Pemeriksaan di kode saja masih
  bisa kalah balapan, jadi kembar dicek lagi tepat sebelum index dibuat. Varian:
  lolos, baris lama dan `INSERT` lama mendapat `'WEB'`. Salah kalau `'WEB'` tidak benar untuk
  baris lama atau untuk penulis lama (data jadi bohong).
- **Jawaban keliru yang lazim:** "Isi dulu yang kosong, lalu pasang semua aturan dalam rilis yang sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di tabel berisi dua baris, mana yang gagal: kolom nullable,
  atau `NOT NULL` tanpa default? Sesudah gagal, apa yang tersisa? Apakah `INSERT` kode lama masih
  jalan?
- **Perintah:** (lanjut; folder migrasi hanya berisi `V1` dan `R__`)
  ```
  M=src/main/resources/db/migration
  dbbaru fly_k3
  build && lari
  pm -c "INSERT INTO customers(email, full_name) VALUES ('a@mail.test','Ana'), ('b@mail.test','Budi')"
  echo "ALTER TABLE customers ADD COLUMN phone_number VARCHAR(20) NOT NULL;" > $M/V2__telepon.sql
  build && lari
  echo "--- sesudah gagal"; riwayat; pm -c '\d customers'
  ```
  Perbaiki. `V2` boleh diubah karena **belum pernah berhasil**:
  ```
  echo "ALTER TABLE customers ADD COLUMN phone_number VARCHAR(20);" > $M/V2__telepon.sql
  echo "UPDATE customers SET phone_number = '-' WHERE phone_number IS NULL;" > $M/V3__isi_telepon.sql
  build && lari
  echo "--- kode lama"; pm -c "INSERT INTO customers(email, full_name) VALUES ('c@mail.test','Cici')"
  echo "--- rename (dibatalkan)"; pm -c "BEGIN" -c "ALTER TABLE customers RENAME COLUMN full_name TO display_name" -c "INSERT INTO customers(email, full_name) VALUES ('d@mail.test','Dodi')"
  pm -c "SELECT email, phone_number FROM customers ORDER BY id"
  rm $M/V2__telepon.sql $M/V3__isi_telepon.sql; build
  ```
- **Hasil diharapkan:** Migrasi pertama gagal:
  ```text
  Migration of schema "public" to version "2 - telepon" failed! Changes successfully rolled back.
  Message    : ERROR: column "phone_number" of relation "customers" contains null values
  ```
  `riwayat` tidak punya baris `2`, dan `\d customers` tanpa `phone_number`. Sesudah diperbaiki, `V2`
  dan `V3` jalan. `INSERT` kode lama berhasil (`INSERT 0 1`). Sesudah rename, `INSERT` lama gagal
  `column "full_name" of relation "customers" does not exist`. Karena `psql` berhenti sebelum
  `COMMIT`, rename-nya batal. Hasil akhir: Ana dan Budi `-`, Cici kosong.
- **Gerbang 2:** Kenapa Cici kosong? `V3` hanya mengisi baris yang ada **saat itu**, dan kode lama
  belum menulis telepon. Itu alasan `NOT NULL` ditunda sampai rilis sesudahnya.
