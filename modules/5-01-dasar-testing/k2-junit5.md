# K2. JUnit 5: siklus tes, menjalankan lewat Maven, dan membaca laporan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** JUnit 5 (nama modulnya **Jupiter**) menemukan method berlabel `@Test` di
  `src/test/java` lalu menjalankannya. Satu method satu tes. Tes dianggap **lulus**
  kalau method selesai tanpa melempar exception, dan **gagal** kalau melempar
  (assert yang salah melempar `AssertionFailedError`). Itu saja. Semua yang lain
  (assert, struktur) dibangun di atas aturan itu.
- **Mekanisme:** JUnit membuat **instance baru dari kelas tes untuk setiap method**,
  jadi field instance tidak terbawa antar tes. Urutannya: `@BeforeAll` (static, sekali),
  lalu untuk tiap tes: instance baru, `@BeforeEach`, tes, `@AfterEach`; terakhir
  `@AfterAll`. **Urutan antar tes tidak dijamin.** Jangan menulis tes yang bergantung
  pada tes lain. `@Nested` mengelompokkan tes dalam kelas dalam (inner class), dan
  `@DisplayName` memberi nama yang terbaca. Lewat Maven: `./mvnw test` menjalankan
  semuanya, `-Dtest=NamaKelas` satu kelas, `-Dtest='Kelas#metode'` satu method. Method
  di dalam `@Nested` butuh nama kelas dalamnya: `-Dtest='Kelas$Dalam#metode'`. Surefire
  menulis laporan ke `target/surefire-reports/` (teks dan XML). Ringkasan di konsol
  menyebut jumlah tes, gagal, error, dan dilewati. **Failure** artinya assert salah,
  **error** artinya exception tak terduga.
- **Analogi:** Daftar periksa mekanik. Tiap butir diperiksa dari kondisi bersih dan
  dicentang lulus atau gagal. Analogi ini berhenti di satu hal: mekanik bisa memeriksa
  mur mana saja dulu, dan di JUnit urutan itu memang bebas, bukan kelalaian.
- **Contoh konkret:** `K2Test` mencetak "BeforeEach (instance N)". Kamu akan melihat N
  naik di tiap tes: field `private int x` yang diubah di tes `a` tidak terlihat oleh
  tes `b`.
- **Salah kaprah umum:** (1) "Tes jalan berurutan dari atas ke bawah." Tidak dijamin
  (dan kebetulan urutannya sama di mesinmu bukan jaminan). (2) "Field di kelas tes
  dipakai bersama." Satu instance baru per method. Yang dipakai bersama hanya `static`.
  (3) "Build sukses artinya tesku jalan." Salah ketik nama **method** di `-Dtest` memberi
  `Tests run: 0` dan tetap sukses (salah nama **kelas** gagal: `No tests matching pattern`). Tanpa
  `-Dtest`, kelas yang namanya tidak cocok pola surefire (`*Test`, `*Tests`, `Test*`, `*TestCase`)
  tidak dijalankan tanpa peringatan.
- **Pendalaman:** [S] `@Disabled`, `@Tag`, `@TempDir`. [B] `@TestInstance(PER_CLASS)`
  dan kenapa jarang perlu.

## Studi kasus (dipakai di halaman materi)
Kelas tes bernama `StokCek` berisi assert yang pasti gagal, tetapi `./mvnw test` mencetak
`BUILD SUCCESS` tanpa ringkasan `Tests run`: nama tidak cocok pola surefire. `-Dtest=StokCek`
menjalankannya dan gagal. Ganti nama jadi `StokTest`. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu kelas berisi lima `@Test`. `@BeforeEach`-nya melempar `IllegalStateException`. Berapa
  yang tercatat di `Tests run`, `Failures`, dan `Errors`? Apakah badan tes dan `@AfterEach` jalan?
- **Pertanyaan varian:** Tes `x` gagal karena berkas yang dibacanya tidak ada. Tes `y` gagal karena angka yang
  dibandingkan salah. Mana failure, mana error? Rekanmu menempel `@Disabled` pada keduanya: apa yang
  berubah di ringkasan dan di status build?
- **Kriteria tuntas:** `Tests run: 5, Failures: 0, Errors: 5`. Badan tes tidak jalan; `@AfterEach` tetap jalan
  lima kali. Sebabnya satu (persiapan), walau lima tes merah. Varian: `x` error (exception tak
  terduga), `y` failure (assert). Dengan `@Disabled` keduanya masuk `Skipped`, build bisa hijau,
  tetapi tidak ada yang diperbaiki atau dibuktikan.
- **Jawaban keliru yang lazim:** "Hanya satu error karena sebabnya satu." "`@Disabled` membereskan tes yang merah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `K2Test` punya tiga tes `a`, `b`, `c`. Berapa
  kali `BeforeAll` tercetak dan berapa kali `BeforeEach`? Angka berapa yang muncul di
  "instance"? Apa yang tercetak kalau hanya `b` yang dijalankan?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K2Test.java <<'EOF'
  package lab.idp.latihan;

  import org.junit.jupiter.api.AfterEach;
  import org.junit.jupiter.api.BeforeAll;
  import org.junit.jupiter.api.BeforeEach;
  import org.junit.jupiter.api.Test;

  class K2Test {

      private static int instanceKe = 0;
      private final int saya = ++instanceKe;

      @BeforeAll
      static void sekali() {
          System.out.println("BeforeAll");
      }

      @BeforeEach
      void sebelum() {
          System.out.println("  BeforeEach (instance " + saya + ")");
      }

      @AfterEach
      void sesudah() {
          System.out.println("  AfterEach  (instance " + saya + ")");
      }

      @Test
      void a() {
          System.out.println("    tes a");
      }

      @Test
      void b() {
          System.out.println("    tes b");
      }

      @Test
      void c() {
          System.out.println("    tes c");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K2Test 2>&1 | grep -vE "^\[(INFO|WARNING)\]|^$"
  ./mvnw test -Dtest='K2Test#b' 2>&1 | grep -E "BeforeAll|tes |Tests run:"
  ls target/surefire-reports | grep K2Test
  ```
- **Hasil diharapkan:** Perintah pertama: satu `BeforeAll`, lalu tiga kali blok
  `BeforeEach (instance N)`, `tes ?`, `AfterEach (instance N)` dengan N = 1, 2, 3.
  Urutan huruf tes (`a`, `b`, `c`) di mesinmu bisa berbeda dan itu normal. Perintah
  kedua: `BeforeAll` sekali, lalu hanya `tes b`, dan `Tests run: 1`. Perintah ketiga:
  dua berkas `K2Test` (`.txt` dan `.xml`) di laporan surefire.
- **Gerbang 2:** Kalau mentee memprediksi satu instance untuk semua tes: itu
  perilaku JUnit 4 dan banyak framework lain. Di Jupiter default-nya per method. Minta
  ia menjelaskan akibatnya untuk field yang diubah antar tes. Tambahan: coba
  `./mvnw test -Dtest='K2Test#xyz'` (nama sembarang) dan lihat `Tests run: 0`.
