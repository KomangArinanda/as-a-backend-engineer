# K3. Builder: menyusun objek yang banyak bagiannya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Objek dengan banyak field, sebagian wajib dan sebagian opsional,
  sulit dibuat lewat konstruktor panjang:
  `new Pesanan("P1", "Ani", List.of("kopi"), null)`. Urutan argumen mudah
  tertukar dan `null` tidak jelas artinya. **Builder** menyusun objek
  selangkah demi selangkah dengan nama yang terbaca, lalu `build()` memeriksa
  semuanya sekali dan menghasilkan objek yang sudah benar.
- **Mekanisme:** Class `Builder` bersarang berisi field sementara. Tiap method
  mengisi satu field lalu mengembalikan `this`, jadi bisa dirantai.
  `build()` memvalidasi (wajib terisi, aturan bisnis), menyalin list dengan
  `List.copyOf`, lalu memanggil konstruktor `record` yang tidak bisa diubah.
  Contoh bawaan JDK: `HttpRequest.newBuilder()`, `StringBuilder`. Di Spring:
  `ResponseEntity.ok().header(...).body(...)`.
- **Analogi:** Memesan kopi lewat formulir: nama, ukuran, tambahan susu. Kasir
  baru membuat kopinya setelah formulir lengkap. Analogi ini berhenti di satu
  titik: formulir yang diisi sebagian tidak jadi kopi. `build()` harus berani
  menolak.
- **Contoh konkret:** `Pesanan.baru().id("P1").pelanggan("Ani").tambah("kopi")
  .build()`. Tanpa `pelanggan(...)`, `build()` melempar `IllegalStateException:
  pelanggan wajib`, tepat di tempat objek dibuat.
- **Fakta di halaman:** Dua argumen `String` yang tertukar lolos kompilasi.
  `List.copyOf` memutus hubungan dengan list asli. Studi kasus: satu builder
  dipakai ulang di loop, jadi tanda "PECAH BELAH" terbawa ke paket berikutnya.
- **Salah kaprah umum:** (1) "Builder cuma untuk kode rapi." Manfaat utamanya
  validasi di satu tempat dan objek akhir yang tidak berubah. (2) "Builder
  menggantikan record." Keduanya dipakai bersama. (3) "Builder boleh dipakai
  ulang untuk banyak objek." Ia menyimpan state, jadi satu objek dibuat dari
  satu builder.
- **Pendalaman:** [S] Builder dengan nilai bawaan dan validasi antar-field.
  [S] Anotasi `@Builder` dari library (annotation processor, lihat `2-02`).
  [B] Step Builder yang memaksa urutan lewat tipe.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `Jadwal` punya `mulai` dan `selesai`, dan `selesai` harus
  sesudah `mulai`. Rekanmu menaruh pemeriksaan itu di method `selesai(...)`
  milik builder. Apa masalahnya, dan ke mana kamu memindahkannya?
- **Pertanyaan varian:** Kamu menambah `toBuilder()` pada record yang punya
  list supaya alamat pesanan bisa diganti. Apakah objek lama ikut berubah? Apa
  yang harus dijaga untuk list-nya?
- **Kriteria tuntas:** Urutan panggilan bebas. Kalau `selesai` diisi lebih
  dulu, `mulai` masih kosong dan pemeriksaan terlewati, jadi jadwal terbalik
  lolos. Aturan antar-field ditaruh di `build()`, saat semua nilai sudah ada.
  Varian: `toBuilder()` menghasilkan objek baru, yang lama tidak berubah.
  List harus disalin ke builder, lalu `List.copyOf` lagi di `build()`.
- **Jawaban keliru yang lazim:** "Aman selama pemanggil memanggil `mulai`
  dulu." "`toBuilder()` mengubah objek lama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga hal: apa isi `toString` pesanan yang
  lengkap? Apa pesan error kalau tidak ada item? Apa yang terjadi saat
  `p.item().add(...)` dipanggil?
- **Perintah:**
  ```
  cd ~/labs/pola
  cat > Bangun.java <<'EOF'
  import java.util.*;

  public class Bangun {
      record Pesanan(String id, String pelanggan, List<String> item, String catatan) {
          static Builder baru() { return new Builder(); }

          static class Builder {
              private String id, pelanggan, catatan = "-";
              private final List<String> item = new ArrayList<>();
              Builder id(String v) { id = v; return this; }
              Builder pelanggan(String v) { pelanggan = v; return this; }
              Builder catatan(String v) { catatan = v; return this; }
              Builder tambah(String i) { item.add(i); return this; }
              Pesanan build() {
                  if (id == null) throw new IllegalStateException("id wajib");
                  if (pelanggan == null) throw new IllegalStateException("pelanggan wajib");
                  if (item.isEmpty()) throw new IllegalStateException("minimal satu item");
                  return new Pesanan(id, pelanggan, List.copyOf(item), catatan);
              }
          }
      }

      public static void main(String[] args) {
          Pesanan p = Pesanan.baru().id("P1").pelanggan("Ani").tambah("kopi").tambah("roti").build();
          System.out.println(p);
          try {
              Pesanan.baru().id("P2").pelanggan("Budi").build();
          } catch (IllegalStateException e) {
              System.out.println("gagal: " + e.getMessage());
          }
          try {
              p.item().add("hadiah");
          } catch (UnsupportedOperationException e) {
              System.out.println("item tidak bisa diubah");
          }
      }
  }
  EOF
  java Bangun.java
  ```
- **Hasil diharapkan:** `Pesanan[id=P1, pelanggan=Ani, item=[kopi, roti],
  catatan=-]`, `gagal: minimal satu item`, `item tidak bisa diubah`.
- **Gerbang 2:** Kalau mentee tidak yakin kenapa `catatan` bernilai `-`: minta
  ia menunjuk nilai bawaan di `Builder` dan menjelaskan apa bedanya dengan `null`.
