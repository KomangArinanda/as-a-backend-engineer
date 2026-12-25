# K1. Test double: dummy, stub, spy, fake, mock, dan tes state vs interaksi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `OrderService` memanggil repository dan layanan pembayaran. Di tes service
  kita tidak mau database dan HTTP sungguhan: lambat, tidak deterministik, dan tidak
  menjawab pertanyaan kita ("aturan bisnisnya benar?"). Jadi kita ganti keduanya dengan
  **test double**: objek tiruan yang memenuhi interface yang sama. Level tesnya: **unit
  service**. Yang nyata: logika `OrderService` (dan `HitungOrder`). Yang di-mock: repository
  dan `PaymentClient`. Menjawab: aturan bisnis.
- **Mekanisme:** Ada lima jenis, dan kata "mock" sering dipakai untuk semuanya.
  (1) **Dummy**: mengisi parameter, tidak pernah dipakai (`null`). (2) **Stub**: jawaban
  tetap untuk pertanyaan ("stok A? sepuluh"). (3) **Spy**: ikut bekerja sambil mencatat
  siapa memanggil apa. (4) **Fake**: implementasi sungguhan yang disederhanakan, mis.
  repository di `HashMap`. (5) **Mock**: objek yang kamu program dan kamu periksa
  interaksinya. Di Mockito, satu `mock()` bisa jadi stub (`when`) dan spy (`verify`).
  Dua gaya tes: **tes state** memeriksa hasil akhir (nilai balik, status, isi fake).
  **Tes interaksi** memeriksa apa yang dipanggil (`verify`). Pegangannya: kalau hasil
  bisa diamati, pakai state. Pakai interaksi untuk efek samping ke luar yang tidak
  punya hasil yang bisa dibaca, seperti "uang ditarik sebesar total" atau "refund dikirim".
  Pertanyaan ke kolaborator (`cariById`, `stok`) di-stub, jangan di-verify.
- **Analogi:** Pemeran pengganti di film. Ada yang hanya berdiri di latar (dummy), ada yang
  mengucapkan satu kalimat tetap (stub), ada yang mencatat adegan (spy). Analogi ini
  berhenti di satu titik: pemeran pengganti tidak pernah protes kalau naskahnya salah,
  sedangkan mock dengan strict stubs akan protes (K2).
- **Contoh konkret:** Lihat hands-on: satu skenario (`buat` lalu `bayar`) ditulis dengan
  fake (state), spy tulis tangan (interaksi), dan mock Mockito (dua peran sekaligus).
- **Salah kaprah umum:** (1) "Mock dan stub sama saja." Stub menjawab, mock juga
  diperiksa panggilannya. Mencampur keduanya membuat tes mengunci hal yang tidak penting.
  (2) "Verify semua panggilan supaya tes lengkap." Tes jadi mengunci implementasi (K4).
  (3) "Fake itu mock yang malas." Fake punya perilaku sungguhan, jadi ia perlu dirawat.
- **Pendalaman:** [S] `@Spy` membungkus objek nyata, dan untuknya pakai `doReturn().when()`.
  [B] Contract test supaya fake dan implementasi asli berperilaku sama.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menguji `bayar`. Tentukan mana yang cocok dengan tes state dan mana
  dengan tes interaksi: (a) "status pesanan jadi DIBAYAR", (b) "payment ditarik sebesar total
  475.000". Lalu: kenapa `verify(repo).cariById(7)` hampir selalu tes yang buruk?
- **Pertanyaan varian:** Rekanmu mengganti repository mock dengan fake `HashMap`, dan tes
  `buat` tetap hijau tanpa satu pun `verify`. Apa yang ia dapat, dan apa risiko fake?
- **Kriteria tuntas:** (a) state: status adalah hasil yang bisa dibaca dari objek.
  (b) interaksi: tidak ada hasil yang bisa dibaca, efeknya terjadi di luar (payment), jadi
  yang diperiksa adalah panggilannya beserta argumen. `cariById` adalah pertanyaan:
  kalau tidak dipanggil, tes sudah gagal lewat hasilnya, jadi verify-nya berlebihan dan
  mengunci cara service mencari data. Varian: tes jadi tidak peka terhadap cara
  service memanggil repository (lebih tahan refactor), tetapi fake bisa menyimpang dari
  repository asli dan harus dirawat.
- **Jawaban keliru yang lazim:** "Selalu pakai mock karena itu standar." (Tidak:
  pilihan jenis mengikuti apa yang ingin dibuktikan.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dari tiga tes di `K1Test`, mana tes state dan mana
  tes interaksi? Apakah ketiganya lulus? Apa yang terjadi kalau tes pertama (dummy `null`)
  memanggil `service.bayar(...)`?
- **Perintah:** (di `~/labs/spring/5-02`, setelah Persiapan di `index.md`)
  ```
  cat > src/test/java/lab/idp/latihan/K1Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.mockito.ArgumentMatchers.anyLong;
  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.Mockito.mock;
  import static org.mockito.Mockito.verify;
  import static org.mockito.Mockito.when;

  import java.math.BigDecimal;
  import java.time.Clock;
  import java.time.Instant;
  import java.time.ZoneOffset;
  import java.util.ArrayList;
  import java.util.HashMap;
  import java.util.List;
  import java.util.Map;
  import java.util.Optional;

  import lab.idp.toko.HitungOrder;
  import lab.idp.toko.HitungOrder.Item;
  import lab.idp.toko.OrderRepository;
  import lab.idp.toko.OrderService;
  import lab.idp.toko.PaymentClient;
  import lab.idp.toko.Pesanan;
  import org.junit.jupiter.api.BeforeEach;
  import org.junit.jupiter.api.Test;

  class K1Test {

      /** FAKE: implementasi sungguhan yang disederhanakan (memori, bukan database). */
      static class RepoFake implements OrderRepository {
          final Map<Long, Pesanan> data = new HashMap<>();
          final Map<String, Integer> stok = new HashMap<>();
          long urut = 0;

          public Pesanan simpan(Pesanan p) {
              if (p.getId() == null) p.setId(++urut);
              data.put(p.getId(), p);
              return p;
          }
          public Optional<Pesanan> cariById(long id) { return Optional.ofNullable(data.get(id)); }
          public int stok(String kode) { return stok.getOrDefault(kode, 0); }
          public void ubahStok(String kode, int selisih) { stok.merge(kode, selisih, Integer::sum); }
          public List<Pesanan> cariBaruSebelum(Instant batas) { return List.of(); }
      }

      /** STUB: jawaban tetap, tidak peduli siapa yang bertanya. Dasar untuk spy di bawah. */
      static class PaymentStub implements PaymentClient {
          public String charge(long id, BigDecimal jumlah) { return "REF-TETAP"; }
          public void refund(String referensi) { }
      }

      /** SPY tulis tangan: ikut bekerja, sambil mencatat apa yang dipanggil. */
      static class PaymentSpy extends PaymentStub {
          final List<String> panggilan = new ArrayList<>();
          @Override public String charge(long id, BigDecimal jumlah) {
              panggilan.add("charge " + id + " " + jumlah);
              return super.charge(id, jumlah);
          }
      }

      RepoFake repo;
      Clock jam = Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC);
      List<Item> dua = List.of(new Item("A", new BigDecimal("250000"), 2));

      @BeforeEach
      void siap() {
          repo = new RepoFake();
          repo.stok.put("A", 10);
      }

      @Test
      void dummyDanFake_buatMengurangiStok_tesState() {
          // payment = null adalah DUMMY: ada hanya untuk memenuhi parameter, tidak boleh dipakai
          var service = new OrderService(repo, null, new HitungOrder(), jam);

          var pesanan = service.buat("budi", dua);

          assertThat(repo.stok("A")).isEqualTo(8);                       // state: hasil akhir
          assertThat(repo.data).containsKey(pesanan.getId());
          assertThat(pesanan.getTotal()).isEqualByComparingTo("475000");
      }

      @Test
      void spy_bayarMenarikTotal_tesInteraksi() {
          var spy = new PaymentSpy();
          var service = new OrderService(repo, spy, new HitungOrder(), jam);
          var id = service.buat("budi", dua).getId();

          service.bayar(id);

          assertThat(spy.panggilan).containsExactly("charge 1 475000.00");  // interaksi: apa yang dipanggil
          assertThat(repo.data.get(id).getStatus()).isEqualTo(Pesanan.Status.DIBAYAR);
      }

      @Test
      void mock_menjadiStubSekaligusSpy() {
          var payment = mock(PaymentClient.class);
          when(payment.charge(anyLong(), any())).thenReturn("REF-MOCK");   // peran stub
          var service = new OrderService(repo, payment, new HitungOrder(), jam);
          var id = service.buat("budi", dua).getId();

          service.bayar(id);

          verify(payment).charge(id, new BigDecimal("475000.00")); // peran spy
          assertThat(repo.data.get(id).getReferensiBayar()).isEqualTo("REF-MOCK");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K1Test 2>&1 | grep -E "Tests run:|BUILD"
  ```
  Lalu coba satu hal: di tes pertama tambahkan baris `service.bayar(pesanan.getId());`
  dan jalankan lagi.
- **Hasil diharapkan:** Mula-mula `Tests run: 3, Failures: 0, Errors: 0` dan `BUILD SUCCESS`.
  Setelah baris tambahan, tes pertama **error** dengan `NullPointerException ... because
  "this.payment" is null`: dummy memang tidak boleh dipakai. Hapus lagi baris itu.
  Peringatan soal `Mockito is currently self-attaching` dan `Java agent has been loaded
  dynamically` bisa muncul. Itu peringatan JVM, bukan kegagalan tes.
- **Gerbang 2:** Kalau mentee menyebut semua tes di sini "pakai mock": minta ia menunjuk
  baris yang membuat tiap tes berbeda (fake, spy tulis tangan, `mock()`).
