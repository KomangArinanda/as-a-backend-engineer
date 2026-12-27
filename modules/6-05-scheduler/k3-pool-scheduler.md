# K3. Pool scheduler dan job yang saling menahan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Scheduler bawaan Spring Boot hanya punya **satu** thread. Satu job yang lama menahan semua
  job lain. Tidak ada error.
- **Mekanisme:** Semua `@Scheduled` berbagi satu `ThreadPoolTaskScheduler` (nama thread `scheduling-`).
  `spring.task.scheduling.pool.size` menambah thread. Ini pool yang berbeda dari executor `@Async` (6-02).
- **Analogi:** Satu kasir untuk semua antrean. Satu pelanggan dengan troli penuh menahan yang cuma beli
  air. Bedanya: di sini pelanggan yang menunggu tidak protes, mereka hanya tidak terlayani.
- **Contoh konkret:** Hands-on: job `Detak` (sudah ada di proyek) berhenti saat job lain tidur.
- **Antrean dan bukti:** job yang jatuh tempo saat semua thread sibuk tidak dibuang, hanya terlambat. Thread dump
  (`jcmd <pid> Thread.print`) menunjukkan thread `scheduling-` sedang di baris apa.
- **Scheduler sendiri:** begitu kamu membuat bean `TaskScheduler`, Boot tidak membuat bawaannya. Buat juga bean
  bernama `taskScheduler`, kalau tidak job lain ikut memakai scheduler khusus itu.
- **Salah kaprah umum:** (1) "Tiap `@Scheduled` punya thread sendiri." Tidak. (2) "Naikkan pool setinggi
  mungkin." Pool hanya menunda masalah kalau job macet tanpa timeout. (3) "Pool besar membuat satu job
  jalan paralel dengan dirinya." Tidak (K4).
- **Pendalaman:** [S] Job kritis bisa diberi scheduler sendiri lewat atribut `scheduler` di `@Scheduled`.
  [B] Dengan `spring.threads.virtual.enabled` scheduler-nya diganti dan `pool.size` tidak dipakai.
  TODO(verify): perilaku rinci mode itu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pool scheduler 2. Pukul 10.00.00 job A (40 detik) dan B (10 detik) sudah mengambil thread, lalu job C
  (1 detik) jatuh tempo. Kapan C paling cepat mulai, dan di thread siapa?
- **Pertanyaan varian:** Job laporan (10 menit) dipindah ke scheduler sendiri dengan benar. Scheduler utama tetap 1 thread berisi job
  rekap (30 detik) dan job detak (tiap 2 detik). Apakah detak sekarang selalu tepat waktu?
- **Kriteria tuntas:** 10.00.10, di thread yang baru ditinggalkan B; C tidak hilang, hanya terlambat. Varian: tidak; pemisahan hanya
  melindungi dari laporan, detak masih menunggu di belakang rekap.
- **Jawaban keliru yang lazim:** "C dibuang", "Spring menambah thread sendiri", atau "sudah dipisah, jadi aman semua".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa baris `detak` muncul selagi job lambat tidur 12 detik?
  Bagaimana kalau pool 2?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && L=src/main/java/lab/idp/jadwal/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-05 tidak ada, ulangi Persiapan"
  cat > $L/K3.java <<'EOF'
  package lab.idp.jadwal.latihan;

  import org.springframework.context.annotation.Configuration;
  import org.springframework.scheduling.annotation.EnableScheduling;
  import org.springframework.scheduling.annotation.Scheduled;

  @Configuration
  @EnableScheduling
  class K3 {
      @Scheduled(initialDelay = 3000, fixedDelay = 60000)
      void lambat() throws InterruptedException {
          System.out.println(">> lambat mulai di " + Thread.currentThread().getName());
          Thread.sleep(12000);
      }
  }
  EOF
  for p in 1 2; do
    jalan 10 --spring.task.scheduling.pool.size=$p
    echo "pool=$p"; grep -E '^>>|detak *$' app.log | sed 's/.*\[ *\([^]]*\)\].*: detak/detak di \1/'
  done
  rm $L/K3.java && rmdir $L
  ```
- **Hasil diharapkan:** `pool=1`: kurang lebih dua baris `detak` di `scheduling-1`, lalu `lambat mulai` di
  thread yang sama, dan tidak ada `detak` lagi. `pool=2`: `detak` terus muncul (kurang lebih lima atau enam baris)
  sementara `lambat` jalan.
- **Gerbang 2:** Minta mentee menunjuk bukti di log bahwa kedua job memakai thread yang sama.
