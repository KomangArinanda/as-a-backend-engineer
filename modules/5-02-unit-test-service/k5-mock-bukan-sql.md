# K5. Kenapa mock repository tidak menguji SQL [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Di tes service, repository adalah mock, jadi query-nya **tidak pernah jalan**.
  Query yang salah tetap lolos, karena mock mengembalikan apa pun yang kamu suruh.
  Itu bukan kelemahan Mockito. Itu batas level tes ini: unit service menjawab "aturan
  bisnis benar?", bukan "SQL dan skema benar?".
- **Mekanisme:** `batalkanKedaluwarsa` menghitung `batas` (sekarang dikurangi 24 jam), meminta
  `repo.cariBaruSebelum(batas)`, lalu membatalkan hasilnya. Tes service bisa membuktikan
  dua hal: service meminta dengan `batas` yang benar (captor atau argumen eksplisit), dan
  service memperlakukan hasilnya dengan benar. Ia **tidak** bisa membuktikan bahwa query
  `WHERE status = 'BARU' AND created_at < ?` memang mengembalikan pesanan yang dimaksud.
  Bug seperti `<>` mengganti `=`, `>` mengganti `<`, kolom salah, atau nama derived method
  Spring Data yang tidak sesuai niat, hanya terlihat saat query jalan di database nyata.
  Itu tugas **unit test repository (slice data)** dengan database nyata di container
  (modul 5-04). Aturan pilih: bug logika di service, tes service. Bug query, tes repository.
- **Analogi:** Menguji petugas gudang dengan daftar barang karangan sendiri: ia pasti
  mengerjakan daftar itu dengan benar, tetapi kamu tidak tahu apakah rak dan lorongnya ada.
  Analogi ini berhenti di satu titik: rak yang salah label tetap ketahuan kalau ada yang
  benar-benar berjalan ke gudang (database nyata).
- **Contoh konkret:** `JdbcOrderRepository` punya SQL di satu konstanta. `K5Test` lulus.
  Kita ganti `=` jadi `<>` di SQL itu, jalankan lagi: tes tetap hijau.
- **Salah kaprah umum:** (1) "Coverage service tinggi berarti query aman." Query tidak
  dihitung karena tidak dieksekusi. (2) "Tambah `verify(repo).cariBaruSebelum(...)` supaya
  aman." Itu membuktikan pemanggilan, bukan isi query. (3) "Pakai H2 di tes service."
  Itu level lain, dan dialek-nya berbeda dari PostgreSQL (dibahas di 5-04).
- **Pendalaman:** [B] Spring Data derived method divalidasi saat startup, tetapi tetap tidak
  membuktikan hasilnya benar.

## Studi kasus (dipakai di halaman materi)
Repository antrean klinik memakai `ORDER BY nomor DESC`, padahal janjinya nomor terkecil. Tes
service dengan mock hijau (bahkan menerima nomor -5). Di PostgreSQL dengan nomor 2, 3, 4 menunggu,
query lama mengembalikan 4 dan query tanpa `DESC` mengembalikan 2. Dijalankan di lab; cerita
laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pendaftaran menolak email yang sudah terdaftar lewat `repo.cariByEmail(email)`.
  Tes service men-stub hasilnya dan hijau. Di produksi, `Budi@contoh.test` berhasil mendaftar lagi
  padahal `budi@contoh.test` sudah ada. Apa yang bisa dan tidak bisa dibuktikan tes service di
  sini, dan tes apa lagi yang kamu tulis?
- **Pertanyaan varian:** Service memanggil `repo.cariJatuhTempo(tanggal, status)` untuk mengirim
  pengingat. Bagi pemeriksaannya: apa yang ditegaskan tes service, dan data awal serta hasil apa
  yang ditegaskan tes repository?
- **Kriteria tuntas:** Tes service bisa membuktikan reaksi terhadap "ketemu" dan "tidak ketemu",
  serta email apa yang diminta (mis. sudah dikecilkan hurufnya, kalau aturan itu ada di service).
  Ia tidak bisa membuktikan query menemukan beda huruf besar-kecil: itu tes repository dengan
  database nyata (simpan `budi@...`, cari `Budi@...`, harus ketemu). Varian: service: tanggal dan
  status yang diminta (argumen eksplisit, `Clock.fixed`) dan pengingat untuk hasil stub.
  Repository: isi baris jatuh tempo dan belum, dengan status berbeda; hanya yang memenuhi dua
  syarat yang kembali.
- **Jawaban keliru yang lazim:** "Tambah stub untuk `Budi@...` di tes service, selesai."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kalau SQL di `JdbcOrderRepository` kita ganti
  `status <> 'BARU'`, apakah `K5Test` berubah? Apa pelajarannya untuk tes `batalkanKedaluwarsa`?
- **Perintah:**
  ```
  cat > src/test/java/lab/idp/latihan/K5Test.java <<'EOF'
  package lab.idp.latihan;

  import static org.assertj.core.api.Assertions.assertThat;
  import static org.mockito.ArgumentMatchers.any;
  import static org.mockito.Mockito.mock;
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

  class K5Test {

      @Test
      void batalkanKedaluwarsa_membatalkanApaPunYangDikembalikanRepository() {
          var repo = mock(OrderRepository.class);
          var jam = Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC);
          var lama = new Pesanan("budi", List.of(new Item("A", new BigDecimal("1000"), 1)),
                  new BigDecimal("1000.00"), Instant.parse("2026-02-27T10:00:00Z"));
          when(repo.cariBaruSebelum(any())).thenReturn(List.of(lama));   // "SQL" kita karang di sini
          var service = new OrderService(repo, mock(PaymentClient.class), new HitungOrder(), jam);

          var jumlah = service.batalkanKedaluwarsa();

          assertThat(jumlah).isEqualTo(1);
          assertThat(lama.getStatus()).isEqualTo(Pesanan.Status.DIBATALKAN);
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K5Test 2>&1 | grep -E "Tests run:|BUILD"
  J=src/main/java/lab/idp/toko/JdbcOrderRepository.java
  cp $J JdbcOrderRepository.asli
  sed -i.bak "s/status = 'BARU'/status <> 'BARU'/" $J
  grep -n "status <>" $J
  ./mvnw test -Dtest=K5Test 2>&1 | grep -E "Tests run:|BUILD"
  cp JdbcOrderRepository.asli $J
  rm -f $J.bak JdbcOrderRepository.asli
  ```
- **Hasil diharapkan:** `Tests run: 1, Failures: 0` dua kali, dengan `BUILD SUCCESS`, meski
  query di tengah sudah salah (baris `grep` menampilkan `WHERE status <> 'BARU'`). Tes tidak
  pernah menyentuh kelas itu. Kode dikembalikan dari `JdbcOrderRepository.asli`.
- **Gerbang 2:** Kalau mentee mengusulkan "tes service yang lebih kuat": tanya "kuat soal
  apa, kalau SQL tidak pernah dieksekusi?" Arahkan ke 5-04.
