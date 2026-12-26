# K5. Logging dasar lewat konfigurasi [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Log adalah cara aplikasi bercerita ke operator. Sama seperti konfigurasi
  lain, **level dan pola log diatur dari luar kode**, jadi di produksi kamu bisa menyalakan
  `DEBUG` untuk satu package tanpa rilis ulang. Di kode, pakai **SLF4J**
  (`LoggerFactory.getLogger(...)`), jangan `System.out.println`. Boot memasang Logback
  sebagai implementasinya.
- **Mekanisme:** Level dari yang paling bising: `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR`.
  Logger berlevel `INFO` mencetak `INFO` ke atas. Atur per package:
  `logging.level.lab.idp.gerbang=DEBUG`, atau untuk semua: `logging.level.root=WARN`.
  Lewat env var: `LOGGING_LEVEL_LAB_IDP_LATIHAN_K5=TRACE`. Pola:
  `logging.pattern.console`. Pakai **placeholder** `log.info("pesanan {} diterima", id)`,
  bukan penyambungan teks: teks hanya dirakit kalau levelnya aktif (argumennya tetap dihitung,
  jadi bungkus hitungan berat dengan `log.isDebugEnabled()`). Pilih level dengan
  tujuan: `ERROR` untuk yang butuh tindakan manusia, `WARN` untuk anomali yang tertangani,
  `INFO` untuk peristiwa bisnis penting (satu baris per peristiwa, bukan per iterasi),
  `DEBUG` untuk bahan diagnosis. Argumen terakhir berupa `Throwable` mencetak stack trace.
  **Jangan mencetak secret** (K4), dan jangan mencetak seluruh objek yang belum kamu periksa
  `toString()`-nya.
- **Analogi:** Volume radio per ruangan: ruang `lab.idp.gerbang` kamu keraskan sementara,
  ruang lain tetap pelan. Analogi ini berhenti di satu titik: menyalakan `DEBUG` di
  jalur panas memperlambat aplikasi dan membengkakkan disk.
- **Contoh konkret:** Di produksi pembayaran gagal sesekali. Kamu menyalakan
  `LOGGING_LEVEL_LAB_IDP_GERBANG=DEBUG`, merestart, membaca pola kegagalan, lalu
  mengembalikannya. Kode tidak berubah.
- **Salah kaprah umum:** (1) "Log `DEBUG` sebaiknya selalu menyala supaya aman." Biaya
  I/O dan risiko membocorkan data. (2) "`log.info("x " + obj)` sama saja." Teksnya
  dirakit walau levelnya mati. (3) "Cukup `e.printStackTrace()`." Ia melewati level, pola,
  dan tujuan log.
- **Pendalaman:** [B] Log berformat JSON dan MDC (`traceId`) menunggu Track 6.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Setelan: `logging.level.root=WARN`, `logging.level.lab.idp=INFO`,
  `logging.level.lab.idp.ekspor.Pengunggah=DEBUG`. Level apa saja yang tercetak dari
  `lab.idp.ekspor.Pengunggah`, dari `lab.idp.ekspor.Penyusun`, dan dari sebuah library di
  `org.contoh`? Kenapa?
- **Pertanyaan varian:** Unggah berkas dicoba tiga kali. Kasus A: gagal sekali lalu berhasil. Kasus B: tiga kali
  gagal dan berkas tidak terkirim. Level apa untuk tiap peristiwa, dan apa isi barisnya?
- **Kriteria tuntas:** `Pengunggah`: DEBUG ke atas (setelan paling spesifik). `Penyusun`: INFO ke atas (diwarisi
  dari `lab.idp`). Library: WARN ke atas (dari `root`). Varian: A cukup `WARN` (sudah
  tertangani). B `ERROR` sesudah percobaan terakhir (butuh tindakan), dengan pengenal berkas
  dan exception sebagai argumen terakhir.
- **Jawaban keliru yang lazim:** "`root=WARN` membungkam semua package." "Setiap percobaan yang gagal harus `ERROR`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan level bawaan, baris mana dari lima yang
  tercetak? Apa yang berubah dengan `logging.level.lab.idp.latihan=DEBUG`, dengan variabel
  lingkungan `TRACE`, dan dengan `logging.level.root=WARN`?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/latihan/k5
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k5/K5.java <<'EOF'
  package lab.idp.latihan.k5;

  import org.slf4j.Logger;
  import org.slf4j.LoggerFactory;
  import org.springframework.boot.Banner;
  import org.springframework.boot.WebApplicationType;
  import org.springframework.boot.builder.SpringApplicationBuilder;

  public class K5 {

      private static final Logger log = LoggerFactory.getLogger(K5.class);

      public static void main(String[] args) {
          new SpringApplicationBuilder(K5.class)
              .web(WebApplicationType.NONE)
              .bannerMode(Banner.Mode.OFF)
              .logStartupInfo(false)
              .run(args)
              .close();
          String pelanggan = "ayu";
          log.trace("TRACE rinci: langkah kecil untuk {}", pelanggan);
          log.debug("DEBUG: memproses pesanan {} dengan {} item", 42, 3);
          log.info("INFO: pesanan {} diterima", 42);
          log.warn("WARN: stok {} menipis, sisa {}", "SKU-9", 2);
          log.error("ERROR: pembayaran {} gagal", 42, new IllegalStateException("gateway timeout"));
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  sat() { awk '{ i = index($0, " : "); if (i > 0 && $0 ~ /K5/) print $2, substr($0, i + 3) }'; }
  jl lab.idp.latihan.k5.K5 2>&1 | sat
  jl lab.idp.latihan.k5.K5 --logging.level.lab.idp.latihan=DEBUG 2>&1 | sat
  LOGGING_LEVEL_LAB_IDP_LATIHAN_K5=TRACE jl lab.idp.latihan.k5.K5 2>&1 | sat
  jl lab.idp.latihan.k5.K5 --logging.level.root=WARN 2>&1 | sat
  jl lab.idp.latihan.k5.K5 --logging.pattern.console='%d{HH:mm:ss} %-5level %logger{15} - %msg%n' 2>&1 | grep -E 'INFO:|WARN:'
  ```
  Fungsi `sat` hanya memotong awalan waktu dan PID supaya keluarannya pendek.
- **Hasil diharapkan:** Berurutan, satu kelompok per perintah (baris `==` hanya penanda di catatan ini):
  ```
  == bawaan
  INFO INFO: pesanan 42 diterima
  WARN WARN: stok SKU-9 menipis, sisa 2
  ERROR ERROR: pembayaran 42 gagal
  == debug untuk paket latihan
  DEBUG DEBUG: memproses pesanan 42 dengan 3 item
  INFO INFO: pesanan 42 diterima
  WARN WARN: stok SKU-9 menipis, sisa 2
  ERROR ERROR: pembayaran 42 gagal
  == trace lewat env
  TRACE TRACE rinci: langkah kecil untuk ayu
  DEBUG DEBUG: memproses pesanan 42 dengan 3 item
  INFO INFO: pesanan 42 diterima
  WARN WARN: stok SKU-9 menipis, sisa 2
  ERROR ERROR: pembayaran 42 gagal
  == root WARN
  WARN WARN: stok SKU-9 menipis, sisa 2
  ERROR ERROR: pembayaran 42 gagal
  ```
  Pola kustom: `<jam> INFO  l.i.l.k5.K5 - INFO: pesanan 42 diterima` (jamnya berbeda di
  mesinmu), lalu baris `WARN`. Baris `ERROR` dengan `Throwable` diikuti stack trace
  `java.lang.IllegalStateException: gateway timeout`.
- **Gerbang 2:** Kalau mentee heran baris `DEBUG` tidak muncul: tanya "level logger `K5`
  yang berlaku apa, dan dari properti mana ia diwarisi?"
