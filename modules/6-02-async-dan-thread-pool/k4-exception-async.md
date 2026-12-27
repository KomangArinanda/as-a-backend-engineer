# K4. Exception di method async [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pemanggil sudah pergi saat method async gagal. `try-catch` di pemanggil tidak menangkapnya.
  Method `void`: exception masuk ke `AsyncUncaughtExceptionHandler`. Method `CompletableFuture`:
  exception disimpan di future, dan **sunyi** kalau tidak ada yang membacanya.
- **Mekanisme:** Handler bawaan mencatat log `ERROR` berisi `Unexpected exception occurred invoking async method`.
  Handler sendiri dipasang lewat `AsyncConfigurer`. Future: `join()` melempar
  `CompletionException`; `whenComplete` atau `exceptionally` bisa bereaksi tanpa menunggu.
- **Fakta tambahan (dicoba):** `thenRun` hanya jalan saat sukses; `allOf` gagal kalau satu anggota gagal.
  `exceptionally` menghasilkan future baru berisi nilai pengganti. Transaksi menempel pada thread.
- **Analogi:** Kurir membawa paket. Kamu sudah pulang. Kalau gagal antar: paket `void` dicatat di buku keluhan,
  paket future disimpan di loker sampai kamu ambil. Loker tidak pernah menelepon.
- **Contoh konkret:** Hands-on: dua method gagal, satu `void`, satu future yang dibaca atau tidak.
- **Salah kaprah umum:** (1) "`@ExceptionHandler` menangkapnya." Itu hanya untuk thread request. (2) "Tidak ada log berarti
  sukses." Future yang dibuang tidak menulis apa pun. (3) Menulis `catch` kosong di method async.
- **Pendalaman:** [S] Retry butuh batas dan idempotency (6-06 membahas retry untuk panggilan HTTP).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Batch 100 pengiriman. Tiap future diberi `.exceptionally(e -> null)`, lalu sesudah semua
  `join()` kode menulis "100 terkirim" dari banyaknya future yang selesai. Apa yang salah?
- **Pertanyaan varian:** Method `@Transactional` menyimpan pesanan, lalu memanggil `@Async void potongStok(id)`
  di bean lain, yang membaca pesanan itu dari database. Kadang log berisi "pesanan tidak ditemukan",
  padahal sesudahnya pesanan itu ada. Kenapa, dan apa yang kamu ubah?
- **Kriteria tuntas:** `exceptionally` mengubah kegagalan menjadi hasil `null` yang tampak sukses; catat error
  beserta id di situ dan hitung yang gagal terpisah. Varian: `potongStok` jalan di thread lain dengan
  transaksinya sendiri dan bisa mulai sebelum pemanggil commit, saat data itu belum terlihat baginya.
  Panggil sesudah transaksi selesai (misalnya dari method pemanggil yang tidak transaksional).
- **Jawaban keliru yang lazim:** "Thread async ikut transaksi pemanggil."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Baris `ERROR` muncul untuk kasus yang mana: `void`, future tidak dibaca, future dibaca?
- **Perintah:**
  ```
  cd ~/labs/spring/6-02 && L=src/main/java/lab/idp/notif/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-02 tidak ada, ulangi Persiapan"
  cat > $L/K4.java <<'EOF'
  package lab.idp.notif.latihan;

  import java.util.concurrent.CompletableFuture;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.scheduling.annotation.Async;
  import org.springframework.scheduling.annotation.EnableAsync;
  import org.springframework.stereotype.Service;
  import org.springframework.web.bind.annotation.*;

  @Configuration
  @EnableAsync
  class K4Config {}

  @Service
  class Perusak {
      @Async
      public void gagalVoid() { throw new IllegalStateException("rusak-void"); }

      @Async
      public CompletableFuture<String> gagalFuture() { throw new IllegalStateException("rusak-future"); }
  }

  @RestController
  class K4Controller {
      private final Perusak p;
      K4Controller(Perusak p) { this.p = p; }

      @GetMapping("/latihan/k4")
      String k4(@RequestParam String jalur) {
          try {
              if (jalur.equals("void")) {
                  p.gagalVoid();
              } else {
                  CompletableFuture<String> f = p.gagalFuture();
                  if (jalur.equals("dibaca")) f.join();
              }
              return "catch tidak kena";
          } catch (RuntimeException e) {
              return "catch kena: " + e.getClass().getSimpleName();
          }
      }
  }
  EOF
  nyala
  for j in void diabaikan dibaca; do api "/latihan/k4?jalur=$j"; done; sleep 1
  echo "error-void=$(grep -c 'Unexpected exception.*gagalVoid' app.log) jejak-future=$(grep -c 'rusak-future' app.log)"
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `void`: `catch tidak kena`. `diabaikan`: `catch tidak kena`. `dibaca`: `catch kena:
  CompletionException`. Baris terakhir: `error-void=1 jejak-future=0`.
- **Gerbang 2:** Minta mentee menambahkan satu baris yang membuat kasus `diabaikan` terlihat di log.
