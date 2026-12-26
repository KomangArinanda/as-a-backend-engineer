# K3. Pool scheduler dan job yang saling menahan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Scheduler bawaan Spring Boot hanya punya **satu** thread. Satu job yang lama menahan semua
  job lain. Tidak ada error.
- **Mekanisme:** Semua `@Scheduled` berbagi satu `ThreadPoolTaskScheduler` (nama thread `scheduling-`).
  `spring.task.scheduling.pool.size` menambah thread. Ini pool yang berbeda dari executor `@Async` (6-02).
- **Analogi:** Satu kasir untuk semua antrean. Satu pelanggan dengan troli penuh menahan yang cuma beli
  air. Bedanya: di sini pelanggan yang menunggu tidak protes, mereka hanya tidak terlayani.
- **Contoh konkret:** Hands-on: job `Detak` (sudah ada di proyek) berhenti saat job lain tidur.
- **Salah kaprah umum:** (1) "Tiap `@Scheduled` punya thread sendiri." Tidak. (2) "Naikkan pool setinggi
  mungkin." Pool hanya menunda masalah kalau job macet tanpa timeout. (3) "Pool besar membuat satu job
  jalan paralel dengan dirinya." Tidak (K4).
- **Pendalaman:** [S] Job kritis bisa diberi scheduler sendiri lewat atribut `scheduler` di `@Scheduled`.
  [B] Dengan `spring.threads.virtual.enabled` scheduler-nya diganti dan `pool.size` tidak dipakai.
  TODO(verify): perilaku rinci mode itu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Ada lima job, satu memanggil API tanpa timeout dan suatu hari macet. Apa yang terjadi
  pada empat lainnya, dan bagaimana kamu tahu?
- **Pertanyaan varian:** Pool sudah 5. Macetnya masih bisa merugikan apa?
- **Kriteria tuntas:** Keempatnya berhenti tanpa error; hanya ketahuan dari tidak adanya log atau metrik
  "terakhir sukses". Varian: job yang macet itu sendiri tidak pernah jalan lagi dan menahan satu thread,
  jadi tetap perlu timeout di panggilan keluar.
- **Jawaban keliru yang lazim:** "Aplikasinya akan error atau restart."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa baris `detak` muncul selagi job lambat tidur 12 detik?
  Bagaimana kalau pool 2?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && L=src/main/java/lab/idp/jadwal/latihan; mkdir -p $L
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
    jalan 12 --spring.task.scheduling.pool.size=$p
    echo "pool=$p"; grep -E '^>>|detak *$' app.log | sed 's/.*\[ *\([^]]*\)\].*: detak/detak di \1/'
  done
  rm $L/K3.java && rmdir $L
  ```
- **Hasil diharapkan:** `pool=1`: kurang lebih dua baris `detak` di `scheduling-1`, lalu `lambat mulai` di
  thread yang sama, dan tidak ada `detak` lagi. `pool=2`: `detak` terus muncul (kurang lebih lima atau enam baris)
  sementara `lambat` jalan.
- **Gerbang 2:** Minta mentee menunjuk bukti di log bahwa kedua job memakai thread yang sama.
