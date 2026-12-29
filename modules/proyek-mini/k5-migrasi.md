# K5. Migrasi: skema yang ikut berkembang [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Setiap perubahan skema adalah berkas SQL bernomor yang dijalankan Flyway sekali, berurutan, dan dicatat. Berkas yang sudah jalan tidak diubah; perubahan berikutnya adalah berkas baru.
- **Mekanisme:** Saat start: Flyway membandingkan riwayat dengan berkas, menjalankan yang belum, lalu Hibernate `validate` membandingkan entity dengan tabel. Kolom baru pada tabel berisi data harus boleh kosong atau punya `DEFAULT`.
- **Analogi:** Catatan renovasi rumah: ditambah, tidak ditulis ulang. Berhenti di sini: Flyway memeriksa sendiri apakah catatan lama masih sama.
- **Contoh konkret:** `ADD COLUMN kota ... NOT NULL` pada tabel berisi gagal: `column "kota" of relation "anggota" contains null values`.
- **Salah kaprah umum:** (1) "Di laptop saya jalan, berarti migrasinya aman." Database kosong tidak punya data lama. (2) "`ddl-auto=update` lebih praktis." Tidak ada riwayat dan hasilnya tidak bisa diduga.
- **Pendalaman:** [S] mengubah nama kolom tanpa mematikan aplikasi (4-05).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tabel `produk` berisi 300 baris perlu kolom wajib `kode` yang berbeda untuk tiap baris. Bagaimana migrasinya?
- **Pertanyaan varian:** Entity diberi field baru tetapi migrasinya lupa ditulis. Kapan Anda tahu, dengan `validate`?
- **Kriteria tuntas:** Tambah kolom yang boleh kosong, isi dari data yang ada (misalnya dari `id`), lalu `SET NOT NULL`; satu nilai `DEFAULT` tidak bisa memberi nilai berbeda. Varian: saat start, `missing column`.
- **Jawaban keliru yang lazim:** "`NOT NULL DEFAULT ''`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa baris riwayat migrasi sekarang, dan bertambah kapan?
- **Perintah:**
  ```
  pm -c 'SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank'
  ls src/main/resources/db/migration
  ```
- **Hasil diharapkan:** Satu baris per berkas migrasi (sebelum tahap 1 hanya versi 1), semuanya `t`.
- **Gerbang 2:** Mentee menjelaskan apa yang terjadi bila `nyala` dijalankan dua kali.
