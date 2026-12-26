# K1. `@Transactional` itu proxy [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@Transactional` tidak mengubah method-mu. Spring membungkus bean-mu dengan **proxy**
  (2-02 K7, 2-05 K5). Proxy membuka transaksi, memanggil method asli, lalu commit atau rollback.
  Tempatnya di **service**: satu kasus bisnis, satu transaksi.
- **Mekanisme:** Bean yang kamu terima lewat constructor adalah subclass buatan Spring (CGLIB).
  Panggilan dari luar masuk ke proxy, lalu interceptor minta transaksi ke `TransactionManager`
  (di sini `JpaTransactionManager`). Method `private` dan `final` tidak bisa disela. Method
  Method `final` yang menyentuh field bean malah
  melempar `NullPointerException`, karena ia jalan di objek proxy yang field-nya kosong.
  Package-private dan `protected` **ikut** transaksional pada proxy berbasis class di versi
  referensi. Banyak tutorial lama bilang hanya `public`. Tim tetap biasa menaruhnya di method
  `public` service, karena itu pintu masuk yang jelas.
- **Analogi:** Kasir membuka nota sebelum pelayan bekerja dan menutupnya setelah selesai. Analogi
  ini berhenti di satu titik: kasir hanya melihat pesanan yang lewat loket. Obrolan antar pelayan
  di dapur (panggilan `this`, K4) tidak ia lihat.
- **Contoh konkret:** Hands-on: nama class bean, dan log `Creating new transaction with name ...`.
- **Salah kaprah umum:** (1) "Anotasinya yang membuka transaksi." Yang bekerja proxy.
  (2) "Taruh di controller saja." Controller urusan HTTP, dan transaksinya jadi ikut mencakup
  serialisasi respons. (3) "Tanpa error berarti transaksinya jalan." Buktikan lewat log.
- **Pendalaman:** [S] `repository.save` sendiri sudah transaksional. Tanpa transaksi di service,
  tiap `save` commit sendiri-sendiri.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Supaya gampang dites, rekanmu menulis `new LaporanService(repo)` di dalam controller.
  Class dan method-nya `public` dan `@Transactional`. Apa yang terjadi pada transaksinya, dan dua
  pengamatan apa yang membuktikannya?
- **Pertanyaan varian:** Controller tanpa anotasi memanggil dua method `@Transactional` berurutan. Yang
  kedua melempar `RuntimeException`. Apa isi database, dan bagaimana membuat keduanya senasib?
- **Kriteria tuntas:** Tidak ada proxy, karena proxy dipasang Spring pada bean buatannya; objek dari `new`
  tidak dibungkus. Tidak ada error, tiap `save` commit sendiri. Bukti: nama class tanpa
  `SpringCGLIB`, dan log `Creating new transaction` tidak pernah menyebut `LaporanService` (yang
  muncul hanya `SimpleJpaRepository.save`, satu per `save`). Varian: hasil method pertama tetap
  tersimpan (sudah commit saat panggilannya kembali), hanya yang kedua batal. Buat satu method
  service `@Transactional` yang memanggil keduanya.
- **Jawaban keliru yang lazim:** "Anotasinya tetap jalan karena class-nya sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Empat method dipanggil dari controller: tanpa anotasi,
  `public`, package-private, dan `final` (tiga terakhir `@Transactional`). Mana yang berjalan
  di dalam transaksi?
- **Perintah:**
  ```
  cd ~/labs/spring/4-08 && L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/ProxyService.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;
  import org.springframework.transaction.support.TransactionSynchronizationManager;

  @Service
  public class ProxyService {
      public String polos() { return cek("polos"); }
      @Transactional public String publik() { return cek("publik"); }
      @Transactional String paket() { return cek("paket"); }
      @Transactional public final String akhir() { return cek("akhir"); }

      private static String cek(String nama) {
          return nama + " transaksi=" + TransactionSynchronizationManager.isActualTransactionActive();
      }
  }
  EOF
  cat > $L/ProxyController.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.web.bind.annotation.*;

  @RestController
  class ProxyController {
      private final ProxyService s;
      ProxyController(ProxyService s) { this.s = s; }

      @GetMapping("/latihan/proxy")
      String cek() {
          return String.join("\n", s.getClass().getSimpleName(),
                  s.polos(), s.publik(), s.paket(), s.akhir());
      }
  }
  EOF
  nyala --logging.level.org.springframework.orm.jpa.JpaTransactionManager=DEBUG
  api /latihan/proxy
  grep -E 'Creating new transaction|final method' app.log | sed 's/.* : //' | cut -c1-140
  mati; rm -r $L
  ```
- **Hasil diharapkan:** Nama class berisi `$$SpringCGLIB$$`. `polos transaksi=false`,
  `publik transaksi=true`, `paket transaksi=true`, `akhir transaksi=false`. Log memuat dua baris
  `Creating new transaction with name [...ProxyService.publik]` dan `[...ProxyService.paket]`,
  plus peringatan bahwa method `final` tidak bisa di-proxy.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `akhir` jalan tanpa
  transaksi dan tanpa error (ia tidak menyentuh field; kalau menyentuh, hasilnya
  `NullPointerException`).
