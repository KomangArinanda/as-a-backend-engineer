# K1. Primary, replica, dan streaming replication [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Satu buku pesanan dibaca dan ditulis semua orang. Menyalin
  ulang seluruh buku tiap jam membuat salinannya selalu ketinggalan.
- **Inti:** Primary menerima perubahan lalu mengirim catatan perubahannya terus
  menerus kepada replica. Replica menerapkan catatan itu pada salinannya.
- **Istilah:** *primary* (server yang menerima tulisan), *replica* (server yang
  mengikuti), *WAL* (catatan berurutan tentang tiap perubahan), *streaming
  replication* (WAL dikirim terus menerus lewat jaringan).
- **Analogi:** Teman yang tidak masuk kelas menyalin catatan Anda baris demi
  baris. Analogi berhenti di sini: replica tidak pernah meringkas atau bertanya.
- **Mekanisme:**
  1. Replica disiapkan dengan salinan penuh (`pg_basebackup`).
  2. Primary menulis tiap perubahan ke WAL.
  3. Sambungan replikasi mengalirkan WAL ke replica.
  4. Replica menerapkan WAL. Ia menolak tulisan dari aplikasi.
- **Contoh konkret:** `aset/replica.sh` dan `aset/primary-init.sh` (boleh dibaca).
- **Salah kaprah umum:** "Replica menyalin ulang seluruh database secara berkala."
  "Aplikasi boleh menulis ke replica, nanti digabung."
- **Rangkuman:** salin sekali; alirkan perubahan; tulis hanya di primary.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Seorang rekan berkata, "Kita sudah punya replica, jadi kalau ada yang salah menghapus tabel, datanya masih aman di sana." Apa tanggapan Anda, dan mengapa?
- **Pertanyaan varian:** Sebuah aplikasi pencatat sensor hampir hanya menulis dan sangat jarang membaca. Seberapa jauh replica meringankan beban tulis primary?
- **Kriteria tuntas:** Penghapusan adalah perubahan, masuk WAL, dan diterapkan juga di replica; untuk itu perlu backup. Varian: hampir tidak meringankan, semua tulisan tetap lewat primary dan replica harus menerapkannya juga.
- **Jawaban keliru yang lazim:** "Aman, replica menyimpan data lama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa yang terjadi bila Anda mencoba menambah menu langsung di replica?
- **Perintah:**
  ```
  pp -Atc "select pg_is_in_recovery()"
  pr -Atc "select pg_is_in_recovery()"
  pp -c "select application_name, state, sync_state from pg_stat_replication"
  pr -c "insert into menu (nama, harga) values ('Bakso', 10000)"
  pp -c "insert into menu (nama, harga) values ('Bakso', 10000)"
  pr -Atc "select count(*) from menu"
  ```
- **Hasil diharapkan:** `f` lalu `t`. Satu baris `replica1 | streaming | async`. Sisipan di replica gagal: `cannot execute INSERT in a read-only transaction`. Sisipan di primary berhasil, dan replica menghitung `4`.
- **Gerbang 2:** `t` berarti server sedang dalam mode mengikuti (*recovery*). Data sampai di replica tanpa Anda menyalinnya.
