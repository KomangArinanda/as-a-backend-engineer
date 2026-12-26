# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-01` (dari Persiapan di `index.md`), package `lab.idp.notifikasi`. Ini
Lab 4.11 di draf, diperluas. Konsep 1 sampai 5 ditulis dengan konstruktor eksplisit.
`jl` dan `REPO` dari K6 harus terdefinisi (ketik ulang di terminal baru). Berkas
`KonfigurasiJson` dari K4 sudah kamu hapus.

## Hasil akhir
Aplikasi "notifikasi" yang jalan di port `58010`: `GET /kirim?kanal=...&pesan=...` memilih
pengirim lewat `Map<String, PengirimPesan>`, menolak kanal asing dengan pesan jelas, dan
log memuat `@PostConstruct` lalu `@PreDestroy`. Plus `CATATAN.md` (5 sampai 8 baris) berisi
hasil bacaanmu atas tiga kegagalan startup. Di akhir, tidak ada proses `java` milikmu
tersisa.

## Langkah
1. **Kerangka.** Dari K4 kamu sudah punya `NotifikasiApplication` dan `HaloController`
   (biarkan). Semua kelas baru di package `lab.idp.notifikasi`, **tanpa** `@Autowired`.
2. **Pengirim.** Antarmuka `PengirimPesan` dengan satu method `String kirim(String pesan)`.
   Dua implementasi, bean bernama `email` dan `sms` (`@Component("email")`, dan seterusnya).
   Keluarannya: `EMAIL terkirim: <pesan>` dan `SMS terkirim: <pesan>`.
3. **Layanan.** `@Service LayananNotifikasi` dengan konstruktor yang menerima
   `Map<String, PengirimPesan>`. Method `String kirim(String kanal, String pesan)`
   memilih pengirim dari `Map` berdasarkan kanal, tanpa `if/else` per kanal. Kanal tak
   dikenal melempar `IllegalArgumentException` dengan pesan
   `kanal tidak dikenal: '<kanal>', pilihan: <daftar kanal>`.
4. **Siklus hidup.** Satu `@Component PencatatSiklus` (logger SLF4J biasa, ingat `main`
   latihan K6 memakai Lombok, ini belum). Method `@PostConstruct` mencatat
   `SIKLUS: PostConstruct, bean siap dipakai`, method `@PreDestroy` mencatat
   `SIKLUS: PreDestroy, bean dibuang`.
5. **Konfigurasi.** Satu `@Configuration KonfigurasiWaktu` dengan satu `@Bean`
   bertipe `java.time.Clock` bernama `jam` (`Clock.systemDefaultZone()`).
6. **Controller (diberikan, bukan target belajar).** REST baru diajarkan di 4-06, jadi
   salin saja:
  ```
  cat > src/main/java/lab/idp/notifikasi/NotifikasiController.java <<'EOF'
  package lab.idp.notifikasi;

  import java.time.Clock;
  import java.time.LocalTime;
  import org.springframework.http.ResponseEntity;
  import org.springframework.web.bind.annotation.GetMapping;
  import org.springframework.web.bind.annotation.RequestParam;
  import org.springframework.web.bind.annotation.RestController;

  @RestController
  public class NotifikasiController {

      private final LayananNotifikasi layanan;
      private final Clock jam;

      public NotifikasiController(LayananNotifikasi layanan, Clock jam) {
          this.layanan = layanan;
          this.jam = jam;
      }

      @GetMapping("/kirim")
      public ResponseEntity<String> kirim(@RequestParam String kanal, @RequestParam String pesan) {
          try {
              return ResponseEntity.ok(layanan.kirim(kanal, pesan) + " (jam " + LocalTime.now(jam).withNano(0) + ")");
          } catch (IllegalArgumentException e) {
              return ResponseEntity.badRequest().body(e.getMessage());
          }
      }
  }
  EOF
  ```
7. **Jalankan dan uji.**
   ```
   ./mvnw -q -DskipTests package
   java -jar target/notifikasi-*-SNAPSHOT.jar --server.port=58010 > run.log 2>&1 &
   echo $! > run.pid
   for i in $(seq 60); do grep -qE 'Started |FAILED TO START' run.log && break; sleep 1; done
   curl -s "localhost:58010/kirim?kanal=email&pesan=halo"; echo
   curl -s "localhost:58010/kirim?kanal=sms&pesan=halo"; echo
   curl -s -w ' [%{http_code}]' "localhost:58010/kirim?kanal=wa&pesan=halo"; echo
   kill $(cat run.pid); sleep 3
   grep -iE 'SIKLUS|graceful' run.log | cut -c1-220
   ```
   Tiga `curl` harus menjawab seperti di `review.md`. Baca log: urutan `SIKLUS`,
   `graceful`, dan `PreDestroy`, lalu jawab di kepalamu kenapa `PreDestroy` belakangan.
8. **Diagnosis tiga kerusakan.** Untuk **tiap** perubahan: terapkan, `package`, jalankan
   (`java -jar ...` di latar depan, tanpa `&`), baca laporan, **perbaiki dengan benar**,
   pastikan start lagi, baru lanjut. Tulis tiap pesan dan perbaikannya di `CATATAN.md`.
   Jangan memperbaiki lewat `@Lazy`, menyalakan `allow-circular-references`, atau
   menghapus bean yang dibutuhkan.
   - **A. Hapus stereotype.** Hapus `@Service` (dan import-nya) dari `LayananNotifikasi`.
   - **B. Implementasi ketiga.** Salin dua kelas, lalu start:
     ```
     cp $REPO/modules/4-01-spring-core/aset/diagnosis/PengirimWhatsapp.java \
        $REPO/modules/4-01-spring-core/aset/diagnosis/LayananDarurat.java \
        src/main/java/lab/idp/notifikasi/
     ```
     Ingin: `LayananDarurat` mengirim lewat **SMS**. Sesudah beres, kedua kelas boleh
     tetap ada (daftar kanal di pesan error jadi memuat `whatsapp` juga).
   - **C. Dua bean saling bergantung.** Perbaikan B harus sudah selesai. Salin dua
     kelas ini, lalu start:
     ```
     cp $REPO/modules/4-01-spring-core/aset/diagnosis/LaporanKirim.java \
        $REPO/modules/4-01-spring-core/aset/diagnosis/RiwayatKirim.java \
        src/main/java/lab/idp/notifikasi/
     ```
     Ingin: `RiwayatKirim.catat(kanal, pesan)` menyimpan teks berformat dari `LaporanKirim`,
     dan `LaporanKirim.jumlah()` membaca isi `RiwayatKirim`. Desain ulang tanpa menghapus
     kedua kemampuan itu.
9. **CATATAN.md** (5 sampai 8 baris, kata sendiri): untuk A, B, C, satu atau dua baris
   tiap pesan: apa yang dikatakan Description, apa perbaikannya, dan kenapa itu benar.
10. **Lombok [S], setelah K6.** Ganti konstruktor `LayananNotifikasi` dan
    `NotifikasiController` dengan `@RequiredArgsConstructor`, dan logger `PencatatSiklus`
    dengan `@Slf4j`. Kodenya harus tetap lolos langkah 7 tanpa perubahan keluaran.
11. **Bersihkan.** Pastikan tidak ada proses `java` milikmu yang hidup dan port `58010`
    bebas (lihat `review.md`).

## Petunjuk khusus modul
- Langkah 3 macet: "Apa tipe parameter yang menjadi kunci peta? Dari mana Spring tahu
  nama `email`?" (K2.)
- Langkah 8A macet: "Parameter ke berapa, di kelas mana? Apa yang tidak ia temukan?"
- Langkah 8B macet: "Ada berapa kandidat? Siapa yang punya alasan memilih, `LayananDarurat`
  atau pengirimnya?" (`@Qualifier`.)
- Langkah 8C macet: "Apa yang sebenarnya dibutuhkan `RiwayatKirim` dari `LaporanKirim`?
  Apakah itu memakai data `LaporanKirim`?"
