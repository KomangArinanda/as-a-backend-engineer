# K3. Menguji aturan bisnis OrderService: jalur sukses, gagal, dan tepi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Nilai tes service ada di aturan bisnis: hitung total, transisi status yang
  sah, stok atau pembayaran yang gagal. Jalur gagal sama pentingnya dengan jalur sukses,
  karena di sanalah uang dan stok bocor. Satu tes membuktikan satu perilaku.
- **Mekanisme:** Bagi `OrderService` per perilaku: `buat`, `bayar`, `kirim`, `batal`,
  `batalkanKedaluwarsa`. Per perilaku, daftar tiga hal. (1) **Sukses**: hasil dan efek
  keluar (stok dikurangi, pesanan disimpan). (2) **Penolakan**: input atau keadaan yang tidak
  sah. Tegaskan jenis exception **dan** pesannya, lalu pastikan **tidak ada efek samping**
  (`never()` untuk `simpan` dan `ubahStok`). (3) **Kegagalan kolaborator**: payment menolak.
  Di `bayar`, penolakan memicu **kompensasi**: stok dikembalikan dan status `GAGAL_BAYAR`.
  Error yang tidak dikenal (mis. timeout) sengaja **tidak** dikompensasi, karena uang mungkin
  sudah ditarik. Tes menegaskan itu juga. Titik tepi: stok pas sama dengan jumlah (diterima),
  kurang satu (ditolak), item kedua yang kurang (item pertama tidak boleh sudah dikurangi),
  transisi dari tiap status yang tidak sah. Transisi yang sah:
  BARU ke DIBAYAR, DIBAYAR ke DIKIRIM, BARU atau DIBAYAR ke DIBATALKAN.
  Nama tes menyebut perilaku, dan Given/When/Then tetap berlaku (5-01). Transaksi database
  tidak ikut diuji di sini: ia milik 4-08 dan integration test.
- **Analogi:** Petugas kasir yang diuji dengan kejadian ganjil: kartu ditolak, barang habis,
  struk dibatalkan setelah dibayar. Uji jalur lancar saja tidak cukup untuk mempercayainya.
  Analogi ini berhenti di satu titik: kasir punya akal sehat, kode tidak.
- **Contoh konkret:** `K3Test` menguji `bayar` di tiga jalur: sukses, ditolak (kompensasi), dan
  dua kali bayar. Lalu kita rusak kompensasinya dan membaca pesan gagal `verify`.
- **Salah kaprah umum:** (1) "Jalur sukses sudah cukup, error itu jarang." Error justru
  tempat bug mahal. (2) "Cukup `assertThatThrownBy(...).isInstanceOf(...)`." Tanpa pesan
  dan tanpa cek efek samping, tes bisa lulus karena exception yang salah. (3) "Kompensasi
  itu urusan database." Aturan memanggilnya ada di service, dan tes service yang menjaganya.
- **Pendalaman:** [S] Tes bersarang `@Nested` per method service. [B] Tes berbasis properti.

## Studi kasus (dipakai di halaman materi)
`tukar` memotong poin sebelum mengecek stok hadiah. Tes yang hanya memeriksa exception dan pesan
hijau; `verify(poin, never()).kurangi(anyString(), anyInt())` merah (`Never wanted here`). Sesudah
syarat dicek dulu, tes lulus. Aturan `tarik` saldo dicoba dengan 49999, 50000, 50001, dan 0.
Dijalankan di lab; cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `perpanjang(pinjaman)` di perpustakaan: hanya untuk status `AKTIF`, paling lambat
  pada hari jatuh tempo, maksimal dua kali. Kalau sah: jatuh tempo mundur, disimpan, dan anggota
  dikirimi pemberitahuan. Daftar tes yang kamu tulis, dan untuk yang ditolak sebut apa yang
  ditegaskan.
- **Pertanyaan varian:** Aturan bertambah: anggota premium boleh memperpanjang tiga kali. Tes mana
  yang tetap, dan tes baru apa yang wajib?
- **Kriteria tuntas:** Sukses (tanggal baru, simpan, pemberitahuan); perpanjangan kedua diterima,
  ketiga ditolak; tepat hari jatuh tempo diterima, sehari sesudahnya ditolak; status selain
  `AKTIF` ditolak. Tiap penolakan: jenis exception, pesan, tanpa simpan dan tanpa pemberitahuan.
  Varian: tes anggota biasa tetap (ketiga ditolak); tambah premium ketiga diterima dan keempat
  ditolak.
- **Jawaban keliru yang lazim:** "Satu tes yang memperpanjang tiga kali berurutan sudah mencakup
  semuanya." (Gagal di tengah tidak menunjukkan sebabnya, dan tepi tanggal tidak teruji.)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Ketiga tes lulus? Kalau kompensasi di `bayar` kita
  rusak (stok dikembalikan 0 buah), tes mana yang gagal, dan apa isi pesannya?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K3Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.assertj.core.api.Assertions.assertThatThrownBy;
  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.ArgumentMatchers.anyLong;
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
  import lab.idp.toko.PaymentClient.PembayaranGagalException;
  import lab.idp.toko.Pesanan;
  import lab.idp.toko.Pesanan.Status;
  import org.junit.jupiter.api.BeforeEach;
  import org.junit.jupiter.api.Test;
  import org.junit.jupiter.api.extension.ExtendWith;
  import org.mockito.Mock;
  import org.mockito.junit.jupiter.MockitoExtension;

  @ExtendWith(MockitoExtension.class)
  class K3Test {

      @Mock OrderRepository repo;
      @Mock PaymentClient payment;
      OrderService service;
      Instant sekarang = Instant.parse("2026-03-01T10:00:00Z");

      @BeforeEach
      void siap() {
          service = new OrderService(repo, payment, new HitungOrder(), Clock.fixed(sekarang, ZoneOffset.UTC));
      }

      Pesanan pesananBaru() {
          var p = new Pesanan("budi", List.of(new Item("A", new BigDecimal("250000"), 2)),
                  new BigDecimal("475000.00"), sekarang);
          p.setId(7L);
          return p;
      }

      @Test
      void bayarBerhasil_jalurSukses() {
          var p = pesananBaru();
          when(repo.cariById(7)).thenReturn(Optional.of(p));
          when(payment.charge(7, new BigDecimal("475000.00"))).thenReturn("REF-7");
          when(repo.simpan(p)).thenReturn(p);

          var hasil = service.bayar(7);

          assertThat(hasil.getStatus()).isEqualTo(Status.DIBAYAR);
          assertThat(hasil.getReferensiBayar()).isEqualTo("REF-7");
      }

      @Test
      void bayarDitolak_jalurGagalMengembalikanStok() {
          var p = pesananBaru();
          when(repo.cariById(7)).thenReturn(Optional.of(p));
          when(payment.charge(anyLong(), any())).thenThrow(new PembayaranGagalException("saldo tidak cukup"));
          when(repo.simpan(p)).thenReturn(p);

          var hasil = service.bayar(7);

          assertThat(hasil.getStatus()).isEqualTo(Status.GAGAL_BAYAR);
          verify(repo).ubahStok("A", 2);
      }

      @Test
      void bayarDuaKali_transisiTidakSah() {
          var p = pesananBaru();
          p.setStatus(Status.DIBAYAR);
          when(repo.cariById(7)).thenReturn(Optional.of(p));

          assertThatThrownBy(() -> service.bayar(7))
                  .isInstanceOf(OrderService.TransisiTidakSahException.class)
                  .hasMessage("transisi tidak sah: DIBAYAR -> DIBAYAR");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K3Test 2>&1 | grep -E "Tests run:|BUILD"
  cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli
  sed -i.bak 's/repo.ubahStok(item.kode(), item.jumlah());/repo.ubahStok(item.kode(), 0);/' src/main/java/lab/idp/toko/OrderService.java
  ./mvnw test -Dtest=K3Test 2>&1 | sed -n '/Argument(s) are different/,/^$/p' | head -20
  cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java
  rm -f src/main/java/lab/idp/toko/*.bak
  ```
- **Hasil diharapkan:** Tiga tes lulus (`Tests run: 3, Failures: 0`). Setelah perusakan,
  `bayarDitolak_jalurGagalMengembalikanStok` gagal dengan `Argument(s) are different! Wanted:
  repo.ubahStok("A", 2)`, lalu daftar `Actual invocations` yang menunjukkan `ubahStok("A", 0)`.
  Dua tes lain tetap hijau: jalur sukses tidak menyentuh kompensasi. Itu alasan jalur gagal
  perlu tesnya sendiri. Kode dikembalikan dari `OrderService.asli`.
- **Gerbang 2:** Kalau mentee heran kenapa tes sukses tetap hijau: tanya "baris mana di
  tes itu yang akan merah kalau kompensasi rusak?"
