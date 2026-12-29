# K4. Migrasi expand-contract [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Selama deploy, versi lama dan baru hidup bersamaan dan membaca tabel yang sama.
- **Inti:** Ubah tabel dalam dua tahap terpisah: *expand* (tambah yang baru, biarkan yang lama), lalu *contract*
  (hapus yang lama) setelah tidak ada yang memakainya.
- **Istilah:** *backfill* (mengisi kolom baru untuk baris lama), *trigger* (perintah yang dijalankan database
  otomatis saat baris ditulis), *kompatibel mundur* (versi lama tetap jalan sesudah perubahan).
- **Analogi:** Pindah nomor telepon: nomor baru diaktifkan, teman diberi tahu, nomor lama dimatikan belakangan.
  Analogi berhenti di sini: program tidak bisa "diberi tahu", ia hanya menjalankan kode yang ia punya.
- **Mekanisme:**
  1. Expand: tambah kolom baru yang boleh kosong, lalu backfill.
  2. Selama dua versi hidup, samakan kedua kolom (trigger, atau kode menulis keduanya).
  3. Deploy versi baru.
  4. Sesudah versi lama tidak dipakai dan tidak akan dikembalikan: backfill sisa, hapus kolom lama (contract).
- **Salah kaprah umum:** "Rename kolom itu perubahan kecil." "Expand dan contract boleh satu rilis."
- **Rangkuman:** tambah dulu, pindah kemudian, hapus paling akhir.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kolom `alamat` akan dipecah menjadi `jalan` dan `kota` tanpa downtime. Urutkan langkahnya.
- **Pertanyaan varian:** Kolom `harga` akan diubah dari bilangan bulat menjadi desimal, dan versi lama membacanya
  sebagai bilangan bulat. Cukupkah mengubah tipe kolom itu sekali jalan?
- **Kriteria tuntas:** tambah dua kolom boleh kosong, backfill, jaga kedua bentuk sama selama transisi, deploy
  pembaca baru, baru hapus `alamat` di rilis terpisah. Varian: tidak; perlakukan seperti kolom baru (tambah,
  isi, pindahkan pembaca, hapus belakangan).
- **Jawaban keliru yang lazim:** "Matikan aplikasi sebentar saat migrasi."

## Hands-on
- **Persiapan penjelasan:** Database latihan `latihan` berisi tabel `anggota` dengan kolom `hp` yang ingin
  diganti menjadi `telepon`. `psql` menjalankan SQL lewat singkatan `pm`.
- **Prediksi** (tanyakan): Sesudah kolom baru diisi, versi lama menambah anggota baru dengan `hp` saja. Apa isi
  `telepon` baris itu?
- **Perintah:**
  ```
  pm -d toko -q -c 'DROP DATABASE IF EXISTS latihan' -c 'CREATE DATABASE latihan'
  pm -d latihan -q -c "CREATE TABLE anggota (id serial primary key, hp text not null)" -c "INSERT INTO anggota (hp) VALUES ('0811'),('0822')"
  pm -d latihan -c 'ALTER TABLE anggota ADD COLUMN telepon text' -c 'UPDATE anggota SET telepon = hp'
  pm -d latihan -c "INSERT INTO anggota (hp) VALUES ('0833')" -c 'SELECT * FROM anggota ORDER BY id'
  pm -d latihan -c 'UPDATE anggota SET telepon = hp WHERE telepon IS NULL' -c 'ALTER TABLE anggota DROP COLUMN hp'
  pm -d latihan -c "INSERT INTO anggota (hp) VALUES ('0844')"
  ```
- **Hasil diharapkan:** baris `0833` punya `telepon` kosong (karena itu perlu trigger atau tulis ganda);
  sesudah contract, perintah terakhir gagal dengan `column "hp" of relation "anggota" does not exist`.
- **Gerbang 2:** Kolom lama baru boleh pergi ketika tidak ada lagi kode yang menyebutnya.
