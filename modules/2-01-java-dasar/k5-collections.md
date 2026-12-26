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

## Fakta tambahan (dipakai halaman materi)
- `HashMap` tidak menjanjikan urutan walau contoh kecil bisa kebetulan sama
  dengan urutan masuk.
- Menghapus dari list di dalam for-each: bisa berhasil, melempar
  `ConcurrentModificationException`, atau diam-diam melewatkan elemen
  (hapus elemen kedua dari belakang). Pakai `removeIf` (studi kasus).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Riwayat pesanan disimpan di `Map<String, String>` (kunci id
  pelanggan) dengan `put`. Tiap pelanggan hanya punya satu pesanan tersisa.
  Kenapa, dan struktur apa yang kamu pakai?
- **Pertanyaan varian:** Kamu butuh daftar email tanpa duplikat, dengan urutan
  pendaftaran tetap terjaga. Collection apa yang kamu pilih, dan kenapa?
- **Kriteria tuntas:** Kunci Map unik, jadi `put` berikutnya menimpa nilai lama.
  Perbaikan: `Map<String, List<String>>`, tambahkan ke list milik kunci itu
  (mis. `computeIfAbsent`). Varian: `LinkedHashSet` (unik sekaligus ingat urutan
  masuk); `HashSet` tidak menjamin urutan, `List` tidak menolak duplikat.
- **Jawaban keliru yang lazim:** "Pakai `HashMap` lain per pesanan."
  "`TreeSet`, urutannya sama saja."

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
