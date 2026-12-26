# K6. Membaca kode Java: generics, static, final, dan modifier [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Contoh kode di modul lain penuh dengan kata yang belum dijelaskan:
  `static`, `final`, `private`, `<T>`. Konsep ini membuatmu bisa **membaca**
  kode Java orang lain. **Generics** (`<T>`) memberi tipe pada collection dan
  method supaya salah tipe ketahuan saat kompilasi. **`static`** berarti
  milik class, bukan milik tiap objek. **`final`** berarti tidak boleh diubah
  setelah diisi. **Modifier akses** mengatur siapa boleh melihat: `private`
  (hanya class itu), tanpa kata (satu package), `protected`, `public` (semua).
- **Mekanisme:** `List<String>` menolak `add(5)` saat kompilasi. Method generik
  `static <T> T pertama(List<T> d)` bekerja untuk tipe apa pun, dan compiler
  menurunkan `T` dari argumen. Field `static` hanya ada satu salinan, dibagi
  semua objek. Method `static` tidak bisa memakai field biasa. Variabel `final`
  hanya boleh diisi sekali. Konstanta ditulis `static final`. Satu berkas
  berada di satu **package**, dan `import` memanggil class dari package lain.
  Generics dihapus saat jalan (*type erasure*): hanya compiler yang menjaganya.
- **Analogi:** `static` itu papan pengumuman kantor: satu untuk semua. Field
  biasa itu laci pribadi tiap karyawan. `final` itu segel pada amplop: sekali
  ditutup tidak bisa dibuka. Analogi ini berhenti di `final` pada objek: segel
  hanya mencegah mengganti isi variabel, bukan mengubah isi objek yang ditunjuk.
- **Contoh konkret:** `static final String MATA_UANG = "IDR"` adalah konstanta
  yang dipakai semua. `private final String nama` membuat objek tidak bisa
  diubah dari luar. `Map<Integer, List<Pesanan>>` dibaca: kunci integer, nilai
  daftar pesanan.
- **Salah kaprah umum:** (1) "`final` membuat objek tidak bisa berubah." Ia
  hanya mengunci variabel, bukan isi `List` yang ditunjuknya. (2) "`static`
  untuk apa saja yang praktis." State bersama di `static` adalah sumber bug
  banyak thread (`2-04`). (3) "Tipe mentah (`List` tanpa `<T>`) boleh."
  Kamu kehilangan pengecekan tipe. (4) "Semua field `public` supaya mudah."
  Siapa pun bisa mengubahnya.
- **Tambahan di halaman:** `List` tanpa `<...>` lolos kompilasi (hanya
  warning) dan baru meledak `ClassCastException` saat diambil. Studi kasus:
  `private static final List` membuat semua keranjang berbagi satu list;
  perbaikan: tanpa `static`, kembalikan `List.copyOf`.
- **Pendalaman:** [S] `StringBuilder` untuk menyusun teks di loop dan
  `String.format`/text block untuk teks panjang. [S] wildcard (`? extends T`).
  [B] type erasure dan akibatnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Class `Kasir` punya field biasa `total`. Kamu menambah method
  `static int totalSemua()` yang mengembalikan `total`, dan compiler menolak.
  Kenapa? Sebutkan dua perbaikan yang **artinya** berbeda.
- **Pertanyaan varian:** Struk butuh `nomorBerikutnya` (urut untuk seluruh toko)
  dan `namaKasir`. Untuk tiap field, pilih `static` atau tidak, `final` atau
  tidak, beserta alasannya.
- **Kriteria tuntas:** Method `static` milik class, tidak punya objek, jadi
  tidak tahu `total` milik siapa. Perbaikan: jadikan method biasa (total satu
  kasir), atau simpan jumlah gabungan di field `static` (total seluruh kasir),
  atau terima daftar kasir sebagai argumen lalu jumlahkan. Varian:
  `nomorBerikutnya` `static` dan bukan `final` karena terus naik;
  `namaKasir` per objek dan `final` kalau tidak pernah diganti.
- **Jawaban keliru yang lazim:** "Jadikan semuanya `static`, beres."
  "`final` supaya angkanya aman."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Method generik `pertama` dipakai untuk
  `List<String>` dan `List<Integer>`. Apa tipe hasilnya? Lalu apa kata compiler
  untuk `k.add(5)` pada `List<String>` dan untuk mengubah variabel `final`?
- **Perintah:**
  ```
  cd ~/labs/java-modern
  cat > Anatomi.java <<'EOF'
  import java.util.*;

  public class Anatomi {
      static final String MATA_UANG = "IDR";
      static int dibuat = 0;
      private final String nama;
      Anatomi(String nama) { this.nama = nama; dibuat++; }

      static <T> T pertama(List<T> daftar) { return daftar.get(0); }

      public static void main(String[] args) {
          new Anatomi("a"); new Anatomi("b");
          System.out.println("dibuat=" + dibuat + " mata uang=" + MATA_UANG);
          String s = pertama(List.of("x", "y"));
          Integer i = pertama(List.of(7, 8));
          System.out.println(s + " " + i);
          StringBuilder sb = new StringBuilder();
          for (int k = 1; k <= 3; k++) sb.append(k).append(k < 3 ? "," : "");
          System.out.println(sb);
      }
  }
  EOF
  java Anatomi.java
  ```
  Lalu buat `Salah2.java` (`static final int BATAS = 10;` lalu `BATAS = 20;`
  di `main`) dan `Salah3.java` (`List<String> k = new ArrayList<>(); k.add(5);`).
- **Hasil diharapkan:** `dibuat=2 mata uang=IDR`, `x 7`, `1,2,3`. `Salah2`:
  `cannot assign a value to static final variable BATAS`. `Salah3`:
  `no suitable method found for add(int)`.
- **Gerbang 2:** Kalau mentee tidak yakin tipe hasil `pertama`: minta ia
  menulis `Integer s = pertama(List.of("x"))` dan membaca pesan error.
  Tekankan bahwa pesan itu datang dari compiler, bukan saat program jalan.
