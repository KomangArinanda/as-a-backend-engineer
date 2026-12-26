# K5. Tes parameter, kasus tepi, dan tes yang deterministik [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Bug paling sering hidup di **batas**: nol, negatif, tepat di ambang, satu
  di bawah dan satu di atasnya. `@ParameterizedTest` menjalankan satu tes dengan banyak
  data, jadi kamu menulis perilakunya sekali dan memperbanyak kasusnya. Tes yang baik
  juga **deterministik**: hasilnya sama setiap dijalankan, di mesin mana pun, kapan pun.
  Tes yang kadang lulus kadang gagal tanpa perubahan kode disebut **flaky**, dan ia
  merusak kepercayaan pada seluruh suite.
- **Mekanisme:** Sumber data: `@ValueSource` (satu nilai per kasus), `@CsvSource`
  (beberapa kolom per baris), `@MethodSource` (method statis yang mengembalikan
  `Stream<Arguments>`, dipakai bila datanya butuh objek atau perhitungan). Nama kasus
  diatur lewat `name = "..."` pada anotasi. **Kasus tepi:** untuk ambang N, uji N-1 (atau
  nilai terkecil di bawahnya), N, dan N+1. Pilih juga nol, negatif, kosong, dan null
  bila method mengaturnya. **Deterministik:** penyebab flaky yang umum ada empat. (1)
  Jam sistem (`LocalDate.now()`), (2) urutan tes atau data bersama antar tes, (3) menunggu
  dengan `Thread.sleep` pada hal yang berjalan di thread lain (balapan waktu), (4)
  data acak tanpa seed. Obatnya, berturut-turut: **inject `Clock`** (di kode produksi
  `LocalDate.now(jam)`, di tes `Clock.fixed(...)`), setiap tes menyiapkan datanya
  sendiri, sinkronisasi sungguhan (menunggu sinyal selesai, bukan tidur sekian detik; untuk hasil asinkron pakai Awaitility, praktiknya di 7-07), dan seed tetap. **Mengulang tes yang flaky sampai hijau (retry)
  bukan perbaikan.** Ia menyembunyikan bug, bukan mencabutnya.
- **Analogi:** Menguji pintu otomatis dengan berdiri tepat di batas sensornya, bukan di
  tengah ruangan. Analogi ini berhenti di sini: sensor tidak punya jam, sedangkan kode
  kita bisa dibohongi soal jam tanpa merusak apa pun.
- **Contoh konkret:** Aturan `Langganan.aktif()`: aktif sampai dan termasuk hari
  terakhir. Dengan `Clock.fixed` kamu menguji "detik terakhir di hari terakhir" dan
  "sehari sesudahnya" kapan pun kamu menjalankan tesnya, bahkan jam 3 pagi.
- **Salah kaprah umum:** (1) "Cukup uji satu contoh di tengah rentang." Bug `>=`
  versus `>` hanya kelihatan tepat di ambang. (2) "Tes yang kadang merah itu biasa,
  jalankan ulang." Itu flaky, dan penyebabnya ada. (3) "`Thread.sleep(1000)` aman
  supaya hasilnya siap." Di mesin CI yang lebih lambat, 1 detik tidak cukup, dan
  di mesin cepat kamu membuang waktu.
- **Pendalaman:** [S] `@EnumSource`, `@NullAndEmptySource`. [B] property-based test.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aturan: diskon 10% untuk subtotal minimal 1.000.000. Tulis daftar nilai
  yang kamu uji dan kenapa tiap nilai ada. Lalu: sebuah tes memanggil `LocalDate.now()` di
  dalam kodenya dan lulus di sore hari, gagal tiap tengah malam. Jelaskan penyebab dan
  perbaikan yang benar. Satu rekan mengusulkan "ulangi tes tiga kali kalau gagal".
  Tanggapi.
- **Pertanyaan varian:** Kenapa `Clock.systemUTC()` yang disuntik ke kode produksi belum
  cukup, dan apa yang kamu suntikkan di tes?
- **Kriteria tuntas:** Nilai: 999.999,99 (satu sen di bawah), 1.000.000,00 (tepat di
  ambang), 1.000.000,01 (satu sen di atas), plus kasus yang bukan ambang (nol, nilai besar)
  bila relevan. Tiap nilai menjaga satu keputusan `>=` versus `>`. Penyebab flaky: bergantung
  jam sistem. Perbaikan: kode produksi menerima `Clock`, tes memberi `Clock.fixed`. Retry
  menutupi bug yang nyata (ada kondisi waktu yang salah) dan membuat suite tak bisa
  dipercaya. Varian: `Clock.systemUTC()` di produksi memang dipakai nyata, tetapi tes harus
  mengganti dengan `Clock.fixed` supaya waktunya tetap.
- **Jawaban keliru yang lazim:** "Atur zona waktu mesin CI." (Menyembunyikan
  ketergantungan.) "Tes jalan di jam tertentu saja." (Mengelak.) "Tambah `Thread.sleep`
  sebelum assert." (Tidak ada hubungannya dengan jam.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Aturan `Langganan`: aktif sampai dan termasuk
  31 Desember. Empat waktu diuji (detik terakhir 30 Desember, tepat tengah malam 31 Desember,
  akhir hari 31 Desember, tepat tengah malam 1 Januari). Mana yang aktif, mana tidak?
- **Perintah:**
  ```
  cat > src/main/java/lab/idp/latihan/Langganan.java <<'EOF'
  package lab.idp.latihan;

  import java.time.Clock;
  import java.time.LocalDate;

  public class Langganan {

      private final LocalDate akhir;
      private final Clock jam;

      public Langganan(LocalDate akhir, Clock jam) {
          this.akhir = akhir;
          this.jam = jam;
      }

      /** Aktif sampai dan termasuk hari terakhir. */
      public boolean aktif() {
          return !LocalDate.now(jam).isAfter(akhir);
      }
  }
  EOF
  ```
  ```
  cat > src/test/java/lab/idp/latihan/K5Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.assertj.core.api.Assertions.assertThatThrownBy;

  import java.math.BigDecimal;
  import java.time.Clock;
  import java.time.Instant;
  import java.time.LocalDate;
  import java.time.ZoneOffset;
  import java.util.stream.Stream;
  import lab.idp.toko.HitungOrder.Item;
  import org.junit.jupiter.params.ParameterizedTest;
  import org.junit.jupiter.params.provider.Arguments;
  import org.junit.jupiter.params.provider.MethodSource;
  import org.junit.jupiter.params.provider.ValueSource;

  class K5Test {

      private static Clock jamTetap(String waktu) {
          return Clock.fixed(Instant.parse(waktu), ZoneOffset.UTC);
      }

      static Stream<Arguments> batas() {
          return Stream.of(
                  Arguments.of("2026-12-30T23:59:59Z", true),
                  Arguments.of("2026-12-31T00:00:00Z", true),
                  Arguments.of("2026-12-31T23:59:59Z", true),
                  Arguments.of("2027-01-01T00:00:00Z", false));
      }

      @ParameterizedTest(name = "pada {0} aktif = {1}")
      @MethodSource("batas")
      void batasLangganan(String sekarang, boolean diharapkan) {
          var langganan = new Langganan(LocalDate.of(2026, 12, 31), jamTetap(sekarang));

          assertThat(langganan.aktif()).isEqualTo(diharapkan);
      }

      @ParameterizedTest
      @ValueSource(ints = {0, -1, -100})
      void jumlahBukanPositifDitolak(int jumlah) {
          assertThatThrownBy(() -> new Item("SKU", new BigDecimal("1.00"), jumlah))
                  .isInstanceOf(IllegalArgumentException.class)
                  .hasMessage("jumlah harus lebih dari nol");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K5Test 2>&1 | grep -E "Tests run:|BUILD"
  grep -o 'testcase name="[^"]*"' target/surefire-reports/TEST-lab.idp.latihan.K5Test.xml
  ```
- **Hasil diharapkan:** `Tests run: 7, Failures: 0` dan `BUILD SUCCESS`. Daftar kasus: empat
  `batasLangganan(String, boolean)[1]` sampai `[4]` dan tiga `jumlahBukanPositifDitolak(int)[1]`
  sampai `[3]` (urutan tampilnya bisa berbeda). Aktif: tiga waktu pertama. Tidak aktif: waktu
  keempat. Hasil ini sama kapan pun kamu menjalankannya, karena tidak ada jam sistem di
  dalamnya.
- **Gerbang 2:** Kalau mentee heran kenapa 31 Desember 23:59:59 masih aktif: aturan
  `!isAfter` membandingkan **tanggal**, bukan waktu. Minta ia mengubah `isAfter` jadi
  `isBefore` secara sementara dan melihat kasus mana yang gagal, lalu mengembalikannya.
