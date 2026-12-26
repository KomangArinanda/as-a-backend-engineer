# K4. Desain yang mudah diuji, dan kapan mock berlebihan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Mudah tidaknya sebuah kelas diuji hampir seluruhnya ditentukan cara ia
  menerima dependency, bukan oleh Mockito. Dan alat yang kuat gampang dipakai berlebihan:
  tes yang penuh mock sering hanya membuktikan bahwa mock bekerja sesuai programmu.
- **Mekanisme:** Tiga kebiasaan desain. (1) **Constructor injection** (4-01 K1): dependency
  masuk lewat konstruktor, jadi tes cukup `new OrderService(repo, payment, hitung, jam)`.
  (2) **Batas ke luar lewat interface**: `OrderRepository` dan `PaymentClient` adalah
  interface milik kita, jadi mock-nya jelas dan stabil. Jangan menyebar tipe library
  (client HTTP, `EntityManager`) ke service. (3) **Inject `Clock`** (5-01 K5): waktu menjadi
  masukan, `Clock.fixed(...)` di tes. Kapan mock **berlebihan**: (a) mock tipe milik sendiri
  yang murni dan cepat, seperti `HitungOrder`: pakai yang asli, karena ia justru logika yang
  ingin kamu uji; (b) mock value object (`Item`, `BigDecimal`), cukup buat nilainya;
  (c) tes yang me-verify tiap panggilan internal, sehingga refactor yang aman membuatnya
  merah; (d) mock yang di-stub lalu hasil stub itu yang di-assert. Aturan praktis: mock hanya
  **batas** (I/O dan layanan luar), dan assert **perilaku yang terlihat dari luar**:
  nilai balik, status akhir, efek ke batas.
- **Analogi:** Cetakan kue yang dibuat sesuai kue. Kalau kamu menguji cetakan dengan adonan
  tiruan, kamu tahu cetakan itu muat adonan tiruan. Analogi ini berhenti di satu titik:
  kadang adonan tiruan memang perlu, untuk bahan yang mahal atau berbahaya (batas luar).
- **Contoh konkret:** `K4Test` punya dua tes yang membuktikan hal sama (total 475.000): satu
  me-mock `HitungOrder`, satu memakai yang asli. Kita refactor `OrderService` tanpa mengubah
  perilaku, dan satu tes merah.
- **Salah kaprah umum:** (1) "Mock semua dependency supaya benar-benar unit." Unit itu
  perilaku, bukan satu kelas. (2) "Tes merah setelah refactor berarti refactor-nya salah."
  Kalau perilaku sama, yang salah tesnya. (3) "`@InjectMocks` bikin tes lebih ringkas."
  Ia menyembunyikan dependency yang jadi `null` (K2).
- **Pendalaman:** [S] Kelas dengan banyak dependency adalah sinyal untuk dipecah. [B] Test data
  builder untuk `Pesanan`.

## Studi kasus (dipakai di halaman materi)
`Pengingat.kirim` memakai `LocalTime.now()` untuk aturan jam 08.00-21.00. Tes yang sama lulus saat
JVM disetel ke jam 12 dan gagal pada jam 23 (`-Duser.timezone`). Sesudah `Clock` disuntik, empat
tes batas (07.59, 08.00, 20.59, 21.00) lulus. Dijalankan di lab; cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes `kirimUlang(tagihan)` me-mock `PenyusunPesan` (kelas milik tim, merangkai
  teks SMS dari data tagihan, tanpa I/O) dan `SmsClient`. Satu-satunya pemeriksaan:
  `verify(penyusun).susun(tagihan)`. Kalau nominal di teks SMS salah, apakah tes ini merah?
  Rencanakan ulang tesnya.
- **Pertanyaan varian:** `Undian.pilih(peserta)` membuat `new Random()` di dalam method, lalu
  mengirimi pemenangnya email. Tesnya kadang merah. Apa yang kamu ubah, dan apa yang tesmu tegaskan?
- **Kriteria tuntas:** Tidak merah: tes tidak melihat teks. `PenyusunPesan` pakai yang asli,
  `SmsClient` di-mock, `verify` teks atau tangkap dengan captor dan assert nominalnya. Varian: keacakan adalah masukan
  tersembunyi. Terima sumber pilihan lewat konstruktor (`Random` atau interface kecil milik
  sendiri), tes memberi pilihan yang pasti, lalu assert email terkirim ke peserta yang tepat.
- **Jawaban keliru yang lazim:** "Tambah `verify` untuk tiap method yang dipanggil penyusun."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Ketiga tes di `K4Test` lulus? Kalau `buat` diubah
  menghitung total lewat `subtotal` dan `diskon` (hasil sama, 475.000), tes mana yang merah?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K4Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.Mockito.mock;
  import static org.mockito.Mockito.verify;
  import static org.mockito.Mockito.when;

  import java.math.BigDecimal;
  import java.time.Clock;
  import java.time.Instant;
  import java.time.ZoneOffset;
  import java.util.List;

  import lab.idp.toko.HitungOrder;
  import lab.idp.toko.HitungOrder.Item;
  import lab.idp.toko.OrderRepository;
  import lab.idp.toko.OrderService;
  import lab.idp.toko.PaymentClient;
  import lab.idp.toko.Pesanan;
  import org.junit.jupiter.api.Test;
  import org.mockito.ArgumentCaptor;

  class K4Test {

      OrderRepository repo = mock(OrderRepository.class);
      PaymentClient payment = mock(PaymentClient.class);
      Clock jam = Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC);
      List<Item> dua = List.of(new Item("A", new BigDecimal("250000"), 2));

      @Test
      void overMock_totalDiambilDariMockHitungOrder() {
          var hitung = mock(HitungOrder.class);
          when(hitung.total(dua)).thenReturn(new BigDecimal("1.00"));
          when(repo.stok("A")).thenReturn(10);
          var service = new OrderService(repo, payment, hitung, jam);

          service.buat("budi", dua);

          var captor = ArgumentCaptor.forClass(Pesanan.class);
          verify(repo).simpan(captor.capture());
          assertThat(captor.getValue().getTotal()).isEqualByComparingTo("1.00");
          verify(hitung).total(dua);
      }

      @Test
      void perilaku_totalDihitungHitungOrderYangAsli() {
          when(repo.stok("A")).thenReturn(10);
          var service = new OrderService(repo, payment, new HitungOrder(), jam);

          service.buat("budi", dua);

          var captor = ArgumentCaptor.forClass(Pesanan.class);
          verify(repo).simpan(captor.capture());
          assertThat(captor.getValue().getTotal()).isEqualByComparingTo("475000");
      }

      @Test
      void clockDisuntik_waktuBuatTetap() {
          when(repo.stok("A")).thenReturn(10);
          var service = new OrderService(repo, payment, new HitungOrder(), jam);

          service.buat("budi", dua);

          var captor = ArgumentCaptor.forClass(Pesanan.class);
          verify(repo).simpan(captor.capture());
          assertThat(captor.getValue().getDibuatPada()).isEqualTo(Instant.parse("2026-03-01T10:00:00Z"));
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K4Test 2>&1 | grep -E "Tests run:|BUILD"
  cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli
  sed -i.bak 's/var total = hitung.total(items);/var total = hitung.subtotal(items).subtract(hitung.diskon(hitung.subtotal(items)));/' src/main/java/lab/idp/toko/OrderService.java
  ./mvnw test -Dtest=K4Test 2>&1 | grep -E "Tests run:|ERROR\]   K4|BUILD"
  cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java
  rm -f src/main/java/lab/idp/toko/*.bak
  ```
- **Hasil diharapkan:** Mula-mula `Tests run: 3, Failures: 0`. Setelah refactor yang tidak
  mengubah perilaku, **satu** tes error: `overMock_totalDiambilDariMockHitungOrder`
  (NPE karena `HitungOrder.subtotal` di mock mengembalikan `null`). Dua tes lain tetap hijau.
  Tes yang merah itu tidak menemukan bug apa pun: ia hanya mengunci implementasi.
- **Gerbang 2:** Kalau mentee menambah stub `subtotal` dan `diskon` ke tes yang merah: tanya
  "sekarang tes ini membuktikan apa selain isi stubmu?"
