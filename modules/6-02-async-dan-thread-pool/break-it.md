# Break-it

Hanya di lab (`~/labs/spring/6-02`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil, `A` terisi, dan fungsi dari
Persiapan terdefinisi. Jangan beri tahu mentee isi berkas sabotase sebelum dia mendiagnosis.
`C=src/main/java/lab/idp/notif`. Hentikan aplikasi hanya lewat `mati` (PID lab sendiri).

## Skenario 1: "Max sudah 8, kok cuma dua yang kerja?"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-02 && C=src/main/java/lab/idp/notif
  cp $A/breakit/Lampiran.java $C/
  nyala
  api /status; api '/lampiran?jumlah=100' -X POST; api /status
  ```
  Beri tahu mentee: "Pengiriman lampiran lambat sekali. Tim sudah menaikkan max jadi 8. Tidak ada
  perubahan, dan memorinya naik tiap ada kiriman massal."
- **Gejala:** `lampiranExecutor` menunjukkan `max=8` tetapi `pool=2`, `antre` kurang lebih 98, dan
  `heapTerpakaiMb` naik puluhan MB (di uji saya kurang lebih 100).
- **Petunjuk 1 (penuntun):** Kapan executor membuat thread ketiga?
- **Petunjuk 2 (arah):** Berapa kapasitas antrean kalau tidak diisi? Apa isi tiap tugas yang antre?
- **Akar masalah:** `queueCapacity` tidak diisi, jadi antrean tanpa batas. Max tidak pernah dipakai,
  dan tiap tugas antre menahan lampiran 512 KB di heap.
- **Perbaikan benar:** batasi antrean dan pilih rejection policy dengan sadar, misalnya
  `setQueueCapacity(20)` dan `CallerRunsPolicy`. Ulangi: `pool=8`, `antre` paling banyak 20,
  request jadi lebih lama (backpressure). Lebih baik lagi: antrekan id, bukan isi lampiran.
  **Bukan perbaikan:** menaikkan max, core, atau `-Xmx` saja.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/Lampiran.java
  ```
- **Pertanyaan pencegahan:** "Metrik executor apa yang kamu pasang alarm, dan di angka berapa?"

## Skenario 2: "Tiap deploy, ada struk yang hilang"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/6-02 && C=src/main/java/lab/idp/notif
  cp $A/breakit/Struk.java $C/
  deploy() { nyala && api '/struk?jumlah=40' -X POST && mati; echo "terkirim=$(grep -c 'struk terkirim' app.log)"; }
  deploy
  ```
  Beri tahu mentee: "Semua permintaan struk dijawab `202`. Sesudah deploy, sebagian pelanggan
  tidak menerima struk. Log error tidak ada."
- **Gejala:** `status 202`, tetapi `terkirim` jauh di bawah 40 (biasanya hanya beberapa).
- **Petunjuk 1 (penuntun):** `202` berarti apa: sudah dikirim, atau baru antre?
- **Petunjuk 2 (arah):** Saat `SIGTERM`, apa yang dilakukan executor ini terhadap antreannya?
- **Akar masalah:** executor tanpa `setWaitForTasksToCompleteOnShutdown` dan tanpa
  `setAwaitTerminationSeconds`. Antrean di memori dibuang.
- **Perbaikan benar:** pasang **keduanya**, dengan batas yang cukup untuk antrean penuh (100 tugas,
  1 thread, 200 ms: kurang lebih 20 detik) dan lebih pendek dari batas platform. Ulangi `deploy`:
  `terkirim=40`. Sebut juga batasnya: `SIGKILL` atau crash tetap membuang antrean.
  **Bukan perbaikan:** `sleep` sebelum mematikan, atau hanya salah satu setelan.
- **Pemulihan lab:**
  ```
  mati; rm -f $C/Struk.java
  ```
- **Pertanyaan pencegahan:** "Bagaimana kamu membuktikan tidak ada yang hilang saat deploy?"
