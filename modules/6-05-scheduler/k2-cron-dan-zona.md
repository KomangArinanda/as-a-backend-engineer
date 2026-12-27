# K2. Cron dan zona waktu eksplisit [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Cron menjawab "jam berapa", bukan "tiap berapa lama". Cron Spring punya **enam** field:
  detik, menit, jam, tanggal, bulan, hari. Jam itu milik suatu zona. Tulis zonanya.
- **Mekanisme:** `@Scheduled(cron = "0 0 2 * * *", zone = "Asia/Jakarta")`. Tanpa `zone`, dipakai zona
  default JVM, yang mengikuti mesin atau container. `CronExpression.next()` menghitung waktu berikutnya.
- **Analogi:** "Telepon saya jam 2" belum lengkap kalau penelepon ada di negara lain. Bedanya: mesin
  tidak akan bertanya balik.
- **Contoh konkret:** Hands-on: satu cron, tiga zona.
- **Field dan terlewat:** `*` = setiap nilai; `* 0 2 * * *` berarti 60 kali antara 02.00.00 dan 02.00.59. Cron yang
  jatuh saat aplikasi mati tidak disusul. Kalau pekerjaannya wajib terjadi, buat job yang lebih sering mencari
  periode yang belum selesai.
- **Salah kaprah umum:** (1) "Cron lima field seperti `crontab` bisa langsung dipakai." Spring menolaknya.
  (2) "Server pasti memakai waktu lokal kita." Image container umumnya UTC. TODO(verify): image
  yang kamu pakai. (3) "`*/7` berarti tiap tujuh menit persis." Hitungannya mulai lagi tiap jam.
- **Pendalaman:** [S] Zona dengan daylight saving punya jam yang hilang dan jam yang terulang. Job harian
  di sekitar jam itu perlu diuji. [B] `cron = "-"` mematikan job lewat konfigurasi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `0 */45 * * * *` dimaksudkan "tiap 45 menit". Jam berapa saja ia mulai antara 09.00 dan 11.00?
- **Pertanyaan varian:** Job `0 0 6 * * MON-FRI` dengan `zone = "Asia/Jayapura"` (UTC+9). Putaran "Senin" terjadi hari apa dan jam
  berapa di UTC?
- **Kriteria tuntas:** 09.00, 09.45, 10.00, 10.45, 11.00: hitungan menit mulai lagi tiap jam, jadi jaraknya berselang 45 dan 15.
  Varian: Minggu 21.00 UTC; hari `MON` dinilai di zona job.
- **Jawaban keliru yang lazim:** "09.00, 09.45, 10.30" atau "Senin 15.00 UTC".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Jam 02.00 Jakarta itu jam berapa UTC? Apa yang terjadi pada
  jadwal 02.30 di New York pada hari jamnya dimajukan?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && mkdir -p latihan || echo "STOP: folder ~/labs/spring/6-05 tidak ada, ulangi Persiapan"
  cat > latihan/Cron.java <<'EOF'
  import java.time.*;
  import org.springframework.scheduling.support.CronExpression;

  public class Cron {
      static void cetak(String cron, String zona, String dari, int n) {
          ZonedDateTime t = Instant.parse(dari).atZone(ZoneId.of(zona));
          System.out.println(cron + " @ " + zona);
          for (int i = 0; i < n; i++) {
              t = CronExpression.parse(cron).next(t);
              System.out.println("  " + t.toLocalDateTime() + "  = " + t.toInstant());
          }
      }

      public static void main(String[] args) {
          cetak("0 0 2 * * *", "UTC", "2026-03-06T00:00:00Z", 1);
          cetak("0 0 2 * * *", "Asia/Jakarta", "2026-03-06T00:00:00Z", 1);
          cetak("0 30 2 * * *", "America/New_York", "2026-03-07T00:00:00Z", 3);
          try {
              CronExpression.parse("0 2 * * *");
          } catch (IllegalArgumentException e) {
              System.out.println("lima field: ditolak");
          }
      }
  }
  EOF
  java -cp "$(cat cp.txt)" latihan/Cron.java
  rm latihan/Cron.java && rmdir latihan
  ```
- **Hasil diharapkan:** UTC: `2026-03-06T02:00`. Jakarta: lokal `2026-03-07T02:00`, sama dengan
  `2026-03-06T19:00:00Z`. New York: `03-07T02:30`, lalu `03-09T02:30`, lalu `03-10T02:30`. Tanggal 8
  **dilewati**: jam 02.30 tidak ada hari itu. Baris terakhir `lima field: ditolak`.
- **Gerbang 2:** Minta mentee menulis cron "tiap hari kerja jam 09.00 Jakarta" dan membuktikannya dengan
  `cetak`.
