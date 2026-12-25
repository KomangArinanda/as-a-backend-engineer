# K1. IoC dan Dependency Injection: siapa yang membuat dan menyambung objek [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Sebuah kelas jarang bekerja sendirian. `LayananNotifikasi` butuh
  `PengirimEmail`, yang butuh `KlienSmtp`. Kalau kelas itu sendiri yang menulis
  `new PengirimEmail(new KlienSmtp())`, ia terkunci pada satu pilihan, dan siapa pun
  yang memakainya ikut kena kalau rantai itu berubah. **Dependency Injection (DI)**
  membalik tanggung jawabnya: kelas hanya **menyatakan** apa yang ia butuhkan (lewat
  parameter), dan pihak lain **menyuntikkannya**. Pihak lain itu **container** Spring.
  Pembalikan kendali ini disebut **IoC** (Inversion of Control): bukan kodemu yang
  memanggil `new`, tetapi container yang membuat objek dan menyambungkannya.
- **Mekanisme:** Ada tiga cara menyuntik. (1) **Constructor injection**: dependensi
  jadi parameter konstruktor. Ia dianjurkan: dependensi bisa `final`, objek tidak
  pernah setengah jadi, kamu tidak bisa lupa mengisinya, dan di tes cukup memanggil
  `new` dengan tiruan. Kalau kelas punya satu konstruktor, `@Autowired` tidak perlu
  ditulis. (2) **Field injection**: `@Autowired private KlienSmtp klien;`. Singkat,
  tetapi field tidak bisa `final`, dan di luar container (mis. di tes) field itu `null`
  sampai ada yang mengisinya lewat reflection. Hasilnya `NullPointerException` yang
  baru ketahuan saat jalan. Kelas pun diam-diam bisa membengkak ke sepuluh dependensi
  tanpa terasa. (3) **Setter injection**: `@Autowired void setX(X x)`. Cocok hanya
  untuk dependensi opsional yang boleh diganti setelah objek dibuat. Container
  menyusun urutan sendiri: ia membaca konstruktor, melihat siapa butuh siapa,
  lalu membuat dari yang paling dalam (`KlienSmtp`) ke luar.
- **Analogi:** Dapur restoran. Koki tidak menanam sayur dan tidak memotong kayu
  bakar: ia menyatakan "saya butuh sayur dan api", dan manajer dapur (container)
  menyediakannya. Ganti pemasok sayur, resep koki tidak berubah. Analogi ini
  berhenti di satu titik: manajer dapur ini tidak punya hati nurani. Ia
  menyuntikkan apa yang cocok dengan tipenya, bukan yang "masuk akal".
- **Contoh konkret:** Lihat hands-on: sambungan manual tiga kelas, lalu hasil yang sama
  dengan `new` yang ditulis container. Tes yang mengganti `KlienSmtp` dengan tiruan
  cukup `new PengirimEmail(tiruan)`, tanpa Spring sama sekali (Track 5).
- **Salah kaprah umum:** (1) "DI itu fitur Spring." DI itu pola: kamu sudah melakukannya
  tiap kali mengoper dependensi lewat konstruktor, dengan atau tanpa Spring.
  (2) "`@Autowired` di field itu praktis dan sama saja." Ia menyembunyikan dependensi
  dan menggagalkan `final`. (3) "Container bekerja karena sihir." Ia membaca label
  lewat reflection (2-02 K7), lalu memanggil konstruktor.
- **Pendalaman:** [S] `@Autowired(required = false)` dan `Optional<X>` untuk
  dependensi opsional. [B] `ObjectProvider<X>`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu menulis `@Autowired private PengirimEmail pengirim;` di
  `LayananNotifikasi` karena "lebih pendek". Beri tiga alasan konkret kenapa
  konstruktor lebih baik, dan jelaskan apa yang terjadi kalau kelas itu dibuat dengan
  `new` di sebuah tes.
- **Pertanyaan varian:** `LayananNotifikasi` tadinya butuh dua dependensi dan sekarang
  tujuh. Apa yang terjadi pada konstruktor, dan kenapa itu justru berguna?
- **Kriteria tuntas:** Harus menyebut: (a) field bisa `final` dan objek tidak
  pernah setengah jadi, (b) dependensi terlihat jelas di konstruktor, tidak bisa lupa,
  (c) di tes cukup `new` dengan tiruan. Dengan `new` biasa, field `@Autowired`
  tetap `null` dan hasilnya NPE saat dipakai. Varian: konstruktor yang kepanjangan
  adalah sinyal kelas memikul terlalu banyak tanggung jawab (tanda untuk dipecah).
- **Jawaban keliru yang lazim:** "Field injection lebih cepat jalannya." (Tidak ada
  bedanya yang berarti.) "Konstruktor wajib karena Spring mengharuskan." (Tidak: field
  juga jalan, tetapi tidak aman.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Urutan pesan `dibuat: ...` saat container yang
  menyambung, apakah sama dengan sambungan manual? Siapa yang menentukan urutannya?
  Dua kali `getBean`, apakah dapat dua objek? Dan apa yang terjadi pada kelas
  dengan field `@Autowired` yang dibuat dengan `new`?
- **Perintah:** (di `~/labs/spring/4-01`, setelah Persiapan di `index.md`)
  ```
  mkdir -p src/main/java/lab/idp/latihan/k1
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k1/K1.java <<'EOF'
  package lab.idp.latihan.k1;

  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.context.annotation.AnnotationConfigApplicationContext;
  import org.springframework.context.annotation.ComponentScan;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.stereotype.Component;

  @Configuration
  @ComponentScan
  public class K1 {

      public static void main(String[] args) {
          System.out.println("--- manual: kamu yang menyambung");
          var manual = new LayananNotifikasi(new PengirimEmail(new KlienSmtp()));
          System.out.println(manual.kirim("halo"));
          System.out.println("--- container: Spring yang menyambung");
          try (var ctx = new AnnotationConfigApplicationContext(K1.class)) {
              System.out.println(ctx.getBean(LayananNotifikasi.class).kirim("halo"));
              var a = ctx.getBean(LayananNotifikasi.class);
              var b = ctx.getBean(LayananNotifikasi.class);
              System.out.println("objek sama? " + (a == b));
          }
          System.out.println("--- field injection, dibuat tanpa container");
          System.out.println(new TanpaContainer().host());
      }
  }

  @Component
  class KlienSmtp {
      KlienSmtp() { System.out.println("dibuat: KlienSmtp"); }
      String host() { return "smtp.contoh.test"; }
  }

  @Component
  class PengirimEmail {
      private final KlienSmtp klien;
      PengirimEmail(KlienSmtp klien) {
          System.out.println("dibuat: PengirimEmail");
          this.klien = klien;
      }
      String kirim(String pesan) { return "lewat " + klien.host() + ": " + pesan; }
  }

  @Component
  class LayananNotifikasi {
      private final PengirimEmail pengirim;
      LayananNotifikasi(PengirimEmail pengirim) {
          System.out.println("dibuat: LayananNotifikasi");
          this.pengirim = pengirim;
      }
      String kirim(String pesan) { return pengirim.kirim(pesan); }
  }

  class TanpaContainer {
      @Autowired
      private KlienSmtp klien;
      String host() { return klien.host(); }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k1.K1
  ```
- **Hasil diharapkan:** Bagian manual dan bagian container mencetak tiga baris
  `dibuat:` dengan **urutan yang sama**: `KlienSmtp`, `PengirimEmail`, `LayananNotifikasi`
  (dari dependensi paling dalam). Lalu `objek sama? true`. Terakhir ada
  `NullPointerException` yang menyebut `"this.klien" is null`, karena `new` biasa
  tidak melewati container. Bagian terakhir ini memang gagal dengan sengaja.
  ```
  --- manual: kamu yang menyambung
  dibuat: KlienSmtp
  dibuat: PengirimEmail
  dibuat: LayananNotifikasi
  lewat smtp.contoh.test: halo
  --- container: Spring yang menyambung
  dibuat: KlienSmtp
  dibuat: PengirimEmail
  dibuat: LayananNotifikasi
  lewat smtp.contoh.test: halo
  objek sama? true
  --- field injection, dibuat tanpa container
  Exception in thread "main" java.lang.NullPointerException: Cannot invoke "lab.idp.latihan.k1.KlienSmtp.host()" because "this.klien" is null
  	at lab.idp.latihan.k1.TanpaContainer.host(K1.java:58)
  	at lab.idp.latihan.k1.K1.main(K1.java:25)
  ```
- **Gerbang 2:** Kalau mentee menyangka `@Autowired` bekerja di semua `new`: tanya "siapa
  yang memanggil `new TanpaContainer()` di sana, kamu atau Spring?" Kalau ia kaget
  `objek sama? true`: itu bahan K3.
