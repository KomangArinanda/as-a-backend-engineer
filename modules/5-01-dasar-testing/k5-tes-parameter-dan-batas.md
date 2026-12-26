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

## Studi kasus (dipakai di halaman materi)
Aturan "berat dibulatkan ke atas per kg" ditulis `gram / 1000 + 1`. Tes 500 dan 1500 gram
hijau. Tes parameter di sekitar batas gagal pada 1000 dan 2000. Perbaikan `(gram + 999) / 1000`. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** (1) Aturan: voucher hanya untuk umur 17 sampai 25, termasuk keduanya. Tulis nilai yang kamu
  uji dan alasannya. (2) Sebuah tes membuat 100 kode voucher dengan `new Random()` dan sesekali gagal
  karena dua kode sama. Apa yang kamu lakukan?
- **Pertanyaan varian:** Server berjalan di UTC, promo berlaku menurut tanggal Jakarta. Kode sudah menerima
  `Clock`, dan aplikasi menyuntikkan `Clock.systemUTC()`. Pukul 06.00 WIB tanggal 1, tanggal berapa
  yang dibaca kode? Bagaimana kamu membuktikannya dengan tes dan memperbaikinya?
- **Kriteria tuntas:** (1) 16, 17, 25, 26: dua sisi tiap ujung; tambahan tengah atau null bila diatur.
  (2) Beri generator seed atau sumber acak dari luar supaya kegagalan bisa diulang, lalu perbaiki
  keunikannya di kode (kode ganda adalah bug nyata). Memilih seed yang kebetulan lolos atau retry
  menyembunyikan bug. Varian: 06.00 WIB = 23.00 UTC hari sebelumnya, jadi terbaca tanggal terakhir
  bulan lalu. Tes: `Clock.fixed` pada instant 23.00Z dengan zona `Asia/Jakarta` yang diharapkan,
  dibandingkan perilaku dengan zona UTC. Perbaikan: aplikasi menyuntikkan
  `Clock.system(ZoneId.of("Asia/Jakarta"))` (atau kode memilih zona itu secara eksplisit).
- **Jawaban keliru yang lazim:** "Cukup 20 dan 30." "Pakai seed yang tidak pernah bentrok." "Ubah zona waktu server."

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
