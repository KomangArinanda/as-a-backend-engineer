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
  (3) "Tes hijau artinya ada tes yang jalan." Kalau `Tests run: 0`, tidak ada yang
  dijalankan, dan Maven tetap bisa melaporkan sukses.
- **Pendalaman:** [S] `@Disabled`, `@Tag`, `@TempDir`. [B] `@TestInstance(PER_CLASS)`
  dan kenapa jarang perlu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu menulis dua tes. `tesA` mengisi list `data` (field kelas) dengan
  tiga item. `tesB` menegaskan `data` berisi tiga item, dan lulus di laptopnya. Di CI
  `tesB` kadang gagal. Kenapa lulus di laptopnya, dan kenapa itu pertanda salah desain?
  Lalu: kamu menjalankan `./mvnw test -Dtest='X#salah'` dan hasilnya `Tests run: 0`.
  Apa dua kemungkinan penyebabnya?
- **Pertanyaan varian:** Apa bedanya failure dan error di laporan, dan mana yang lebih
  mungkin berarti kode tesnya sendiri yang rusak?
- **Kriteria tuntas:** Field instance dibuat ulang per tes, jadi `tesB` tidak mungkin
  melihat isi dari `tesA` kecuali field-nya `static`. Kalau lulus, itu kebetulan urutan
  (A sebelum B) dan field `static`. Urutan tidak dijamin, jadi tes saling bergantung itu
  rapuh. Tiap tes menyiapkan datanya sendiri (`@BeforeEach` atau di dalam tes). `Tests
  run: 0`: nama kelas atau metode salah, atau method ada di `@Nested` (butuh nama kelas
  dalam). Varian: failure assert tidak terpenuhi, error exception tak terduga (mis.
  NPE, sering menandakan tes atau kode tidak siap).
- **Jawaban keliru yang lazim:** "Pakai `@TestMethodOrder` supaya A selalu duluan."
  (Menyembunyikan ketergantungan, bukan memperbaikinya.)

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
