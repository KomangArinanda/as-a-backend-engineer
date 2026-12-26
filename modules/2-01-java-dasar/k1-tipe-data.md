# K1. Tipe data, angka, dan String [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Setiap nilai di Java punya **tipe**. Ada dua kelompok. **Primitive**
  (`int`, `long`, `double`, `boolean`, `char`) menyimpan nilainya langsung
  dengan ukuran tetap. **Reference** (`String`, array, semua objek) menyimpan
  alamat ke objek di heap, dan bisa bernilai `null` (tidak menunjuk apa pun).
  Banyak bug production berawal dari salah memilih tipe atau salah
  membandingkan nilai.
- **Mekanisme:** `int` muat sekitar 2 miliar. Lewat batas itu nilainya
  **berputar** jadi negatif tanpa error (*overflow*). `long` jauh lebih lebar.
  `double` menyimpan pecahan dalam biner, jadi `0.1 + 0.2` tidak persis
  `0.3`. Untuk uang pakai `BigDecimal` dari teks (`new BigDecimal("0.1")`).
  `==` pada objek membandingkan **alamat**, bukan isi. Untuk isi pakai
  `.equals()`. Memanggil method pada `null` melempar `NullPointerException`.
  `String` tidak bisa diubah (*immutable*): `s.toUpperCase()` menghasilkan
  String baru, `s` tetap.
- **Analogi:** variabel primitive itu kertas yang berisi angka. Variabel
  reference itu kertas yang berisi alamat rumah. Dua kertas berisi alamat
  berbeda bisa menunjuk dua rumah yang isinya sama persis. `==` bertanya
  "alamatnya sama?", `.equals()` bertanya "isinya sama?". Analogi ini berhenti
  di `String` literal, yang kadang dipakai bersama oleh JVM (jangan mengandalkannya).
- **Contoh konkret:** total pesanan `harga * jumlah` memakai `int`. Untuk
  pesanan besar nilainya negatif. Atau status `"PAID"` dibandingkan dengan
  `==`, dan kadang lolos, kadang tidak.
- **Salah kaprah umum:** (1) "`double` cukup untuk uang." Hasilnya meleset
  kecil, dan kesalahan itu menumpuk. (2) "`==` pada String itu sama dengan
  `.equals()`." Hanya kadang kebetulan sama. (3) "Overflow akan melempar error."
  Tidak. Nilainya diam-diam salah. (4) "`null` itu string kosong." `null`
  berarti tidak ada objek sama sekali.
- **Pendalaman:** [S] `Math.addExact`/`multiplyExact` melempar error saat
  overflow. [S] `Optional` untuk nilai yang boleh tidak ada. [B] autoboxing
  (`Integer` vs `int`) dan jebakan `==` pada `Integer`.

## Fakta tambahan (dipakai halaman materi)
- Menyalin variabel menyalin isinya: angka untuk primitive, alamat untuk reference.
- `int` 32 bit, `long` 64 bit. `views + 200_000_000L` dihitung sebagai `long`.
  Pembagian bilangan bulat membuang pecahan (`7 / 2` = `3`).
- `new BigDecimal(0.1)` (dari `double`) membawa selisihnya; buat dari teks.
  `BigDecimal` immutable dan dihitung lewat method.
- Teks tertulis (literal) dipakai bersama; teks yang dirakit saat jalan objek baru.
- `Integer.valueOf` memakai ulang objek untuk -128..127; di atas itu `==`
  bisa `false` walau angkanya sama (studi kasus). Pakai `Objects.equals`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `long ms = 30 * 24 * 60 * 60 * 1000;` (30 hari dalam
  milidetik) menghasilkan angka negatif, padahal variabelnya `long`. Kenapa,
  dan bagaimana memperbaikinya?
- **Pertanyaan varian:** `Integer diskon = null; int d = diskon;` melempar
  `NullPointerException`, padahal tidak ada method yang kamu panggil. Kenapa?
- **Kriteria tuntas:** Sisi kanan dihitung dulu dengan `int` (semua angkanya
  `int`), overflow, baru hasilnya disimpan ke `long`. Perbaikan: salah satu
  angka paling awal dibuat `long` (`30L * ...`). Varian: mengubah `Integer`
  (objek) ke `int` (primitive) memanggil method pembaca nilai di balik layar
  pada objek yang `null`. Perbaikan: cek `null` atau beri nilai bawaan.
- **Jawaban keliru yang lazim:** "Variabelnya sudah `long`, jadi aman."
  "`null` otomatis jadi `0`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa hasil `Integer.MAX_VALUE + 1`?
  `0.1 + 0.2`? Apakah dua `new String("halo")` sama kalau dibandingkan dengan `==`?
- **Perintah:**
  ```
  mkdir -p ~/labs/java-dasar && cd ~/labs/java-dasar
  cat > Tipe.java <<'EOF'
  import java.math.BigDecimal;

  public class Tipe {
      public static void main(String[] args) {
          int besar = Integer.MAX_VALUE;
          System.out.println("MAX + 1    : " + (besar + 1));
          System.out.println("int * int  : " + (1_000_000 * 1_000_000));
          System.out.println("long       : " + (1_000_000L * 1_000_000L));
          System.out.println("0.1 + 0.2  : " + (0.1 + 0.2));
          System.out.println("BigDecimal : " + new BigDecimal("0.1").add(new BigDecimal("0.2")));
          String a = new String("halo"), b = new String("halo");
          System.out.println("a == b     : " + (a == b));
          System.out.println("a.equals(b): " + a.equals(b));
          String kosong = null;
          try { kosong.length(); } catch (NullPointerException e) { System.out.println("NPE tertangkap"); }
      }
  }
  EOF
  java Tipe.java
  ```
- **Hasil diharapkan:** `-2147483648`, `-727379968`, `1000000000000`,
  `0.30000000000000004`, `0.3`, `false`, `true`, lalu `NPE tertangkap`.
- **Gerbang 2:** Kalau mentee memprediksi `MAX + 1` jadi besar: tanya "berapa
  bit yang dipakai `int`, dan apa yang terjadi di bit paling kiri?" Kalau
  memprediksi `a == b` benar: tanya "berapa objek `String` yang dibuat
  `new String(...)` dua kali?"
