# Break-it

Hanya di lab (`~/labs/spring/6-05`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.
`C=src/main/java/lab/idp/jadwal`. Hentikan aplikasi hanya lewat `mati` (PID lab sendiri).

## Skenario 1: "Pelanggan dapat pengingat dua kali"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-05 && C=src/main/java/lab/idp/jadwal; mati
  cp $A/breakit/PengingatJob.java $C/
  cek() { sql -q < $A/seed.sql; susun && mulai a && mulai b && sleep 20; mati
    sql -Atc "SELECT 'pengingat=' || count(*) || ' order=' || count(DISTINCT order_id) FROM notifications WHERE kind = 'ingat'"; }
  cek
  ```
  Beri tahu mentee: "Sejak aplikasi dijalankan dua instance, pelanggan mengeluh emailnya dobel. Di
  laptop developer tidak pernah terjadi."
- **Gejala:** `order=50`, tetapi `pengingat` lebih besar dari 50. Jumlahnya bergantung pada waktu mulai kedua instance terhadap tick cron (terukur 52, 63, dan mendekati 100 pada percobaan berbeda). Kalau tepat 50, ulangi `cek` sebelum menyimpulkan kodenya aman.
- **Petunjuk 1 (penuntun):** Kolom apa di `notifications` yang bisa memberi tahu siapa pengirimnya?
- **Petunjuk 2 (arah):** Kapan instance kedua tahu bahwa order itu sudah diingatkan?
- **Akar masalah:** dua scheduler menjalankan cron yang sama, tanpa kunci. Keduanya membaca daftar yang
  sama sebelum salah satunya menandai, dan penandaannya tanpa syarat.
- **Perbaikan benar:** klaim dulu, `UPDATE ... SET reminded_at = now() WHERE id = ? AND reminded_at IS NULL`,
  kirim hanya kalau 1 baris kena, **dan** pasang `@SchedulerLock`. Ulangi `cek`: `pengingat=50 order=50`.
  Sebut juga batasnya: mati sesudah klaim dan sebelum kirim berarti email hilang; untuk tidak hilang
  dan tidak ganda perlu outbox atau kunci idempotency di layanan email.
  **Bukan perbaikan:** menjalankan satu instance saja, atau menggeser jam salah satunya.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/PengingatJob.java && susun && sql -q < $A/seed.sql
  ```
- **Pertanyaan pencegahan:** "Bagaimana review kode menangkap ini sebelum instance kedua dinyalakan?"

## Skenario 2: "Order kedaluwarsa tidak batal sejak tadi pagi"
- **Prasyarat:** tugas mandiri lolos review hasil; `application.properties` tanpa `pool.size`.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-05 && C=src/main/java/lab/idp/jadwal; mati
  cp $A/breakit/LaporanJob.java $C/
  cek() { sql -q < $A/seed.sql; susun && mulai a && sleep 15
    sql -q -c "UPDATE orders SET expires_at = now() - interval '1 minute' WHERE id BETWEEN 201 AND 250"
    sleep 8; mati
    echo "detak=$(grep -c 'detak *$' a.log)"
    sql -Atc "SELECT 'masih-new=' || count(*) FROM orders WHERE status = 'NEW'"; }
  cek
  ```
  Beri tahu mentee: "Sejak fitur laporan mitra dirilis, pembatalan berhenti. Tidak ada error."
- **Gejala:** `masih-new=50`, `detak` hanya beberapa baris walau aplikasi nyala 20 detik.
- **Petunjuk 1 (penuntun):** Job mana yang terakhir menulis log, dan di thread apa?
- **Petunjuk 2 (arah):** Ada berapa thread scheduler?
- **Akar masalah:** satu thread scheduler, dan `kirimLaporan` menahannya (menunggu mitra, tanpa
  timeout). Semua job lain antre di belakangnya.
- **Perbaikan benar:** beri batas waktu di panggilan ke mitra, **dan** pisahkan: tambah
  `spring.task.scheduling.pool.size` atau beri laporan scheduler sendiri. Cukup buktikan dengan
  `spring.task.scheduling.pool.size=2` di `application.properties`, lalu `cek`: `masih-new=0` dan `detak`
  kurang lebih 10.
  **Bukan perbaikan:** restart berkala, atau `@Async` tanpa batas (laporan menumpuk).
- **Pemulihan lab:**
  ```
  mati; rm -f $C/LaporanJob.java && susun && sql -q < $A/seed.sql
  ```
  Hapus juga baris `pool.size` yang kamu tambahkan.
- **Pertanyaan pencegahan:** "Alert apa yang berbunyi kalau sebuah job **tidak** jalan?"
