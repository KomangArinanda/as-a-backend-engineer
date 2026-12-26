# K5. Membaca kegagalan startup dan memperbaikinya dengan benar [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Container memeriksa semua sambungan **saat start**, bukan saat request
  pertama. Kalau satu saja tidak bisa dipenuhi, aplikasi tidak jalan. Itu **fail-fast**
  dan itu kabar baik: bug sambungan ketahuan di rilis, bukan di tengah malam. Start berhenti
  pada kegagalan yang ditemuinya, jadi sambungan sesudahnya belum tentu sudah diperiksa. Boot
  membungkus error itu dalam laporan `APPLICATION FAILED TO START` dengan dua
  bagian: **Description** (apa yang rusak, sebut bean dan parameter mana) dan
  **Action** (saran perbaikan). Tiga pesan paling umum, dan satu penyebab tiap pesan:
  1. **"required a bean of type ... that could not be found"**
     (`NoSuchBeanDefinitionException`): tidak ada bean bertipe itu. Biasanya lupa
     stereotype, kelasnya di luar package scan (K2), atau library-nya tidak ada.
  2. **"required a single bean, but N were found"** (`NoUniqueBeanDefinitionException`):
     ada beberapa kandidat. Pilih lewat `@Primary`, `@Qualifier`, atau minta `Map`/`List`.
  3. **"form a cycle"**: A butuh B, B butuh A. Container tidak bisa membuat salah satunya
     lebih dulu.
- **Mekanisme:** Cara membaca: (a) cari `APPLICATION FAILED TO START`, (b) baca
  **Description** sampai selesai, sebut nama kelas dan parameter, (c) baru lihat **Action**
  sebagai petunjuk (ia menebak penyebab umum, bukan selalu penyebabmu), (d) kalau
  tidak ada laporan rapi dan yang muncul tumpukan trace panjang, baca dari bawah ke
  atas sampai baris `Caused by:` terakhir. Nomor di `Parameter N` dihitung dari 0.
  Contohnya `@PostConstruct` yang melempar exception: hasilnya trace panjang tanpa laporan rapi. Pada versi referensi,
  ketergantungan melingkar **dilarang secara bawaan** (properti
  `spring.main.allow-circular-references`). Perbaikan yang benar adalah **mendesain ulang**:
  cari tanggung jawab yang bocor lalu pecah (keluarkan bagian bersama ke kelas
  ketiga yang dipakai keduanya) atau balik arah (cukup satu pihak yang tahu pihak
  lain). Dua jalan pintas yang **bukan** perbaikan: `@Lazy` pada salah satu parameter (start
  berhasil, tetapi siklusnya tetap ada dan bisa meledak saat dipakai), dan menyalakan `allow-circular-references` (untuk siklus lewat
  konstruktor ia bahkan tidak cukup, hasilnya tetap gagal).
- **Analogi:** Dua orang yang masing-masing menunggu yang lain menandatangani
  dulu. Tidak ada yang bisa mulai. Perbaikannya bukan "tanda tangan palsu"
  (`@Lazy`), tetapi memisahkan siapa yang memutuskan dan siapa yang mencatat. Analogi ini
  berhenti di satu titik: di Spring, kamu tidak bisa "menunda" dependensi konstruktor
  tanpa membungkusnya dengan proxy lain.
- **Contoh konkret:** `RiwayatKirim` memanggil `LaporanKirim.format(...)`, dan
  `LaporanKirim` membaca `RiwayatKirim.semua()`. Yang dibutuhkan `RiwayatKirim` dari
  `LaporanKirim` cuma fungsi format yang tidak memakai status siapa pun. Pindahkan
  `format` ke `RiwayatKirim` atau kelas ketiga, dan panah ketergantungan tinggal satu arah.
- **Salah kaprah umum:** (1) "Siklus itu bug Spring." Ia sinyal desain. (2) "Tambah
  `@Lazy`, beres." Ia menyembunyikan gejala. (3) "Action selalu benar." Itu saran
  umum. Untuk siklus, saran terakhirnya (`allow-circular-references`) justru
  yang tidak boleh kamu ikuti. (4) "Error startup artinya kodeku rusak." Kadang
  hanya satu anotasi yang hilang.
- **Pendalaman:** [S] `FailureAnalyzer` (kelas Boot yang menulis laporan itu).
  [B] Setter injection dan kenapa siklus lewat setter "jalan" (dan kenapa itu jebakan).

## Studi kasus (dipakai di halaman materi)
`PenulisEkspor` memeriksa folder `ekspor` di `@PostConstruct`, dan `LayananLaporan` memintanya. Di server
baru folder itu tidak ada: tidak ada blok `APPLICATION FAILED TO START`, hanya trace panjang. Baris pertama
menyebut `layananLaporan`, `Caused by` terakhir `IllegalStateException: folder ekspor tidak ada`.
Perbaikan: siapkan folder sebagai bagian deploy. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi gagal start karena bean tidak ditemukan di kelas A. Kamu memperbaikinya, menjalankan lagi, dan
  sekarang muncul `required a single bean, but 2 were found` di kelas B. Rekan bilang perbaikanmu pasti
  merusak B. Benarkah? Bagaimana kamu memastikannya?
- **Pertanyaan varian:** Description menunjukkan siklus tiga bean, `a` ke `b` ke `c` kembali ke `a`. Rekan memberi `@Primary`
  pada `b`. Apakah membantu, dan apa langkah pertamamu untuk memperbaikinya?
- **Kriteria tuntas:** Belum tentu. Container berhenti di kegagalan pertama, jadi masalah B bisa sudah ada tetapi belum
  sempat diperiksa. Tetapi kalau perbaikan A menambah bean setipe dengan yang diminta B, memang itu
  penyebabnya. Bukti: bandingkan daftar kandidat di Description dengan perubahanmu. Varian: tidak,
  `@Primary` memilih antar kandidat setipe, tidak memutus panah. Langkah pertama: tulis apa yang dipakai
  tiap bean dari bean berikutnya, lalu pindahkan atau balik panah yang paling lemah.
- **Jawaban keliru yang lazim:** "Ya, sebelum perbaikan B jalan." (B belum tentu pernah diperiksa.) "Nyalakan
  `allow-circular-references`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk tiap dari tiga skenario (`hilang`, `kembar`,
  `melingkar`): apa yang tertulis di Description, dan apa kode keluar prosesnya?
  Kalau `allow-circular-references` dinyalakan untuk `melingkar`, apakah start berhasil?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/latihan/k5
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k5/K5.java <<'EOF'
  package lab.idp.latihan.k5;

  import org.springframework.boot.Banner;
  import org.springframework.boot.WebApplicationType;
  import org.springframework.boot.builder.SpringApplicationBuilder;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;

  public class K5 {

      public static void main(String[] args) {
          Class<?> konfig = switch (args[0]) {
              case "hilang" -> Hilang.class;
              case "kembar" -> Kembar.class;
              case "melingkar" -> Melingkar.class;
              default -> throw new IllegalArgumentException("pilih: hilang | kembar | melingkar");
          };
          new SpringApplicationBuilder(konfig)
              .web(WebApplicationType.NONE)
              .bannerMode(Banner.Mode.OFF)
              .logStartupInfo(false)
              .run()
              .close();
          System.out.println("START BERHASIL");
      }
  }

  interface Pengirim { }
  class Email implements Pengirim { }
  class Sms implements Pengirim { }

  class Layanan {
      Layanan(Pengirim pengirim) { }
  }

  @Configuration
  class Hilang {
      @Bean Layanan layanan(Pengirim pengirim) { return new Layanan(pengirim); }
  }

  @Configuration
  class Kembar {
      @Bean Email email() { return new Email(); }
      @Bean Sms sms() { return new Sms(); }
      @Bean Layanan layanan(Pengirim pengirim) { return new Layanan(pengirim); }
  }

  class A { A(B b) { } }
  class B { B(A a) { } }

  @Configuration
  class Melingkar {
      @Bean A a(B b) { return new A(b); }
      @Bean B b(A a) { return new B(a); }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k5.K5 hilang > k5.log 2>&1; echo "kode keluar: $?"
  sed -n '/^Description:/,$p' k5.log
  jl lab.idp.latihan.k5.K5 kembar 2>&1 | sed -n '/^Description:/,$p'
  jl lab.idp.latihan.k5.K5 melingkar 2>&1 | sed -n '/^Description:/,$p'
  java -Dspring.main.allow-circular-references=true -cp "target/classes:$(cat cp.txt)" lab.idp.latihan.k5.K5 melingkar 2>&1 | grep 'Despite'
  ```
- **Hasil diharapkan:**
  ```
  Description:

  Parameter 0 of method layanan in lab.idp.latihan.k5.Hilang required a bean of type 'lab.idp.latihan.k5.Pengirim' that could not be found.


  Action:

  Consider defining a bean of type 'lab.idp.latihan.k5.Pengirim' in your configuration.
  ```
  Skenario `kembar` memuat `required a single bean, but 2 were found`, dengan dua
  baris `- email: defined by method ...` dan `- sms: ...`. Skenario `melingkar` memuat
  kotak `┌─────┐` yang menunjuk `a` dan `b`, dan kata `prohibited by default`. Perintah `echo` mencetak `kode keluar: 1`. Perintah terakhir (dengan `allow-circular-references`) **tetap gagal** dan
  mencetak `Despite circular references being allowed, the dependency cycle between beans
  could not be broken`. Itu bukti bahwa menyalakan properti itu bukan jalan keluar.
- **Gerbang 2:** Kalau mentee mengira properti menyelesaikan siklus: minta ia membaca
  baris `Description` lagi. Kalau ia kebingungan dengan tanda `┌─────┐`: tiap baris di
  dalamnya adalah satu bean, panah menunjukkan siapa butuh siapa.
