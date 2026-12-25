# K3. AssertJ: assert yang terbaca dan pesan gagal yang berguna [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **AssertJ** adalah library assert yang ditulis berantai dan terbaca seperti
  kalimat: `assertThat(hasil).isEqualTo(...)`. Pesan gagalnya sudah memuat nilai yang
  diharapkan dan yang didapat, jadi kamu tidak perlu menulis pesan sendiri. Di
  JUnit sendiri ada `Assertions.assertEquals`, tetapi AssertJ lebih kaya (koleksi,
  string, tanggal, exception) dan pesannya lebih jelas. Modul ini memakai AssertJ untuk
  semua assert. JUnit hanya untuk menjalankan tes.
- **Mekanisme:** `assertThat(nilaiAktual)` mengembalikan objek assert sesuai tipenya,
  lalu kamu merangkai kondisi. Beberapa yang sering dipakai: `isEqualTo`, `isTrue`,
  `isNull`, `hasSize(3)`, `contains("sms")`, `containsExactly(...)`, `startsWith`.
  Untuk `BigDecimal` pakai **`isEqualByComparingTo("10.00")`**, karena `isEqualTo`
  memakai `equals` yang membedakan `10.0` dari `10.00` (skala berbeda). Untuk exception
  pakai `assertThatThrownBy(() -> kode).isInstanceOf(...).hasMessage(...)`. Satu
  jebakan: `assertThat(x);` **tanpa** kondisi di belakangnya tidak memeriksa apa pun dan
  tidak gagal. Selalu pastikan ada pemanggilan kondisi setelahnya.
- **Analogi:** Formulir pemeriksaan dengan kolom "diharapkan" dan "ditemukan" yang diisi
  otomatis kalau ada yang tidak cocok. Analogi ini berhenti di sini: formulir tidak
  melarangmu mengosongkan kolom, sedangkan assert tanpa kondisi dibiarkan lolos oleh compiler.
- **Contoh konkret:** `assertThat(List.of("email","sms")).contains("wa")` gagal dengan
  pesan `Expecting ... to contain: ["wa"] but could not find the following element(s)`.
  Versi JUnit, `assertTrue(list.contains("wa"))`, hanya berkata `expected: <true> but
  was: <false>`. Kamu tidak tahu list-nya berisi apa.
- **Salah kaprah umum:** (1) "`isEqualTo` untuk `BigDecimal` cukup." Skala berbeda
  membuatnya gagal walau nilainya sama (atau, sebaliknya, kamu terpaksa menulis `new
  BigDecimal` dengan skala persis). (2) "Assert tanpa pesan itu kurang jelas." Pesan
  bawaan AssertJ biasanya lebih jelas dari tulisan tangan. (3) "`assertThat(x)` sudah
  memeriksa." Belum, ia butuh kondisi.
- **Pendalaman:** [S] `usingRecursiveComparison`, `extracting`, `SoftAssertions`. [B]
  assert kustom.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes ini lulus: `assertThat(hitung.total(order));` (tidak ada yang
  setelahnya). Apa yang dibuktikan tes itu? Lalu: `assertThat(total).isEqualTo(new
  BigDecimal("200000.00"))` gagal dengan `expected: 200000.00 but was: 200000.0`. Apa
  penyebabnya, dan assert apa yang kamu pakai untuk uang?
- **Pertanyaan varian:** Kenapa `assertThat(daftar).isNotEmpty()` itu assert yang lemah
  untuk menguji method yang seharusnya mengembalikan tiga item?
- **Kriteria tuntas:** Tidak membuktikan apa pun: tanpa kondisi tidak ada pemeriksaan,
  tes bisa lulus walau method salah. `isEqualTo` memakai `equals` dan `BigDecimal`
  membedakan skala (`200000.0` dan `200000.00` tidak `equals`). Pakai
  `isEqualByComparingTo`, dan pastikan skala hasil memang diatur di kode produksi
  (bukan disembunyikan oleh assert). Varian: `isNotEmpty` terpenuhi oleh satu atau seratus
  item, jadi lolos untuk hasil yang salah. Gunakan `hasSize(3)` atau `containsExactly`.
- **Jawaban keliru yang lazim:** "Ubah ke `assertEquals` supaya gagalnya hilang."
  (Memindahkan masalah.) "Bandingkan lewat `toString`." (Rapuh.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga tes dalam satu kelas sengaja dikunci
  supaya hanya jalan kalau kamu minta (`-Dgagal=ya`). Pesan gagal mana yang paling
  membantumu menemukan masalah, dan mana yang hampir tidak berguna?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K3Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.assertj.core.api.Assertions.assertThatThrownBy;

  import java.math.BigDecimal;
  import java.util.List;
  import org.junit.jupiter.api.Assertions;
  import org.junit.jupiter.api.Test;
  import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

  class K3Test {

      @Test
      void assertAjLulus() {
          assertThat(new BigDecimal("10.0")).isEqualByComparingTo("10.00");
          assertThat(List.of("email", "sms", "wa")).hasSize(3).contains("sms").doesNotContain("fax");
          assertThatThrownBy(() -> Integer.parseInt("abc"))
                  .isInstanceOf(NumberFormatException.class)
                  .hasMessageContaining("abc");
      }

      @Test
      @EnabledIfSystemProperty(named = "gagal", matches = "ya")
      void gagalJunit() {
          Assertions.assertTrue(List.of("email", "sms").contains("wa"));
      }

      @Test
      @EnabledIfSystemProperty(named = "gagal", matches = "ya")
      void gagalAssertJ() {
          assertThat(List.of("email", "sms")).contains("wa");
      }

      @Test
      @EnabledIfSystemProperty(named = "gagal", matches = "ya")
      void gagalAngka() {
          assertThat(new BigDecimal("10.0")).isEqualTo(new BigDecimal("10.00"));
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K3Test 2>&1 | grep -E "Tests run:|BUILD"
  ./mvnw test -Dtest=K3Test -Dgagal=ya 2>&1 | sed -n '/Failures: $/,/Tests run:/p'
  ```
- **Hasil diharapkan:** Perintah pertama: `Tests run: 4 ... Skipped: 3` dan `BUILD
  SUCCESS` (tiga tes gagal dilewati). Perintah kedua memuat tiga kegagalan: `gagalAngka`
  (`expected: 10.00` dan `but was: 10.0`), `gagalAssertJ` (`Expecting List... to contain:
  ["wa"]` dan `could not find the following element(s)`), dan `gagalJunit`
  (`expected: <true> but was: <false>`). Nama tipe list di pesan (mis. `List12`) bisa
  sedikit berbeda. Urutan ketiganya juga bisa berbeda.
- **Gerbang 2:** Kalau mentee heran kenapa `gagalAngka` gagal padahal nilainya "sama":
  `10.0` dan `10.00` berbeda skala, dan `equals` pada `BigDecimal` memeriksa skala.
  Minta ia mengganti ke `isEqualByComparingTo` dan membuktikan tes lulus.
