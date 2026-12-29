# Break-it

Hanya di lab (`~/labs/spring/password-session-oauth`). Jalankan skill `preflight` (kategori Break-it) dulu.
Pastikan `TAHAP 4 LULUS`, `A` terisi, dan `. $A/bantu.sh` sudah dijalankan. Jangan beri tahu mentee isi
`aset/rusak.sh`, `aset/sabotase/`, atau berkas ini sebelum dia mendiagnosis. Semua password di lab palsu.

## Skenario 1: password terbaca
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  bash $A/rusak.sh 1
  nyala
  api /api/daftar -H "$J" -d '{"email":"dina@contoh.test","password":"sepeda-biru-77"}'
  ```
  Beri tahu mentee: "Rekan menambahkan penyesuaian untuk uji beban. Semua fitur masih jalan. Auditor bilang
  ia bisa membaca password anggota baru. Buktikan di mana saja, lalu tutup."
- **Gejala:** daftar dan login tetap sukses. `pm -c "SELECT email, password_hash FROM akun ORDER BY id DESC LIMIT 3"`
  menampilkan password asli pada akun baru, dan `grep sepeda app.log` menampilkannya di log.
- **Petunjuk 1 (penuntun):** Password melewati tempat apa saja sejak diketik? Periksa satu per satu.
- **Petunjuk 2 (arah):** Lihat nama class di baris log itu. Lalu baca `PasswordConfig`.
- **Akar masalah:** dua hal terpisah. `PasswordEncoder` diganti sehingga `encode` mengembalikan teks asli,
  dan ada filter baru yang mencetak seluruh isi request (lewat jalur mentah, sehingga `toString` yang
  menyamarkan password tidak berpengaruh).
- **Perbaikan benar:** kembalikan BCrypt; hapus pencatatan isi request (atau jangan pernah isi untuk
  endpoint ber-password); tangani data yang sudah bocor. Salin dulu temuan Anda, karena `nyala`
  mengosongkan `app.log`. Sesudah encoder dipulihkan, akun bocor tidak bisa login. Batalkan password-nya
  dan minta pemiliknya membuat yang baru:
  ```
  pm -c "UPDATE akun SET password_hash = '!reset' WHERE password_hash NOT LIKE '\$2%'"
  ```
  Di sistem sungguhan: log lama juga dibersihkan dan pemilik diberi tahu, karena password itu sudah bocor.
  **Bukan perbaikan:** meng-hash ulang password bocor lalu menganggapnya selesai, atau hanya menurunkan level log.
- **Pemulihan lab:**
  ```
  mati
  bash $A/rusak.sh pulih
  nyala && bash $A/uji.sh 4
  pm -c "UPDATE akun SET password_hash = '!reset' WHERE password_hash NOT LIKE '\$2%'"
  ```
- **Pertanyaan pencegahan:** "Pemeriksaan otomatis apa yang akan menggagalkan perubahan seperti ini?"

## Skenario 2: logout yang tidak mengeluarkan
- **Prasyarat:** Skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  bash $A/rusak.sh 2
  nyala
  api /api/login -c s.cookie -H "$J" -d '{"email":"sari@contoh.test","password":"kucing-oren-99"}'
  cp s.cookie salinan.cookie
  api /api/logout -X POST -b s.cookie -c s.cookie
  api /api/saya -b s.cookie
  api /api/saya -b salinan.cookie
  ```
  Bila `sari` belum ada, daftarkan dulu (lihat `lab.md` tahap 3). Beri tahu mentee: "Di warnet, anggota sudah
  logout, tetapi orang yang sempat menyalin cookie-nya masih bisa masuk."
- **Gejala:** logout `204`; `s.cookie` mendapat `401`, tetapi `salinan.cookie` mendapat `200`.
- **Petunjuk 1 (penuntun):** Siapa yang menghapus: browser atau server? Apa bedanya bagi salinan cookie?
- **Petunjuk 2 (arah):** Tambahkan satu baris log di method `logout` Anda. Apakah ia tercetak? Bila tidak,
  apa yang menjawab sebelum controller?
- **Akar masalah:** filter baru menjawab `/api/logout` sendiri dan hanya menyuruh browser membuang cookie.
  Session di server tidak pernah dihapus.
- **Perbaikan benar:** hapus filter itu (atau pastikan session di-`invalidate` di server), lalu buktikan
  dengan salinan cookie.
  **Bukan perbaikan:** memperpendek timeout saja, atau menambah penghapusan cookie di sisi browser.
- **Pemulihan lab:**
  ```
  mati
  bash $A/rusak.sh pulih
  nyala && bash $A/uji.sh 4
  ```
- **Pertanyaan pencegahan:** "Bagaimana sebuah tes membuktikan logout tanpa mempercayai browser?"

## Catatan mentor
TODO(mentor): cerita nyata log yang memuat data rahasia atau session yang tidak berakhir.
