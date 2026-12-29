# Break-it

Hanya di lab (`~/labs/spring/proyek-mini`). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan
`TAHAP 6 LULUS`, lalu `A` terisi dan `. $A/bantu.sh` sudah dijalankan. Jangan beri tahu mentee isi
`aset/rusak.sh` atau isi berkas ini sebelum dia mendiagnosis.

## Skenario 1: stok minus
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  bash $A/rusak.sh 1
  nyala
  api /api/buku/2/stok -X PATCH -H "$J" -d '{"selisih":-5}'
  ```
  Beri tahu mentee: "Petugas memakai fitur koreksi stok yang baru. Sekarang daftar buku menampilkan stok
  minus. Cari bagaimana itu bisa terjadi, tutup, dan pastikan stok minus mustahil tersimpan."
- **Gejala:** `PATCH` menjawab `200` dengan `stok` negatif; `pm -c "SELECT id, judul, stok FROM buku WHERE stok < 0"`
  menampilkan barisnya. `POST /api/buku` dengan stok negatif tetap `400`.
- **Petunjuk 1 (penuntun):** Sebutkan semua tempat di kode yang mengubah stok. (`grep -rn 'setStok' src/main/java`)
- **Petunjuk 2 (arah):** Aturan di `BukuRequest` diperiksa untuk request yang mana saja? Kalau ada jalur baru
  lagi bulan depan, lapisan mana yang masih menahan?
- **Akar masalah:** jalur baru mengubah stok tanpa validasi apa pun (validasi hanya menempel pada DTO lama),
  dan database tidak punya constraint pada `stok`.
- **Perbaikan benar:** (1) jalur koreksi menolak hasil negatif dengan `409` atau `400`, sebaiknya lewat
  service; (2) bersihkan data rusak, sesudah disepakati nilai yang benar; (3) constraint lewat migrasi
  **baru**:
  ```
  mati
  pm -c "UPDATE buku SET stok = 0 WHERE stok < 0"
  cat > src/main/resources/db/migration/V4__stok_tidak_negatif.sql <<'EOF'
  ALTER TABLE buku ADD CONSTRAINT chk_buku_stok CHECK (stok >= 0);
  EOF
  nyala
  ```
  Bila data belum dibersihkan, aplikasi gagal start dengan
  `check constraint "chk_buku_stok" of relation "buku" is violated by some row`; biarkan mentee membacanya.
  Bukti: `PATCH` yang sama ditolak, dan `UPDATE` stok negatif lewat `pm` ditolak database.
  **Bukan perbaikan:** menghapus fitur koreksi tanpa membicarakannya, atau constraint saja (klien mendapat `500`).
- **Pemulihan lab:** constraint dan migrasinya boleh tetap.
  ```
  mati
  bash $A/rusak.sh pulih
  pm -c "UPDATE buku SET stok = 0 WHERE stok < 0"
  nyala
  ```
- **Pertanyaan pencegahan:** "Saat meninjau perubahan rekan, apa yang Anda periksa bila ia menambah jalur
  baru yang menulis data?"

## Skenario 2: aplikasi tidak mau start sesudah pembaruan
- **Prasyarat:** tugas mandiri lolos review hasil, migrasi versi 2 sudah jalan.
- **Sabotase (perintah):**
  ```
  mati
  bash $A/rusak.sh 2
  nyala
  ```
  Beri tahu mentee: "Rekan merapikan proyek dan mengatakan nama peminjam boleh lebih panjang. Di laptopnya
  yang databasenya baru, semua jalan. Di komputer ini aplikasi tidak mau start. Data tidak boleh hilang."
- **Gejala:** `nyala` mencetak `aplikasi GAGAL start`; `app.log` memuat
  `Migration checksum mismatch for migration version 2`.
- **Petunjuk 1 (penuntun):** `grep -A3 checksum app.log`. Dua angka itu menggambarkan apa?
- **Petunjuk 2 (arah):** `pm -c "SELECT version, description, checksum FROM flyway_schema_history"`. Buka
  berkas versi yang disebut: apakah isinya sama dengan yang dulu Anda tulis?
- **Akar masalah:** migrasi yang sudah dijalankan diubah isinya. Riwayat di database menyimpan checksum isi
  lama, sehingga validasi menolak start. Database baru tidak punya riwayat, jadi di sana "jalan".
- **Perbaikan benar:** kembalikan isi `V2` persis seperti semula (buang baris komentar tambahan, kembalikan
  panjang kolom). Bila kolom memang harus lebih panjang, tulis migrasi **baru** dengan nomor berikutnya:
  ```
  ALTER TABLE peminjaman ALTER COLUMN peminjam TYPE VARCHAR(150);
  ```
  Panjang di validasi (`@Size`) diubah hanya bila kebutuhannya disepakati; `uji.sh 4` masih menguji 100.
  **Bukan perbaikan:** menghapus database, mengedit tabel riwayat, `repair` tanpa memahami perbedaannya,
  atau mematikan validasi.
- **Pemulihan lab:**
  ```
  bash $A/rusak.sh pulih
  nyala && bash $A/uji.sh 6
  ```
- **Pertanyaan pencegahan:** "Bagaimana tim bisa tahu sebelum merge bahwa sebuah migrasi lama berubah?"

## Catatan mentor
TODO(mentor): cerita nyata data rusak atau deploy gagal yang mirip.
