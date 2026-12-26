# K4. Singleton: satu objek untuk semua, dan kenapa itu berbahaya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Singleton** berarti hanya ada satu objek dari sebuah class, dan
  semua orang memakai objek yang sama. Cocok untuk hal yang memang satu:
  konfigurasi, pool koneksi, cache. Di Spring Boot, hampir semua bean
  (`@Service`, `@Repository`, `@Controller`) adalah singleton: satu objek
  melayani semua request, termasuk request yang berjalan bersamaan.
- **Mekanisme:** Cara paling aman di Java adalah `enum` dengan satu konstanta
  (`enum Konfigurasi { INSTANCE; }`): JVM menjamin satu objek. Cara klasik
  (`private static final X I = new X();` dan `ambil()`) juga aman kalau dibuat
  di awal. Versi malas (`if (i == null) i = new X();`) bisa membuat dua objek
  kalau dua thread masuk bersamaan. **Aturan utama:** karena satu objek dipakai
  banyak request, singleton **tidak boleh menyimpan data milik satu request**
  di field. Data per request ada di variabel lokal dan parameter method.
- **Analogi:** Satu mesin kopi di kantor. Semua orang memakainya, dan itu
  wajar. Tapi kalau mesin itu menyimpan "kopi pesanan Ani" di satu slot, dan
  Budi memesan sebelum Ani mengambil, Ani pulang membawa kopi Budi. Analogi
  ini berhenti di satu titik: mesin kopi punya antrean, kodemu tidak punya
  kecuali kamu membuatnya.
- **Contoh konkret:** `@Service` punya field `String penggunaAktif` yang diisi
  di awal request dan dibaca di akhir. Dua request bersamaan saling menimpa,
  jadi satu pengguna melihat data orang lain. Bug ini muncul hanya saat
  beban tinggi dan hilang saat dites sendirian.
- **Fakta di halaman:** Versi malas tanpa pengaman bisa membuat lebih dari satu
  objek saat beberapa thread memanggil `ambil()` pertama kali bersamaan. Studi
  kasus: tiga antrean surel tercipta, hanya satu yang dibaca; diperbaiki dengan
  `enum`. Antrean yang dipakai banyak thread memakai struktur yang aman.
- **Salah kaprah umum:** (1) "Singleton itu pola yang harus dipakai di mana-mana
  supaya hemat memori." Yang dihemat kecil, risikonya besar. (2) "Field di
  service aman asal tidak `static`." Bean singleton punya satu objek, jadi
  field biasa pun dipakai bersama. (3) "Field `final` pasti aman." Isinya bisa
  berupa `List` atau `Map` yang diubah-ubah (lihat `2-02`).
- **Pendalaman:** [S] Scope lain di Spring (`prototype`, `request`) dan kapan
  dipakai. [S] Singleton malas dengan *holder idiom*. [B] Kenapa singleton
  dianggap anti-pattern saat dites.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Test A mengubah `Pengaturan.INSTANCE.batas` menjadi 999.
  Test B memeriksa batas bawaan: lulus kalau dijalankan sendiri, gagal kalau
  sesudah test A. Jelaskan, lalu apa yang kamu ubah?
- **Pertanyaan varian:** Aplikasimu sekarang jalan di dua server. Kamu
  menyimpan daftar token yang sudah dicabut di field sebuah singleton. Apa yang
  terjadi?
- **Kriteria tuntas:** Singleton hidup selama JVM test hidup, jadi perubahan
  test A terbawa ke test B. Perbaikan: buat isinya tidak bisa diubah, atau
  berikan pengaturan sebagai parameter/konstruktor supaya tiap test membuat
  sendiri. Varian: "satu" berarti satu per proses. Tiap server punya daftar
  sendiri, jadi token yang dicabut di server 1 masih diterima server 2. Data
  bersama harus di penyimpanan bersama (database atau cache terpisah).
- **Jawaban keliru yang lazim:** "Atur urutan test." "Singleton berarti satu
  untuk semua server."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `k1 == k2` bernilai apa? Request A mengisi
  pengguna "Ani", lalu request B mengisi "Budi" sebelum A selesai. Siapa yang
  dibaca A?
- **Perintah:**
  ```
  cd ~/labs/pola
  cat > Tunggal.java <<'EOF'
  public class Tunggal {
      enum Konfigurasi {
          INSTANCE;
          final String mataUang = "IDR";
      }

      static class Konteks {
          private static final Konteks I = new Konteks();
          static Konteks ambil() { return I; }
          String penggunaAktif;
      }

      public static void main(String[] args) {
          Konteks k1 = Konteks.ambil();
          Konteks k2 = Konteks.ambil();
          System.out.println("sama objek: " + (k1 == k2));
          k1.penggunaAktif = "Ani";
          k2.penggunaAktif = "Budi";
          System.out.println("request A membaca: " + k1.penggunaAktif);
          System.out.println("mata uang " + Konfigurasi.INSTANCE.mataUang);
      }
  }
  EOF
  java Tunggal.java
  ```
- **Hasil diharapkan:** `sama objek: true`, `request A membaca: Budi`,
  `mata uang IDR`. Request A membaca data B.
- **Gerbang 2:** Kalau mentee bilang "ini hanya karena dua variabel":
  tanya apa yang berbeda kalau `Konteks` dibuat dengan `new` untuk tiap request.
