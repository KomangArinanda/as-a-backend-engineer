# K4. Fencing token dan batas lock [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Anda meminjam ruang rapat satu jam, tertidur, dan bangun saat
  orang lain sudah memakainya. Anda masih merasa ruang itu milik Anda.
- **Inti:** Pemilik lock bisa terlambat tanpa sadar. Tempat tujuan tulisan yang
  harus menolak pemilik lama, dengan memeriksa nomor urut.
- **Istilah:** *fencing token* (nomor yang selalu naik, diberikan bersama lock),
  *pause* (program berhenti sebentar tanpa sadar), *idempotent* (dikerjakan dua
  kali, hasilnya sama dengan sekali).
- **Analogi:** Nomor antrean yang sudah lewat tidak dilayani lagi. Analogi
  berhenti di sini: di sini yang menolak adalah database, bukan petugas lock.
- **Mekanisme:**
  1. Mengambil lock sekaligus menaikkan penghitung, dalam satu script.
  2. Setiap tulisan membawa nomor itu.
  3. Database menerima hanya bila nomornya lebih besar daripada yang tersimpan:
     `WHERE fence < nomor`.
  4. Tulisan pemilik lama ditolak; aplikasi mencatatnya.
- **Batas lock:** TTL bisa habis saat job masih jalan; Redis bisa kehilangan key
  (restart tanpa penyimpanan, key dibuang karena memori penuh, pindah ke replica
  yang belum menerima lock); penghitung yang kembali ke nol membuat tulisan sah
  ditolak. Email atau pembayaran ke pihak lain tidak bisa dicegah oleh `fence`;
  pakai tanda unik agar idempotent.
- **Contoh:** token 1 terlambat, token 2 sudah menulis; tulisan token 1 ditolak.
- **Salah kaprah:** "TTL yang panjang menyelesaikan masalah." "Aplikasi cukup
  memeriksa lock sebelum menulis." Lock bisa habis sesudah diperiksa.
- **Rangkuman:** lock mengurangi tabrakan; fencing token menjaga data; efek di
  luar database perlu idempotency.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Database menyimpan `fence` 7. Datang tulisan dengan token 9,
  lalu 8, lalu 10. Mana yang diterima?
- **Pertanyaan varian:** Redis dinyalakan ulang tanpa data, sehingga penghitung
  mulai dari 1, sedangkan `fence` di database 10. Apa yang terjadi?
- **Kriteria tuntas:** 9 diterima, 8 ditolak, 10 diterima. Varian: semua tulisan
  ditolak sampai penghitung melewati 10; penghitung harus tahan lama.
- **Jawaban keliru yang lazim:** "8 diterima karena lebih besar dari 7."

## Hands-on
- **Persiapan penjelasan:** `UPDATE 1` berarti satu baris berubah, `UPDATE 0`
  berarti tulisan ditolak. `tulis B 2` artinya pemilik B dengan token 2.
- **Prediksi (pertanyaan ke mentee):** Sesudah B (token 2) dan A (token 1), B
  mengulang tulisannya dengan token 2. Diterima atau ditolak?
- **Perintah:**
  ```
  pm -c "CREATE TABLE IF NOT EXISTS latihan_fence(id int PRIMARY KEY, isi text, fence bigint NOT NULL)"
  pm -c "INSERT INTO latihan_fence VALUES (1,'awal',0) ON CONFLICT (id) DO UPDATE SET isi='awal', fence=0"
  tulis() { pm -c "UPDATE latihan_fence SET isi='$1', fence=$2 WHERE id = 1 AND fence < $2"; }
  tulis B 2
  tulis A 1
  pm -At -c "SELECT isi, fence FROM latihan_fence"
  tulis B 2
  pm -c "DROP TABLE latihan_fence"
  ```
- **Hasil diharapkan:** `CREATE TABLE`, `INSERT 0 1`, `UPDATE 1`, `UPDATE 0`,
  `B|2`, `UPDATE 0`, `DROP TABLE`.
- **Gerbang 2:** Syaratnya "lebih besar", sehingga token yang sama pun ditolak.
  Bila satu pemilik perlu menulis beberapa kali, syaratnya harus dirancang lain.
