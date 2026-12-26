# K1. Peta level tes: apa yang nyata, apa yang di-mock, kapan dipilih [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tidak ada satu "tes" yang menjawab semua pertanyaan. Ada lima level, dan
  tiap level punya bagian yang **nyata** dan bagian yang **di-mock** (diganti objek
  pengganti). Semakin banyak yang nyata, semakin besar kepercayaanmu, tetapi tes makin
  lambat, makin mahal dirawat, dan makin sulit dicari penyebab gagalnya. Itu isi
  piramida: banyak tes murah di bawah, sedikit tes mahal di atas.

  | Level | Yang nyata | Yang di-mock | Menjawab |
  |---|---|---|---|
  | Unit service | logika service | repository, outbound | aturan bisnis benar? |
  | Unit controller (slice web) | routing, JSON, validasi, error | service | kontrak HTTP benar? |
  | Unit repository (slice data) | query, constraint, DB nyata (container) | tidak ada | SQL dan skema benar? |
  | Integration | semua layer, DB nyata | hanya outbound | layer bekerja bersama? |
  | Automation API | service jalan di Compose, dipanggil via HTTP | tidak ada (atau stub outbound) | rilisan memenuhi kontrak? |

  Catatan: "outbound" di tabel ini berarti pihak luar HTTP (WireMock di 5-05). Outbound Kafka tidak di-mock di integration test: ia memakai broker nyata (Testcontainers), lihat 7-07.
- **Mekanisme:** Aturan memilih level: tanya "bug macam apa yang ingin saya tangkap?"
  Bug rumus atau aturan di service: unit service. Bug kontrak HTTP (status, bentuk JSON,
  validasi): slice controller. Bug query atau skema: slice repository. Bug sambungan
  antar layer (transaksi, mapping, konfigurasi): integration. Bug yang hanya muncul di
  service sungguhan (konfigurasi produksi, image, jaringan): automation API. Satu
  catatan penting: **mock repository tidak menguji SQL.** Kalau tes memakai repository
  palsu, query yang salah tidak akan pernah ketahuan. Itu sebabnya "unit test
  repository" memakai database nyata. Modul ini mengajarkan alat dasarnya di level
  paling bawah. Kelas `HitungOrder` murni, jadi tidak ada yang perlu di-mock.
- **Analogi:** Memeriksa mobil. Cek mur satu per satu itu cepat dan murah (unit). Menyalakan
  mesin di bengkel butuh persiapan (integration). Uji jalan di jalan sungguhan paling
  lama dan paling mahal, tetapi hanya itu yang memperlihatkan bunyi aneh di tikungan
  (automation). Analogi ini berhenti di sini: mobil tidak punya tes yang dijalankan
  ulang ratusan kali sehari.
- **Contoh konkret:** Aturan "subtotal 500.000 ke atas dapat 5%" salah di batasnya.
  Unit test pada `HitungOrder` menangkapnya dalam satu milidetik. Test integration
  menangkapnya juga, tetapi butuh detik untuk menyalakan konteks Spring dan hasil gagalnya
  jauh lebih sulit dibaca. Mengejar bug ini di automation API membuang waktu.
- **Salah kaprah umum:** (1) "Tes yang paling nyata paling bagus, jadi semuanya
  integration saja." Suite jadi lambat, dijalankan jarang, dan satu gagal tidak
  menunjukkan baris mana. (2) "Mock semuanya supaya cepat." Mock yang terlalu banyak
  menguji mock itu sendiri, dan SQL tidak teruji. (3) "Unit test artinya satu method satu
  tes." Unit artinya satu **perilaku** yang bisa diuji terpisah dari yang lain.
- **Pendalaman:** [S] bentuk lain selain piramida (trophy: lebih banyak integration).
  Yang tetap sama: pilih level dari jenis bug.

## Studi kasus (dipakai di halaman materi)
Tes service (hijau) tidak melihat bentuk JSON. Refactor membuang `@JsonProperty`, respons
berisi `totalBayar`, aplikasi ponsel membaca `total_bayar`. Tes slice web (`@WebMvcTest`,
service di-mock) gagal pada `$.total_bayar`, lulus setelah anotasi dipasang lagi. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pilih level tes paling murah yang pasti menangkap tiap bug ini, dan jelaskan kenapa level
  yang lebih murah tidak cukup. (a) Dua akun bisa tersimpan dengan nomor HP yang sama. (b) Pesanan
  tetap tersimpan walau pengurangan stok gagal. (c) Semua tes hijau, tetapi service gagal start di
  server karena nama environment variable di berkas Compose salah ketik.
- **Pertanyaan varian:** Rekanmu menguji aturan poin loyalti lewat 30 skenario automation API. Apa yang kamu
  pindahkan, ke mana, dan apa yang kamu sisakan di level atas?
- **Kriteria tuntas:** (a) unit repository (slice data): yang dijaga adalah constraint di skema, mock
  repository tidak punya constraint. (b) integration: transaksi adalah sambungan service dan database,
  unit service dengan mock tidak punya rollback. (c) automation API atau smoke test terhadap deploy
  Compose: tes di dalam build memakai konfigurasi tes, bukan berkas Compose itu. Varian: kombinasi
  aturan pindah ke unit service; sisakan satu atau dua skenario di atas untuk membuktikan sambungan
  dan kontrak.
- **Jawaban keliru yang lazim:** "(a) cukup cek di service dengan mock repository." "Semua cukup integration test."
  (Lambat, sulit dilacak, dan (c) tetap lolos.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua tes memeriksa hal yang sama: total pesanan
  tanpa diskon. Satu memakai `new HitungOrder()` langsung. Satu lagi menyalakan konteks
  Spring dulu. Berapa kali lebih lambat tes kedua, kira-kira?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K1CepatTest.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;

  import java.math.BigDecimal;
  import java.util.List;
  import lab.idp.toko.HitungOrder;
  import lab.idp.toko.HitungOrder.Item;
  import org.junit.jupiter.api.Test;

  class K1CepatTest {

      @Test
      void totalTanpaDiskon() {
          var total = new HitungOrder().total(List.of(new Item("A", new BigDecimal("1000.00"), 2)));
          assertThat(total).isEqualByComparingTo("2000.00");
      }
  }
  EOF
  ```
  ```
  cat > src/test/java/lab/idp/latihan/K1LambatTest.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;

  import java.math.BigDecimal;
  import java.util.List;
  import lab.idp.toko.HitungOrder;
  import lab.idp.toko.HitungOrder.Item;
  import org.junit.jupiter.api.Test;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.boot.test.context.SpringBootTest;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;

  @SpringBootTest(classes = K1LambatTest.Konfigurasi.class)
  class K1LambatTest {

      @Configuration
      static class Konfigurasi {
          @Bean
          HitungOrder hitungOrder() {
              return new HitungOrder();
          }
      }

      @Autowired
      HitungOrder hitung;

      @Test
      void totalTanpaDiskon() {
          var total = hitung.total(List.of(new Item("A", new BigDecimal("1000.00"), 2)));
          assertThat(total).isEqualByComparingTo("2000.00");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest='K1*' 2>&1 | grep -E "Tests run:.*K1|BUILD"
  ```
- **Hasil diharapkan:** Dua baris `Tests run: 1, Failures: 0 ... -- in lab.idp.latihan.K1...`
  dan `BUILD SUCCESS`. Waktu `K1CepatTest` kurang lebih satu milidetik atau kurang.
  Waktu `K1LambatTest` kurang lebih satu sampai dua detik. Angkamu bisa berbeda
  (mesin, cache), tetapi selisihnya ratusan sampai ribuan kali. Isi tesnya identik. Bedanya
  hanya biaya menyalakan container. (`@SpringBootTest` dibahas di 5-05.)
- **Gerbang 2:** Kalau mentee heran kenapa waktunya beda padahal isinya sama: waktu
  itu bukan untuk menghitung total, tetapi untuk menyalakan konteks. Di aplikasi
  sungguhan (puluhan bean, database) selisihnya jauh lebih besar. Itu alasan piramida.
