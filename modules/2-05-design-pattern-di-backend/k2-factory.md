# K2. Factory: satu tempat untuk membuat objek [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kalau `new` tersebar di mana-mana, tiap pemanggil harus tahu class
  mana yang dipakai dan cara menyusunnya. **Factory** memusatkan pembuatan di
  satu tempat: kamu meminta objek dengan kode (`dari("KARTU")`), dan factory
  memutuskan class apa yang dibuat. Cara paling sederhana: **static factory
  method**, yaitu method `static` yang mengembalikan objek.
- **Mekanisme:** `static Metode dari(String kode)` berisi `switch` yang
  mengembalikan implementasi yang sesuai dan melempar
  `IllegalArgumentException` untuk kode asing. Kamu sudah memakainya:
  `List.of(...)`, `Optional.of(...)`, `LocalDate.of(...)`, `Clock.systemUTC()`.
  Keuntungannya: nama method bisa bermakna (`dari`, `of`), tipe kembalian bisa
  berupa interface, dan factory boleh mengembalikan objek yang sudah ada.
  Di Spring, method `@Bean` adalah factory yang dipanggil framework.
- **Analogi:** Kasir kantin: kamu bilang "nasi goreng", dapur yang memutuskan
  kompor mana dan bahan apa. Kamu tidak masuk dapur. Analogi ini berhenti di
  satu titik: kalau menu tidak ada, kasir harus bilang "tidak ada", bukan
  membawa piring kosong.
- **Contoh konkret:** `Pabrik.dari("KARTU")` memberi `Persen("KARTU", 0.029)`.
  `dari("QRIS")` melempar `IllegalArgumentException: metode tidak dikenal: QRIS`.
- **Fakta di halaman:** Factory yang mengembalikan `null` meledak di pemakai
  (`NullPointerException`), bukan di tempat kode salah masuk. Studi kasus: tiga
  tempat menyusun penulis CSV sendiri, satu memakai pemisah lain; diperbaiki
  dengan satu factory `untukBank()`.
- **Salah kaprah umum:** (1) "Factory itu pasti class `XxxFactory` yang rumit."
  Satu method `static` sudah cukup. (2) "Factory mengembalikan `null` untuk
  input asing." Itu memindahkan ledakan ke tempat lain. (3) "Memakai `new`
  langsung itu salah." Untuk objek sederhana yang tidak berubah, `new` tetap
  jelas.
- **Pendalaman:** [S] Factory yang menyimpan objek yang sudah dibuat (cache).
  [S] `ServiceLoader` dan `Supplier<T>` sebagai factory. [B] Abstract Factory.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi menyimpan berkas ke disk lokal di laptop dan ke
  layanan penyimpanan di server, dipilih lewat satu baris konfigurasi. Di mana
  keputusan itu ditaruh, apa tipe kembaliannya, dan apa yang terjadi kalau
  nilai konfigurasinya salah ketik?
- **Pertanyaan varian:** Factory-mu menyimpan objek yang pernah dibuat di `Map`
  dan memberikannya lagi ke pemanggil berikutnya. Kapan itu aman, kapan
  berbahaya?
- **Kriteria tuntas:** Satu factory yang membaca nilai konfigurasi dan
  mengembalikan interface (misalnya `Penyimpan`), jadi pemanggil tidak tahu
  class-nya. Nilai asing menggagalkan aplikasi saat start dengan pesan yang
  menyebut nilainya, bukan `null` yang meledak saat upload pertama. Varian:
  aman kalau objeknya tidak punya isi yang berubah; kalau bisa berubah, satu
  pemanggil memengaruhi yang lain.
- **Jawaban keliru yang lazim:** "Tiap pemanggil membaca konfigurasi lalu
  `new` sendiri." "Kalau salah ketik, pakai lokal saja sebagai bawaan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Factory dipanggil dengan tiga kode:
  `TRANSFER`, `KARTU`, `QRIS`. Apa yang tercetak untuk masing-masing? Apa yang
  terjadi pada `List.of(1, 2).add(3)`?
- **Perintah:**
  ```
  cd ~/labs/pola
  cat > Pabrik.java <<'EOF'
  import java.math.BigDecimal;
  import java.math.RoundingMode;
  import java.util.List;

  public class Pabrik {
      interface Metode { String nama(); BigDecimal biaya(BigDecimal jumlah); }
      record Tetap(String nama, BigDecimal nilai) implements Metode {
          public BigDecimal biaya(BigDecimal j) { return nilai; }
      }
      record Persen(String nama, BigDecimal persen) implements Metode {
          public BigDecimal biaya(BigDecimal j) {
              return j.multiply(persen).setScale(0, RoundingMode.HALF_UP);
          }
      }

      static Metode dari(String kode) {
          return switch (kode) {
              case "TRANSFER" -> new Tetap("TRANSFER", new BigDecimal("2500"));
              case "KARTU" -> new Persen("KARTU", new BigDecimal("0.029"));
              case "EWALLET" -> new Persen("EWALLET", new BigDecimal("0.015"));
              default -> throw new IllegalArgumentException("metode tidak dikenal: " + kode);
          };
      }

      public static void main(String[] args) {
          for (String kode : List.of("TRANSFER", "KARTU", "QRIS")) {
              try {
                  Metode m = dari(kode);
                  System.out.println(m.nama() + " biaya=" + m.biaya(new BigDecimal("100000")));
              } catch (IllegalArgumentException e) {
                  System.out.println("ditolak: " + e.getMessage());
              }
          }
          try {
              List.of(1, 2).add(3);
          } catch (UnsupportedOperationException e) {
              System.out.println("List.of tidak bisa diubah");
          }
      }
  }
  EOF
  java Pabrik.java
  ```
- **Hasil diharapkan:** `TRANSFER biaya=2500`, `KARTU biaya=2900`, `ditolak:
  metode tidak dikenal: QRIS`, `List.of tidak bisa diubah`.
- **Gerbang 2:** Kalau mentee heran kenapa `QRIS` tidak mengembalikan `null`:
  tanya apa yang terjadi di pemanggil kalau ia lalu memanggil `m.biaya(...)`,
  dan di baris mana error muncul dibanding penyebabnya.
