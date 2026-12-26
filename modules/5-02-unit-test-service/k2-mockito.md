# K2. Mockito: mock, stubbing, verify, ArgumentCaptor, dan strict stubs [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Mockito membuat tiruan dari interface (atau kelas) saat tes berjalan. Kamu
  memprogramnya (`when(...).thenReturn(...)`), menjalankan kode, lalu memeriksa panggilan
  (`verify`). Starter test sudah membawa Mockito, jadi tidak ada dependency baru.
- **Mekanisme:** `@ExtendWith(MockitoExtension.class)` membuat dan mereset mock tiap tes.
  `@Mock` membuat tiruan. `@InjectMocks` membuat objek yang diuji dan mengisinya dengan
  mock: ia memakai konstruktor terbesar, dan parameter yang tidak punya mock **diisi
  `null`** tanpa peringatan. Maka untuk `OrderService` (yang butuh `HitungOrder` dan
  `Clock`) lebih aman memanggil `new` sendiri di `@BeforeEach`. Stubbing:
  `when(x.f(a)).thenReturn(r)`, `thenThrow(e)`, `thenAnswer(...)` (jawaban dihitung dari
  argumen). Tanpa stubbing, mock mengembalikan nilai kosong (`null`, `0`, `Optional.empty()`).
  Verifikasi: `verify(x).f(a)` (tepat satu kali), `never()`, `times(n)`, `verifyNoInteractions`.
  Matcher (`any()`, `anyLong()`) harus dipakai untuk **semua** argumen sebuah panggilan atau
  tidak sama sekali (nilai tertentu dibungkus `eq(x)`). `never()` hanya menolak panggilan
  yang cocok dengan argumen itu. **ArgumentCaptor** menangkap argumen yang diteruskan ke mock, supaya
  kamu bisa meng-assert isinya dengan AssertJ. Hati-hati: objek yang ditangkap adalah
  referensi yang sama, jadi kalau service mengubahnya sesudah itu, kamu melihat keadaan akhir.
  **Strict stubs** (default di extension): stubbing yang tidak terpakai membuat tes gagal
  (`UnnecessaryStubbingException`), dan memanggil method yang di-stub dengan argumen lain
  membuat tes gagal (`PotentialStubbingProblem`). Dua-duanya sinyal tes dan kode tidak sejalan.
- **Analogi:** Remote kontrol yang kamu isi dulu: tombol ini menjawab begini. Strict stubs
  seperti remote yang menolak tombol yang tidak pernah kamu tekan. Analogi ini berhenti di
  satu titik: mock tidak tahu apa yang masuk akal, ia hanya tahu apa yang kamu programkan.
- **Contoh konkret:** `K2Test` mencoba empat hal: `@InjectMocks` yang mengisi `null`,
  captor, stub yang tidak terpakai (gagal, sengaja), dan argumen yang berbeda (pesan yang kamu
  baca).
- **Salah kaprah umum:** (1) "`@InjectMocks` mengisi semua dependency." Hanya yang punya
  mock. (2) "`UnnecessaryStubbingException` mengganggu, matikan saja dengan `lenient()`."
  Biasanya ia menunjuk stub yang tidak perlu atau kode yang tidak lagi dipanggil. Hapus stubnya.
  (3) "`verify(x).f(any())` cukup." Ia hanya membuktikan f dipanggil, bukan dengan argumen benar.
- **Pendalaman:** [S] `@Spy`, `@Captor`, `lenient()` untuk stub bersama di `@BeforeEach`.
  [S] Hasil asinkron (consumer, tugas latar): tes menunggu dengan Awaitility, bukan `sleep` (7-07).
  [B] `InOrder`, `mockStatic`.

## Studi kasus (dipakai di halaman materi)
Pengecekan `DaftarBlokir` hilang dari `kirim`. Tes yang merah (`Unnecessary stubbings detected`)
dibungkam dengan `lenient()`. Tes nomor terblokir dengan `verifyNoInteractions(sms)` menunjukkan
SMS tetap keluar. Sesudah pengecekan dipulihkan, dua tes lulus dengan strict stubs. Dijalankan di
lab; cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `ajukan(p)` memanggil `repo.simpan(p)` lalu baru `p.setStatus(DIAJUKAN)`, jadi
  status itu tidak pernah tersimpan (repository ini tidak menyimpan otomatis). Tes menangkap
  argumen `simpan` dengan captor, menegaskan statusnya `DIAJUKAN`, dan hijau. Kenapa hijau, dan
  bagaimana kamu menulis tes yang merah untuk bug ini?
- **Pertanyaan varian:** Sebuah tes mengirim ke beberapa nomor. Aturannya: nomor `0811` tidak boleh
  menerima teks apa pun, nomor lain boleh. Tes menulis `verify(sms, never()).kirim("0811", "Promo")`
  dan hijau, padahal `0811` menerima SMS berbunyi "Promo!". Kenapa, dan tulisan apa yang benar?
- **Kriteria tuntas:** Captor memegang rujukan objek yang sama, jadi assert melihat keadaan akhir.
  Catat status **saat dipanggil**, mis. `thenAnswer`/`doAnswer` yang menyalin
  `((Pengajuan) inv.getArgument(0)).getStatus()` ke variabel, lalu assert variabel itu. Varian:
  `never()` hanya menolak argumen yang persis itu. Pakai `never()).kirim(eq("0811"), any())`.
  `verifyNoInteractions` keliru di sini karena nomor lain memang harus dikirimi.
- **Jawaban keliru yang lazim:** "Captor menyimpan salinan, jadi statusnya pasti yang tersimpan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dari empat tes di `K2Test`, mana yang gagal, dan
  apa pesan gagalnya? Apa isi pesan NPE di tes `@InjectMocks`: apa yang bernilai `null`?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K2Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.assertj.core.api.Assertions.assertThatThrownBy;
  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.Mockito.verify;
  import static org.mockito.Mockito.when;

  import java.math.BigDecimal;
  import java.time.Clock;
  import java.time.Instant;
  import java.time.ZoneOffset;
  import java.util.List;
  import java.util.Optional;

  import lab.idp.toko.HitungOrder;
  import lab.idp.toko.HitungOrder.Item;
  import lab.idp.toko.OrderRepository;
  import lab.idp.toko.OrderService;
  import lab.idp.toko.PaymentClient;
  import lab.idp.toko.Pesanan;
  import org.junit.jupiter.api.Test;
  import org.junit.jupiter.api.extension.ExtendWith;
  import org.mockito.ArgumentCaptor;
  import org.mockito.InjectMocks;
  import org.mockito.exceptions.misusing.PotentialStubbingProblem;
  import org.mockito.Mock;
  import org.mockito.junit.jupiter.MockitoExtension;

  @ExtendWith(MockitoExtension.class)
  class K2Test {

      @Mock OrderRepository repo;
      @Mock PaymentClient payment;
      @InjectMocks OrderService service;   // lihat apa yang terjadi pada hitung dan clock

      Clock jam = Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC);
      List<Item> dua = List.of(new Item("A", new BigDecimal("250000"), 2));

      @Test
      void injectMocks_mengisiApaYangTidakAdaDenganNull() {
          assertThatThrownBy(() -> service.buat("budi", dua))
                  .isInstanceOf(NullPointerException.class)
                  .hasMessageContaining("hitung");
      }

      @Test
      void captor_menangkapArgumenYangDisimpan() {
          var sendiri = new OrderService(repo, payment, new HitungOrder(), jam);
          when(repo.stok("A")).thenReturn(10);
          when(repo.simpan(any(Pesanan.class)))
                  .thenAnswer(inv -> inv.getArgument(0));

          sendiri.buat("budi", dua);

          var captor = ArgumentCaptor.forClass(Pesanan.class);
          verify(repo).simpan(captor.capture());
          assertThat(captor.getValue().getStatus()).isEqualTo(Pesanan.Status.BARU);
          assertThat(captor.getValue().getTotal()).isEqualByComparingTo("475000");
          assertThat(captor.getValue().getDibuatPada()).isEqualTo(jam.instant());
      }

      @Test
      void stubTakTerpakai_dilaporkanStrictStubs() {
          when(repo.cariById(99)).thenReturn(Optional.empty());   // tidak pernah dipanggil
          assertThat(1 + 1).isEqualTo(2);
      }

      @Test
      void argumenBeda_dilaporkanStrictStubs() {
          var sendiri = new OrderService(repo, payment, new HitungOrder(), jam);
          when(repo.cariById(1)).thenReturn(Optional.empty());
          assertThatThrownBy(() -> sendiri.kirim(2))
                  .isInstanceOf(PotentialStubbingProblem.class)
                  .hasMessageContaining("Strict stubbing argument mismatch")
                  .satisfies(e -> System.out.println(e.getMessage()));
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K2Test 2>&1 | grep -E "Tests run:|Unnecessary|BUILD"
  ```
  Lalu baca pesan argumen beda secara utuh:
  ```
  ./mvnw test -Dtest='K2Test#argumenBeda*' 2>&1 | sed -n '/Strict stubbing/,/Typically/p'
  ```
- **Hasil diharapkan:** `Tests run: 4, Failures: 0, Errors: 1`. Yang gagal hanya
  `stubTakTerpakai_dilaporkanStrictStubs`, dengan `UnnecessaryStubbingException` dan baris
  `-> at lab.idp.latihan.K2Test.stubTakTerpakai...` yang menunjuk stub itu. Tes `@InjectMocks`
  **lulus** karena NPE-nya yang diharapkan: pesannya menyebut `"this.hitung" is null`.
  Tes argumen beda lulus: pesan aslinya berawal `Strict stubbing argument mismatch` dan
  menunjukkan `repo.cariById(2L)` dipanggil padahal stub untuk `1L`. Tes merah itu sengaja.
  Hapus method `stubTakTerpakai_dilaporkanStrictStubs` setelah kamu membaca pesannya.
- **Gerbang 2:** Kalau mentee ingin mematikan strict stubs: tanya "apa yang kamu tahu
  tentang kode kalau stub ini tidak terpakai?"
