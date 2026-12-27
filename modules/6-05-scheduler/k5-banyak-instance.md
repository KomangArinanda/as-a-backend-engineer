# K5. Banyak instance: job ganda dan ShedLock [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tiap instance punya scheduler sendiri dan tidak tahu yang lain. ShedLock memakai satu baris di
  database sebagai kunci: yang mendapatnya jalan, yang lain **melewati** putaran itu.
- **Mekanisme:** `@SchedulerLock(name, lockAtMostFor, lockAtLeastFor)`, `@EnableSchedulerLock`, satu bean
  `LockProvider`, dan tabel `shedlock` dengan `name` sebagai primary key. `usingDbTime()` memakai jam
  database. `lockAtMostFor`: batas kunci kalau pemegangnya mati. `lockAtLeastFor`: kunci ditahan minimal
  selama itu walau job sudah selesai.
- **Analogi:** Satu kunci kamar mandi di meja resepsionis. Bedanya: kuncinya punya kedaluwarsa. Kalau
  kamu terlalu lama, orang lain diberi kunci walau kamu masih di dalam.
- **Contoh konkret:** Hands-on: dua instance, lalu bunuh pemegang kunci.
- **Salah kaprah umum:** (1) "ShedLock menjamin job jalan tepat sekali." Tidak; ia hanya mencegah jalan
  bersamaan selama kunci berlaku. (2) "`lockAtMostFor` itu timeout job." Job tidak dihentikan.
  (3) "Instance lain antre menunggu." Tidak, ia melewati.
- **Pendalaman:** [S] `lockAtLeastFor` menutup selisih jam antar instance pada job pendek. [B] Jangan
  menghapus baris `shedlock` dengan tangan; README ShedLock memperingatkan baris itu di-cache.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua instance, cron tiap menit, job selesai 2 detik, `lockAtLeastFor` 90 detik. Seberapa sering job itu
  benar-benar jalan?
- **Pertanyaan varian:** Dua job berbeda, `kirimInvoice` dan `hapusSesi`, sama-sama diberi `@SchedulerLock(name = "job")`. Apa
  akibatnya?
- **Kriteria tuntas:** Kurang lebih tiap 2 menit: putaran yang jatuh selagi kunci masih ditahan dilewati. Varian: keduanya berbagi satu
  baris kunci, jadi yang satu dilewati selama kunci dipegang yang lain, tanpa error.
- **Jawaban keliru yang lazim:** "Tetap tiap menit karena job sudah selesai" atau "masing-masing punya kunci sendiri".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiap 2 detik, berapa instance yang mencetak, tanpa dan dengan
  kunci? Sesudah pemegang dibunuh, kapan instance lain jalan?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && L=src/main/java/lab/idp/jadwal/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-05 tidak ada, ulangi Persiapan"
  cat > $L/K5.java <<'EOF'
  package lab.idp.jadwal.latihan;

  import java.time.LocalTime;
  import javax.sql.DataSource;
  import net.javacrumbs.shedlock.core.LockProvider;
  import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
  import net.javacrumbs.shedlock.spring.annotation.*;
  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.context.annotation.*;
  import org.springframework.jdbc.core.JdbcTemplate;
  import org.springframework.scheduling.annotation.*;

  @Configuration
  @EnableScheduling
  @EnableSchedulerLock(defaultLockAtMostFor = "30s")
  class K5 {
      @Value("${app.instance}") String instance;
      @Value("${app.kerja-ms:0}") long kerjaMs;

      @Bean
      LockProvider lockProvider(DataSource ds) {
          return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                  .withJdbcTemplate(new JdbcTemplate(ds)).usingDbTime().build());
      }

      @Scheduled(cron = "*/2 * * * * *")
      // KUNCI
      void tagih() throws InterruptedException {
          System.out.println(">> " + LocalTime.now().toString().substring(0, 8) + " tagih oleh " + instance);
          Thread.sleep(kerjaMs);
      }
  }
  EOF
  susun && mulai a && mulai b && sleep 18; mati
  grep -h '^>>' a.log b.log | sort
  sed -i.bak 's|// KUNCI|@SchedulerLock(name = "latihanK5", lockAtLeastFor = "1s")|' $L/K5.java && rm $L/K5.java.bak
  susun && mulai a && mulai b && sleep 18; mati
  echo "dengan kunci"; grep -h '^>>' a.log b.log | sort
  sql -c "SELECT name, lock_until - locked_at AS ditahan FROM shedlock WHERE name = 'latihanK5'"
  ```
  Lalu bunuh pemegang kunci (hanya proses lab `a`, lewat `$AKHIR`):
  ```
  mulai a --app.kerja-ms=600000; A_PID=$AKHIR; sleep 15
  grep '^>>' a.log
  kill -9 $A_PID; date +%T; mulai b; sleep 35; mati
  grep '^>>' b.log | head -2
  rm $L/K5.java && rmdir $L
  ```
- **Hasil diharapkan:** Tanpa kunci: tiap kurang lebih 2 detik muncul **dua** baris (`a` dan `b`). Dengan kunci:
  satu baris saja per putaran; namanya bisa berganti. `ditahan` kurang lebih `00:00:01`. Sesudah `kill -9`,
  `a` hanya mencetak satu baris, dan baris pertama `b` waktunya kurang lebih 30 detik sesudah baris `a`,
  walau `b` sudah nyala lebih dulu. Jumlah baris bergantung pada lama startup mesinmu.
- **Gerbang 2:** Tanyakan: baris mana yang berubah kalau `lockAtMostFor` 6 jam?
