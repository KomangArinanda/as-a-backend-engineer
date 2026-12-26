# Break-it

Hanya di lab (`~/labs/spring/6-99`, project Compose `idp-lab-6-99`). Jalankan skill
`preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos `review.md`. Muat
perkakas: `. $A/bantu.sh`. Jangan beri tahu mentee isi sabotase sebelum ia mendiagnosis.

## Skenario: Endpoint refund yang menyusul setelah tinjauan
- **Prasyarat:** `uji.sh` lolos; aplikasi dan stub mati.
- **Sabotase (perintah):** rekan satu tim menambah fitur refund sesudah tinjauanmu selesai.
  ```
  cp $A/breakit/RefundController.java src/main/java/lab/idp/order/
  nyala && stub_nyala
  ```
  Beri tahu mentee: "Sejak rilis refund, saat gateway lambat, **melihat order** pun gagal."
- **Gejala:** tiru dua refund bersamaan saat gateway lambat, lalu baca satu order.
  ```
  curl -s "localhost:58692/_admin/set?delayMs=15000"
  id=$(api 1 /orders -H 'Content-Type: application/json' -d '{"total":100}' | sed -n 's/.*"id":\([0-9]*\).*/\1/p')
  api 1 /refund/$id -X POST > refund1.txt & R1=$!
  api 1 /refund/$id -X POST > refund2.txt & R2=$!
  sleep 1; api 1 /orders/$id | tail -1
  wait $R1 $R2; grep -c 'Connection is not available' app.log
  ```
  Bacaan order menjawab `status 500`, dan hitungan terakhir 1 atau lebih.
- **Petunjuk 1 (penuntun):** Endpoint yang gagal tidak memanggil gateway. Apa yang ia
  butuhkan yang sedang dipegang pihak lain?
- **Petunjuk 2 (arah):** Berapa koneksi ada, dan siapa memegangnya selama gateway diam?
  Bandingkan dengan perbaikanmu di `bayar`.
- **Akar masalah:** Fitur baru memanggil HTTP tanpa timeout di dalam `@Transactional`, dengan
  klien buatan sendiri. Perbaikanmu di `bayar` tidak berlaku di sini. Endpoint ini juga tidak
  memeriksa pemilik order.
- **Perbaikan benar:** satu tempat untuk membuat klien gateway (dengan timeout) yang dipakai
  semua pemanggil; panggilan HTTP di luar transaksi dengan status antara; cek pemilik.
- **Pemulihan lab:** keluarkan berkas fitur ke luar `src/`.
  ```
  mati; stub_mati
  mv src/main/java/lab/idp/order/RefundController.java refund-breakit.java.bak
  rm refund1.txt refund2.txt
  ```
- **Pertanyaan pencegahan:** "Apa yang menangkap kesalahan ini pada endpoint yang belum
  ditulis?" (Jawaban kuat: klien bersama ber-timeout, aturan tim "tanpa I/O jaringan dalam
  transaksi" yang diperiksa di review atau aturan arsitektur, uji dengan ketergantungan
  lambat, alert waktu tunggu pool.)
