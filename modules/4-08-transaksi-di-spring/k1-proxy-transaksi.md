# K1. `@Transactional` itu proxy [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@Transactional` tidak mengubah method-mu. Spring membungkus bean-mu dengan **proxy**
  (2-02 K7, 2-05 K5). Proxy membuka transaksi, memanggil method asli, lalu commit atau rollback.
  Tempatnya di **service**: satu kasus bisnis, satu transaksi.
- **Mekanisme:** Bean yang kamu terima lewat constructor adalah subclass buatan Spring (CGLIB).
  Panggilan dari luar masuk ke proxy, lalu interceptor minta transaksi ke `TransactionManager`
  (di sini `JpaTransactionManager`). Method `private` dan `final` tidak bisa disela. Method
  package-private dan `protected` **ikut** transaksional pada proxy berbasis class di versi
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
- **Pertanyaan:** Kenapa `this.getClass()` di dalam service dan class bean yang diterima
  controller bisa berbeda, dan apa hubungannya dengan transaksi?
- **Pertanyaan varian:** Rekanmu menandai method `private` dengan `@Transactional`. Aplikasi
  start normal. Apa yang terjadi saat method itu jalan?
- **Kriteria tuntas:** Controller memegang proxy (subclass); di dalam method asli `this` adalah
  objek target. Transaksi ditambahkan oleh proxy. Varian: tidak ada transaksi dan tidak ada
  error, karena `private` tidak bisa disela (kecuali pemanggilnya sudah dalam transaksi).
- **Jawaban keliru yang lazim:** "Anotasi mengubah bytecode method itu."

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
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `akhir` gagal tanpa
  error.
