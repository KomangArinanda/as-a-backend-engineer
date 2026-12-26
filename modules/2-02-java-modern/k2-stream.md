# K2. Stream: menyatakan apa yang kamu mau [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Stream** adalah cara memproses kumpulan data dengan menyatakan
  **apa** hasil yang kamu mau, bukan langkah loopnya. Alurnya: sumber
  (`list.stream()`), lalu operasi perantara (`filter`, `map`, `sorted`), lalu
  satu operasi akhir (`toList`, `collect`, `sum`, `count`). Stream tidak
  mengubah sumbernya.
- **Mekanisme:** Operasi perantara bersifat **malas**: tidak ada yang
  dikerjakan sampai operasi akhir dipanggil. Data mengalir per elemen
  melewati seluruh rantai. Satu stream hanya boleh dipakai **sekali**.
  `Collectors.groupingBy` mengelompokkan ke `Map`, `partitioningBy` membagi
  dua, `reducing`/`mapToInt(...).sum()` menjumlahkan. Untuk uang, jumlahkan
  `BigDecimal` dengan `reducing(BigDecimal.ZERO, ambil, BigDecimal::add)`.
- **Analogi:** jalur perakitan pabrik. Barang melewati tiap stasiun satu per
  satu. Stasiun tidak bekerja sebelum ada perintah "mulai" dari ujung. Analogi
  ini berhenti di pemakaian ulang: jalur perakitan sekali jalan, tidak bisa
  diputar ulang untuk barang yang sama.
- **Contoh konkret:** total pesanan aktif per pelanggan: `filter(aktif)`,
  `groupingBy(pelanggan, reducing(...))`, lalu `sorted` menurun. Tiga baris
  menggantikan dua loop dan tiga `Map` sementara.
- **Salah kaprah umum:** (1) "Stream selalu lebih cepat dari loop." Tidak,
  kadang lebih lambat. Manfaatnya keterbacaan. (2) "Stream bisa dipakai dua
  kali." Kamu akan mendapat `IllegalStateException`. (3) "`peek` atau efek samping
  di dalam `map` itu wajar." Hasilnya sulit ditebak, hindari. (4) "Pakai
  `parallelStream` supaya cepat." Itu berbahaya tanpa memahami konkurensi (`2-04`).
- **Tambahan di halaman:** Untuk `filter` dan `map`, elemen pertama melewati
  seluruh rantai sebelum elemen kedua. Library boleh melewati tahap yang tidak
  memengaruhi jawaban: `list.stream().map(f).count()` bisa tidak memanggil `f`
  sama sekali (studi kasus email). Tindakan wajib ditulis sebagai loop atau
  `forEach`, bukan di `map`/`peek`.
- **Pendalaman:** [S] `flatMap`, `limit`, `distinct`. [S] kapan loop biasa
  lebih jelas daripada stream. [B] stream tak hingga (`iterate`, `generate`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu menulis
  `pesanan.stream().map(this::validasi).findFirst()` dan yakin semua pesanan
  sudah divalidasi. `validasi` mencatat satu baris log tiap dipanggil. Berapa
  baris log untuk tiga pesanan, dan bagaimana kamu menulisnya ulang?
- **Pertanyaan varian:** Kalau `sorted()` diselipkan sebelum `findFirst()`,
  apakah jumlah log berubah? Kenapa?
- **Kriteria tuntas:** Satu baris: `findFirst` hanya butuh satu elemen dan
  elemen mengalir satu per satu. Kalau semua wajib divalidasi, jalankan
  validasi untuk semuanya dulu (loop, atau `map(...).toList()`), baru ambil
  yang pertama. Varian: menjadi tiga, karena `sorted` harus menerima semua
  hasil `map` sebelum bisa mengeluarkan yang pertama.
- **Jawaban keliru yang lazim:** "Tiga, karena `map` memproses semua dulu."
  "`sorted` tidak berpengaruh ke `map`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Jumlah kuadrat angka genap 1..10 dengan
  loop dan stream: apakah sama? Apa yang tercetak oleh `peek` sebelum dan
  sesudah operasi akhir dipanggil?
- **Perintah:**
  ```
  cd ~/labs/java-modern
  cat > Alir.java <<'EOF'
  import java.util.*;
  import java.util.stream.*;

  public class Alir {
      public static void main(String[] args) {
          List<Integer> angka = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
          int jumlah = 0;
          for (int a : angka) if (a % 2 == 0) jumlah += a * a;
          int dariStream = angka.stream().filter(a -> a % 2 == 0).mapToInt(a -> a * a).sum();
          System.out.println("loop=" + jumlah + " stream=" + dariStream);

          Map<Boolean, List<Integer>> bagi = angka.stream().collect(Collectors.partitioningBy(a -> a > 5));
          System.out.println(bagi);
          Map<Integer, Long> perSisa = angka.stream().collect(Collectors.groupingBy(a -> a % 3, TreeMap::new, Collectors.counting()));
          System.out.println(perSisa);

          Stream<Integer> s = angka.stream().peek(a -> System.out.print("[" + a + "]")).filter(a -> a > 8);
          System.out.println("belum ada yang dikerjakan");
          System.out.println(s.toList());
          try { s.toList(); } catch (IllegalStateException e) { System.out.println("dipakai ulang: " + e.getMessage()); }
      }
  }
  EOF
  java Alir.java
  ```
- **Hasil diharapkan:** `loop=220 stream=220`, `{false=[1, 2, 3, 4, 5], true=[6, 7, 8, 9, 10]}`,
  `{0=3, 1=4, 2=3}`, `belum ada yang dikerjakan`, lalu `[1][2]...[10][9, 10]`,
  lalu `dipakai ulang: stream has already been operated upon or closed`.
- **Gerbang 2:** Kalau mentee memprediksi `peek` tercetak sebelum "belum ada
  yang dikerjakan": tanya kapan sebenarnya mesin dinyalakan. Tunjukkan bahwa
  `peek` mencetak 10 angka (bukan hanya 2) karena tiap elemen mengalir
  sampai `filter`.
