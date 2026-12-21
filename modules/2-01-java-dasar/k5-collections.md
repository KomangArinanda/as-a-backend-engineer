# K5. Collections: List, Set, dan Map [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Collection** menyimpan banyak objek. Tiga yang paling dipakai:
  **List** (berurutan, boleh duplikat), **Set** (tanpa duplikat), **Map**
  (pasangan kunci-nilai, kunci unik). Memilih yang tepat menentukan benar
  tidaknya program dan seberapa cepat ia berjalan. Tipe di dalamnya ditulis
  dengan **generics**: `List<String>`, `Map<Integer, Produk>`.
- **Mekanisme:** `ArrayList` cepat diakses lewat indeks. `HashSet`/`HashMap`
  cepat untuk mencari, tetapi tidak menjamin urutan dan bergantung pada
  `equals`/`hashCode` (K3). `LinkedHashMap` mengingat urutan masuk. `TreeMap`
  menjaga urutan kunci. `List.of(...)` dan `Map.of(...)` membuat collection yang
  tidak bisa diubah: `add` melempar `UnsupportedOperationException`.
  Mengubah collection saat di-loop dengan for-each melempar
  `ConcurrentModificationException`. `map.merge(k, 1, Integer::sum)` menambah
  hitungan tanpa cek `null` manual. Kalau `map.get(k)` tidak menemukan
  kunci, hasilnya `null`, pakai `getOrDefault`.
- **Analogi:** List itu antrean (urutan penting). Set itu daftar tamu
  (tidak ada nama ganda). Map itu buku telepon (cari lewat nama, dapat nomor).
  Analogi ini berhenti di performa: mencari di daftar antrean panjang
  makan waktu, sedangkan `HashMap` langsung melompat ke tempatnya.
- **Contoh konkret:** impor produk disimpan di `Map<Integer, Produk>` dengan
  `id` sebagai kunci. Baris dengan `id` ganda ketahuan lewat `containsKey`.
  Laporan stok per kategori memakai `Map<String, Integer>` dengan `merge`.
- **Salah kaprah umum:** (1) "`HashMap` menjaga urutan masuk." Tidak. Pakai
  `LinkedHashMap`. (2) "`List.of` sama dengan `ArrayList`." Yang pertama tidak
  bisa diubah. (3) "`contains` di `List` sama cepatnya dengan di `Set`."
  `List` memeriksa satu per satu, jadi lambat untuk data besar. (4) "Kunci
  Map boleh objek yang bisa berubah." Kalau isi kunci berubah, entri tidak
  ketemu lagi.
- **Pendalaman:** [S] `Comparator` untuk mengurutkan. [S] Stream dan
  `Optional` untuk memproses collection (dibahas lagi bila perlu). [B] `Deque`
  dan `PriorityQueue`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu perlu mengecek apakah sebuah id produk sudah pernah
  diimpor, dari 500.000 id. Pilihanmu: `List<Integer>` atau `Set<Integer>`.
  Mana yang kamu pakai, dan kenapa?
- **Pertanyaan varian:** Kamu memakai `HashMap` untuk laporan dan hasilnya
  muncul dalam urutan yang tampak acak, padahal pengguna mau urutan input. Apa
  perbaikannya?
- **Kriteria tuntas:** `Set` (atau `Map` kalau perlu data): pencarian
  hampir langsung, sedangkan `List` memeriksa satu per satu. Varian: pakai
  `LinkedHashMap` untuk urutan masuk, atau `TreeMap` untuk urutan kunci.
  `HashMap` memang tidak menjamin urutan.
- **Jawaban keliru yang lazim:** "`List` saja, sama-sama menyimpan banyak data."
  "Urutkan hasilnya setelah selesai" (tanpa menyebut struktur data).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Daftar kata berisi `kaus`, `topi`,
  `kaus`, `tas`, `kaus`, `topi`. Berapa hitungan tiap kata di `TreeMap`?
  Apa yang terjadi kalau `add` dipanggil pada `List.of(...)`?
- **Perintah:**
  ```
  cd ~/labs/java-dasar
  cat > Koleksi.java <<'EOF'
  import java.util.*;

  public class Koleksi {
      public static void main(String[] args) {
          List<String> kata = List.of("kaus", "topi", "kaus", "tas", "kaus", "topi");
          Map<String, Integer> hitung = new TreeMap<>();
          for (String k : kata) hitung.merge(k, 1, Integer::sum);
          System.out.println("TreeMap : " + hitung);
          System.out.println("Set     : " + new TreeSet<>(kata));
          System.out.println("getOrDefault: " + hitung.getOrDefault("jaket", 0));
          try { kata.add("baru"); } catch (UnsupportedOperationException e) { System.out.println("List.of tidak bisa diubah"); }
      }
  }
  EOF
  java Koleksi.java
  ```
- **Hasil diharapkan:** `TreeMap : {kaus=3, tas=1, topi=2}`,
  `Set     : [kaus, tas, topi]`, `getOrDefault: 0`, lalu
  `List.of tidak bisa diubah`.
- **Gerbang 2:** Kalau mentee memprediksi `Set` masih berisi duplikat: tanya
  definisi Set. Minta mentee mengganti `TreeMap` dengan `HashMap` dan
  `LinkedHashMap`, lalu membandingkan urutan keluarannya.
