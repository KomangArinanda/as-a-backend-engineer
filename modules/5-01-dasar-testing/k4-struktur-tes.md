# K4. Struktur tes: Given/When/Then, satu perilaku per tes, dan test data builder [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes yang baik bisa dibaca seperti spesifikasi. Pola **Given/When/Then**
  (siapkan, jalankan, tegaskan) memberi tiga bagian yang jelas: Given adalah keadaan
  awal, When satu aksi yang diuji, Then hasil yang diharapkan. Satu tes menguji **satu
  perilaku**, dan namanya menyebut perilaku itu, bukan nama method. Tes menguji
  **perilaku yang terlihat dari luar**, bukan cara kode bekerja di dalam.
- **Mekanisme:** Beri tiga bagian itu jarak (baris kosong atau komentar `// Given`).
  Nama tes: `subtotalBatasLimaPersenMendapatDiskon` lebih baik dari `testTotal2`. Kalau
  kamu butuh kata "dan" di nama tes, kemungkinan itu dua tes. Kalau tes gagal, namanya
  harus sudah memberi tahu apa yang rusak. **Perilaku, bukan implementasi:** tes memanggil
  method publik dan memeriksa hasil atau efek yang terlihat. Ia tidak memeriksa method
  privat, urutan pemanggilan internal, atau berapa kali sebuah helper dipanggil. Kalau
  kamu merombak isi method tanpa mengubah hasilnya, tes tidak boleh pecah. Bila pecah,
  tesnya terikat ke implementasi. **Test data builder** adalah kelas kecil (di folder tes)
  yang membuat objek dengan nilai bawaan masuk akal. Tes hanya menyebut nilai yang
  penting bagi perilakunya, sisanya diisi builder. Hasilnya tes pendek dan titik
  pentingnya terlihat.
- **Analogi:** Resep praktikum: "bahan awal, tindakan, hasil yang diamati". Orang lain
  bisa mengulang tanpa bertanya. Analogi ini berhenti di sini: resep tidak punya
  aturan "satu praktikum satu percobaan", sedangkan tes butuh itu supaya pesan gagalnya
  menunjuk satu penyebab.
- **Contoh konkret:** `batasDiskonLimaPersen`: Given satu item 250.000 kali 2, When
  `total(order)`, Then `475.000,00`. Kalau besok `total` dipecah jadi tiga method
  privat, tes tetap lulus karena yang ia periksa adalah angkanya.
- **Salah kaprah umum:** (1) "Satu tes boleh punya banyak assert asal rapi." Banyak
  assert untuk **satu** perilaku boleh (mis. status dan pesan sebuah error). Banyak
  perilaku dalam satu tes, jangan: yang pertama gagal menutupi yang lain. (2) "Tes yang
  tahu isi method itu lebih teliti." Justru rapuh: setiap refactor memecahkannya
  tanpa ada bug. (3) "Builder itu berlebihan." Untuk objek dengan banyak field, builder
  membuat tiap tes menyebut hanya yang penting.
- **Pendalaman:** [S] `@DisplayName` untuk nama panjang berbahasa manusia. [B] Object
  Mother, dan kapan builder tidak cukup.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes `testTotal` membuat tiga order, memanggil `total` pada masing-masing,
  dan punya enam assert untuk tiga skenario berbeda. Gagal di assert ke-4. Apa yang tidak
  kamu ketahui dari kegagalan itu, dan bagaimana kamu memecahnya? Lalu: rekanmu merombak
  `HitungOrder` (mengganti loop dengan stream). Hasil hitung tetap sama, tetapi tiga tes
  pecah. Apa yang salah pada tes itu?
- **Pertanyaan varian:** Kapan assert berganda di satu tes masih masuk akal?
- **Kriteria tuntas:** Assert 5 dan 6 (dan skenario berikutnya) tidak pernah dijalankan
  setelah yang ke-4 gagal, dan namanya tidak menunjukkan skenario mana yang rusak. Pecah
  jadi tiga tes (atau satu tes parameter, K5) dengan nama perilaku. Tes yang pecah karena
  refactor yang tidak mengubah hasil terikat pada implementasi (memeriksa urutan atau
  internal), bukan perilaku. Varian: beberapa assert untuk satu perilaku, mis. tipe
  exception dan pesannya.
- **Jawaban keliru yang lazim:** "Tambahkan komentar di tiap assert." (Pesan gagal tetap
  tidak menunjuk skenario.) "Itu bukan masalah, tinggal diperbaiki tesnya setelah
  refactor." (Itu biaya perawatan yang terus berulang.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua tes di bawah memakai builder. Kalau besok
  `HitungOrder.Item` mendapat field baru `kategori`, berapa tes yang harus kamu ubah
  kalau hanya `OrderBuilder` yang membuat `Item`? Kalau tiap tes memanggil `new Item(...)`?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K4Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;

  import java.math.BigDecimal;
  import java.util.ArrayList;
  import java.util.List;
  import lab.idp.toko.HitungOrder;
  import lab.idp.toko.HitungOrder.Item;
  import org.junit.jupiter.api.DisplayName;
  import org.junit.jupiter.api.Test;

  class K4Test {

      /** Test data builder: nilai bawaan masuk akal, tes hanya menyebut yang penting. */
      static class OrderBuilder {
          private final List<Item> items = new ArrayList<>();

          OrderBuilder denganItem(String harga, int jumlah) {
              items.add(new Item("SKU-" + (items.size() + 1), new BigDecimal(harga), jumlah));
              return this;
          }

          List<Item> bangun() {
              return items.isEmpty() ? List.of(new Item("SKU-1", new BigDecimal("1000.00"), 1)) : items;
          }
      }

      private final HitungOrder hitung = new HitungOrder();

      @Test
      @DisplayName("subtotal 500.000 tepat mendapat diskon 5%, jadi total 475.000")
      void batasDiskonLimaPersen() {
          // Given: satu item senilai tepat di batas
          var order = new OrderBuilder().denganItem("250000.00", 2).bangun();

          // When
          var total = hitung.total(order);

          // Then
          assertThat(total).isEqualByComparingTo("475000.00");
      }

      @Test
      @DisplayName("order kecil tanpa diskon: total sama dengan subtotal")
      void tanpaDiskon() {
          var order = new OrderBuilder().bangun();

          var total = hitung.total(order);

          assertThat(total).isEqualByComparingTo(hitung.subtotal(order));
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K4Test 2>&1 | grep -E "Tests run:|BUILD"
  ```
  Lalu ubah satu angka di `batasDiskonLimaPersen` (mis. `475000.00` jadi `480000.00`),
  jalankan lagi, dan baca pesan gagalnya. Kembalikan angkanya.
- **Hasil diharapkan:** `Tests run: 2, Failures: 0` dan `BUILD SUCCESS`. Setelah angka
  diubah: satu kegagalan `K4Test.batasDiskonLimaPersen` dengan
  `expected: 480000.00` dan `but was: 475000.00` (susunan kalimat bisa sedikit berbeda
  antar versi library). Nama method di pesan sudah cukup menunjuk perilaku yang rusak.
- **Gerbang 2:** Kalau mentee menganggap Given/When/Then hanya komentar: tanyakan
  apa yang akan ia ubah di tes kalau perilaku When-nya berubah. Bagian mana yang
  bergeser, dan apakah Then yang lain ikut. Nama tes menceritakan perilaku, bukan
  isi method.
