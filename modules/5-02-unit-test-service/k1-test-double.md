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

## Studi kasus (dipakai di halaman materi)
`LayananIuran.bayar` mengirim kuitansi di dua tempat. Tes state (`lunas` true) hijau. `verify`
satu panggilan gagal: `Wanted 1 time ... But was 2 times`. Sesudah email dikirim di satu tempat,
state dan `verify` lulus. Dijalankan di lab; cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `LayananKartu.daftar(nama)` punya empat kolaborator: `Auditor` (wajib di
  konstruktor, tidak dipakai jalur ini), `Kuota.sisa()` (ditanya boleh daftar atau tidak),
  `AnggotaRepo.simpan(a)`, dan `Pencetak.cetak(nomor)` (mengirim perintah ke mesin cetak). Untuk
  tes "daftar berhasil", pilih jenis double tiap kolaborator dan sebut apa yang kamu periksa.
- **Pertanyaan varian:** Aturan baru: `Kurs.ambil("USD")` berbayar per panggilan, jadi satu
  transaksi hanya boleh memanggilnya sekali. Tes sekarang men-stub kurs dan hanya memeriksa total
  rupiah. Cukupkah? Apa yang kamu ubah, dan kenapa ini beda dari pertanyaan data biasa?
- **Kriteria tuntas:** `Auditor`: dummy. `Kuota`: stub, tanpa `verify`. `AnggotaRepo`: fake lalu
  baca isinya (state), atau mock dengan captor. `Pencetak`: spy atau mock, diperiksa dipanggil
  sekali dengan nomor yang benar (interaksi). Varian: tidak cukup, total tetap benar walau kurs
  diambil tiga kali. Tambah `verify(kurs, times(1)).ambil("USD")`: di sini jumlah panggilan adalah
  perilaku ke luar (biaya), bukan sekadar cara mencari data.
- **Jawaban keliru yang lazim:** "Semuanya mock lalu di-verify semua." (Mengunci hal yang tidak
  penting dan tidak membedakan tugas tiap double.)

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
