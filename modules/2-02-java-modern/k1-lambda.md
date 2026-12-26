# K1. Lambda dan method reference [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Lambda** adalah potongan kode kecil tanpa nama yang bisa kamu
  kirim sebagai nilai: `x -> x * 2`. Ia dipakai di tempat Java meminta sebuah
  **functional interface**: interface dengan tepat satu method abstrak
  (`Function`, `Predicate`, `Runnable`, `Comparator`). **Method reference**
  (`String::toUpperCase`, `Integer::sum`) adalah singkatan lambda yang hanya
  memanggil satu method yang sudah ada.
- **Mekanisme:** Compiler mencocokkan lambda ke method tunggal pada
  interface target: `(a, b) -> a + b` cocok untuk `BinaryOperator` karena
  methodnya menerima dua nilai dan mengembalikan satu. Lambda boleh memakai
  variabel dari luar (*capture*), tetapi variabel itu harus **final atau
  effectively final** (tidak diubah setelah diisi). Jenis yang sering dipakai:
  `Function<A,B>` (ubah), `Predicate<A>` (ya/tidak), `Consumer<A>` (lakukan
  sesuatu), `Supplier<A>` (hasilkan), `Runnable` (tanpa input/output).
- **Analogi:** lambda itu catatan instruksi singkat yang kamu selipkan ke
  orang lain: "kalau sudah selesai, kalikan dua". Kamu tidak perlu membuat
  buku panduan (class) untuk satu kalimat. Analogi ini berhenti di capture:
  catatan itu membawa salinan nilai dari luar, bukan variabelnya.
- **Contoh konkret:** `list.sort((a, b) -> Integer.compare(a.length(), b.length()))`
  mengurutkan menurut panjang. `executor.submit(() -> kerja())` menyerahkan
  pekerjaan tanpa membuat class baru (dipakai di `2-04`).
- **Salah kaprah umum:** (1) "Lambda itu fitur terpisah dari interface." Ia
  hanya cara menulis implementasi interface dengan satu method. (2) "Lambda boleh
  mengubah variabel luar." Compiler menolaknya (effectively final). (3) "Method
  reference lebih cepat." Sama saja, hanya lebih ringkas. (4) "Lambda panjang
  itu bagus." Kalau lebih dari beberapa baris, pindahkan jadi method bernama.
- **Tambahan di halaman:** Menulis lambda belum menjalankannya. Untuk objek
  (`List`, array) yang disalin adalah reference, jadi perubahan isinya terlihat
  dari dalam lambda. Studi kasus: `int[]` pengakal effectively final membuat
  semua lambda yang dijalankan belakangan membaca angka terakhir.
- **Pendalaman:** [S] `Function.andThen` dan `compose`. [S] interface
  fungsional buatan sendiri dengan `@FunctionalInterface`. [B] closure di
  bahasa lain dan bedanya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `List<String> log = new ArrayList<>();` lalu
  `Consumer<String> c = s -> log.add(s);`. Sesudahnya kamu menjalankan
  `log.add("a")` dan `c.accept("b")`. Apakah ini lolos kompilasi, apa isi `log`,
  dan perubahan satu baris apa yang membuat compiler menolak?
- **Pertanyaan varian:** Kamu punya `s -> Integer.parseInt(s.strip())`. Bisakah
  ditulis sebagai `Integer::parseInt`? Apa bedanya untuk input `" 7 "`?
- **Kriteria tuntas:** Lolos, karena variabel `log` tidak pernah diisi ulang.
  Isinya `[a, b]`: lambda dan kode luar menunjuk list yang sama. Compiler
  menolak kalau variabelnya diisi ulang (`log = new ArrayList<>();`). Varian:
  tidak setara, karena ada langkah `strip()`. `Integer::parseInt` melempar
  `NumberFormatException` untuk `" 7 "`.
- **Jawaban keliru yang lazim:** "Ditolak, karena list-nya berubah." "Isinya
  hanya `[b]`, lambda punya salinan list sendiri." "Sama saja, lebih ringkas."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Lima lambda dengan jenis berbeda dibuat
  dan dipakai. Apa keluaran tiap panggilan? Lalu apa kata compiler kalau
  variabel yang dipakai lambda diubah sesudahnya?
- **Perintah:**
  ```
  mkdir -p ~/labs/java-modern && cd ~/labs/java-modern
  cat > Lambda.java <<'EOF'
  import java.util.*;
  import java.util.function.*;

  public class Lambda {
      public static void main(String[] args) {
          Function<Integer, Integer> kali2 = x -> x * 2;
          Predicate<String> panjang = s -> s.length() > 3;
          BinaryOperator<Integer> tambah = Integer::sum;
          Runnable r = () -> System.out.println("runnable jalan");
          System.out.println(kali2.apply(21) + " " + panjang.test("kaus") + " " + panjang.test("tas") + " " + tambah.apply(2, 3));
          r.run();
          int pengali = 3;
          Function<Integer, Integer> pakaiLuar = x -> x * pengali;
          System.out.println(pakaiLuar.apply(5));
          List<String> kata = new ArrayList<>(List.of("topi", "tas", "kaus"));
          kata.sort((a, b) -> Integer.compare(a.length(), b.length()));
          System.out.println(kata);
          kata.forEach(System.out::println);
      }
  }
  EOF
  java Lambda.java
  ```
  Lalu salin ke `Salah.java`, tambahkan `pengali = 4;` sesudah baris
  lambda, dan jalankan.
- **Hasil diharapkan:** `42 true false 5`, `runnable jalan`, `15`,
  `[tas, topi, kaus]`, lalu tiga baris `tas`, `topi`, `kaus`. `Salah.java`
  gagal dengan `local variables referenced from a lambda expression must be
  final or effectively final`.
- **Gerbang 2:** Kalau mentee memprediksi `[topi, tas, kaus]`: tanya urutan
  panjang kata (`tas` 3, `topi` 4, `kaus` 4). Sort stabil, jadi `topi` tetap
  sebelum `kaus`. Minta mentee menulis ulang `kali2` sebagai class biasa untuk
  merasakan bedanya.
