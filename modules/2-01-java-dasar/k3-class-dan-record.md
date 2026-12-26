# K3. Class, object, dan record [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Class** adalah cetakan yang menggabungkan data (field) dan
  perilaku (method). **Object** adalah satu salinan hasil cetakan, dibuat
  dengan `new`. Class menjaga data tetap utuh lewat **enkapsulasi**: field
  dibuat `private`, dan hanya diubah lewat method. **Record** adalah class
  ringkas untuk data yang tidak berubah: compiler membuatkan konstruktor,
  getter, `equals`, `hashCode`, dan `toString`.
- **Mekanisme:** Dua objek class biasa dianggap sama hanya kalau **alamatnya
  sama**, kecuali kamu menulis `equals` dan `hashCode` sendiri. `HashSet` dan
  `HashMap` memakai keduanya untuk mencari: kalau `equals` tidak ditulis,
  dua objek dengan isi sama dianggap berbeda. Aturan emasnya: dua objek yang
  `equals` harus punya `hashCode` sama. Field `final` tidak bisa diubah
  setelah objek dibuat. Record membuat semua field `final`.
- **Analogi:** class itu formulir kosong. Object itu satu formulir yang sudah
  diisi. Dua formulir dengan isi sama persis tetap dua lembar kertas, kecuali
  kamu mendefinisikan "sama" sebagai "isinya sama". Analogi ini berhenti di
  record: record sudah mendefinisikan "sama" untukmu.
- **Contoh konkret:** `record Produk(int id, String nama, BigDecimal harga, int stok)`
  satu baris menggantikan puluhan baris class biasa. Dua `Produk` dengan isi
  sama dianggap sama, jadi `Set<Produk>` tidak menyimpan duplikat.
- **Salah kaprah umum:** (1) "Dua objek isi sama pasti `equals`." Hanya kalau
  `equals` ditulis. (2) "Cukup tulis `equals`, `hashCode` boleh dilewati."
  `HashSet` akan salah mencari. (3) "Field `public` itu praktis." Siapa pun
  bisa mengubahnya, termasuk lewat bug. (4) "Record bisa dipakai untuk semua
  objek." Untuk objek yang berubah-ubah, pakai class biasa.
- **Pendalaman:** [S] konstruktor yang memvalidasi data (compact constructor
  di record). [S] objek *immutable* dan kenapa lebih aman di banyak thread
  (dipakai lagi di `2-04`). [B] `sealed` dan pattern matching.

## Fakta tambahan (dipakai halaman materi)
- Field `private` plus method yang memeriksa nilai: aturan dijaga di satu tempat.
- Record bisa memvalidasi lewat compact constructor, sehingga objek yang salah
  tidak pernah ada.
- `final` pada field hanya berarti field itu tidak bisa diisi ulang; objek yang
  ditunjuknya bisa saja diubah. Menyimpan alamat objek yang bisa berubah membuat
  catatan lama ikut berubah (studi kasus: simpan salinan nilai saat kejadian).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `record Keranjang(String pemilik, List<String> barang)` dibuat
  dari sebuah list, lalu kode lain menambah barang ke list itu. Isi keranjang
  ikut berubah, padahal field record itu `final`. Kenapa, dan apa perbaikanmu?
- **Pertanyaan varian:** `record Token(byte[] isi)`: dua token dengan byte yang
  sama persis, tetapi `equals` menghasilkan `false`. Kenapa?
- **Kriteria tuntas:** `final` hanya mengunci alamat list; list-nya tetap bisa
  diubah dan masih dipegang pihak lain. Perbaikan: salin di compact constructor
  (`barang = List.copyOf(barang)`). Varian: record membandingkan komponennya
  dengan `equals` komponen itu, dan array hanya membandingkan alamat. Perbaikan:
  tulis `equals`/`hashCode` memakai `Arrays`, atau simpan bentuk lain (`String`, `List`).
- **Jawaban keliru yang lazim:** "Record itu immutable, jadi tidak mungkin."
  "Array dibandingkan isinya otomatis."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua objek dengan `id` dan `nama` sama
  dimasukkan ke `HashSet`, sekali sebagai class biasa dan sekali sebagai
  record. Berapa ukuran masing-masing set?
- **Perintah:**
  ```
  cd ~/labs/java-dasar
  cat > Kelas.java <<'EOF'
  import java.util.HashSet;
  import java.util.Set;

  public class Kelas {
      static class ProdukK {
          private final int id; private final String nama;
          ProdukK(int id, String nama) { this.id = id; this.nama = nama; }
      }
      record ProdukR(int id, String nama) {}

      public static void main(String[] args) {
          Set<ProdukK> k = new HashSet<>();
          k.add(new ProdukK(1, "kaus")); k.add(new ProdukK(1, "kaus"));
          Set<ProdukR> r = new HashSet<>();
          r.add(new ProdukR(1, "kaus")); r.add(new ProdukR(1, "kaus"));
          System.out.println("class biasa: " + k.size() + " | record: " + r.size());
          System.out.println(new ProdukR(1, "kaus"));
      }
  }
  EOF
  java Kelas.java
  ```
- **Hasil diharapkan:** `class biasa: 2 | record: 1`, lalu
  `ProdukR[id=1, nama=kaus]`.
- **Gerbang 2:** Kalau mentee memprediksi `class biasa: 1`: tanya "siapa
  yang memberi tahu Java bahwa `id` dan `nama` menentukan kesamaan?" Lalu
  minta mentee menambahkan `equals` dan `hashCode` ke `ProdukK` dan lihat
  ukurannya berubah jadi 1.
