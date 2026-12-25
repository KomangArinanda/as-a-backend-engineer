# Break-it

Hanya di lab (`~/labs/spring/4-99/order-service`, database `idpspring`). Jalankan skill
`preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos `review.md` dan
sudah di-`commit`. Muat perkakas: `. $A/bantu.sh`. Jangan beri tahu mentee isi sabotase
sebelum ia mencoba mendiagnosis. Skenario ini meniru regresi sesudah insiden "selesai":
perbaikan yang hanya menambal satu tempat akan lepas di kode baru.

## Skenario: Fitur impor yang buru-buru dirilis
- **Prasyarat:** review lolos. `pm -tAc "SELECT count(*) FROM orders WHERE order_no LIKE
  'IMP-%'"` menjawab `0`.
- **Sabotase (perintah):** rekan satu tim menambah endpoint impor order mitra.
  ```
  cp $A/breakit/ImporController.java src/main/java/lab/idp/order/web/
  nyala
  ```
  Beri tahu mentee: "Mitra bilang impornya gagal, tetapi sebagian order sudah masuk.
  Mereka mengulang kirim, jadi sekarang dobel. Ulangi, cari sebabnya, perbaiki, lalu
  pastikan tidak terulang di endpoint berikutnya." Permintaan mitra:
  `api '/api/impor?jumlah=5&rusak=4' -X POST`.
- **Gejala:** respons `500`, tetapi
  `pm -tAc "SELECT count(*) FROM orders WHERE order_no LIKE 'IMP-%'"` menjawab `3`
  (naik `3` tiap diulang). `grep -o 'BarisRusakException.*' app.log` menampilkan
  `baris 4 rusak`, bila handler-mu menulis exception ke log.
- **Petunjuk 1 (penuntun):** Method-nya sudah beranotasi transaksi. Apa yang sebenarnya
  dilakukan anotasi itu ketika method keluar lewat exception?
- **Petunjuk 2 (arah):** Jenis exception apa yang dilempar? Bandingkan dengan laporan
  nomor 6 di tiket.
- **Akar masalah:** Checked exception tidak memicu rollback secara bawaan. Perbaikanmu
  di order dulu hanya berlaku untuk method itu.
- **Perbaikan benar:** `@Transactional(rollbackFor = ...)` di method impor (letak di
  service lebih rapi daripada di controller). Pencegahan untuk seluruh aplikasi:
  `@EnableTransactionManagement(rollbackOn = RollbackOn.ALL_EXCEPTIONS)` pada satu kelas
  `@Configuration` (dijalankan pada versi referensi: baris impor menjadi `0`), atau
  aturan tim bahwa exception bisnis turunan `RuntimeException`.
- **Pemulihan lab:** keluarkan berkas fitur, lalu bersihkan baris impor.
  ```
  mati
  mv src/main/java/lab/idp/order/web/ImporController.java ../impor-breakit.java.bak
  pm -c "DELETE FROM orders WHERE order_no LIKE 'IMP-%'"
  ```
  Kalau kamu menambah kelas konfigurasi sebagai pencegahan, biarkan bila mentee
  memutuskan demikian, lalu jalankan ulang `review.md`.
- **Pertanyaan pencegahan:** "Apa yang menangkap kesalahan jenis ini pada endpoint yang
  belum ditulis?" (Jawaban kuat: satu keputusan global tentang rollback yang tercatat di
  ADR, aturan exception tim, tes perilaku gagal untuk tiap penulisan, review.)
