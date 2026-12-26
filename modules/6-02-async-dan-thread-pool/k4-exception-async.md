# K4. Exception di method async [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pemanggil sudah pergi saat method async gagal. `try-catch` di pemanggil tidak menangkapnya.
  Method `void`: exception masuk ke `AsyncUncaughtExceptionHandler`. Method `CompletableFuture`:
  exception disimpan di future, dan **sunyi** kalau tidak ada yang membacanya.
- **Mekanisme:** Handler bawaan mencatat log `ERROR` berisi `Unexpected exception occurred invoking async method`.
  Handler sendiri dipasang lewat `AsyncConfigurer`. Future: `join()` melempar
  `CompletionException`; `whenComplete` atau `exceptionally` bisa bereaksi tanpa menunggu.
- **Analogi:** Kurir membawa paket. Kamu sudah pulang. Kalau gagal antar: paket `void` dicatat di buku keluhan,
  paket future disimpan di loker sampai kamu ambil. Loker tidak pernah menelepon.
- **Contoh konkret:** Hands-on: dua method gagal, satu `void`, satu future yang dibaca atau tidak.
- **Salah kaprah umum:** (1) "`@ExceptionHandler` menangkapnya." Itu hanya untuk thread request. (2) "Tidak ada log berarti
  sukses." Future yang dibuang tidak menulis apa pun. (3) Menulis `catch` kosong di method async.
- **Pendalaman:** [S] Retry butuh batas dan idempotency (6-06 membahas retry untuk panggilan HTTP).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Method async mengembalikan `CompletableFuture`, pemanggil mengabaikannya. Email gagal semua sejak
  semalam. Kenapa log bersih?
- **Pertanyaan varian:** Method diubah jadi `void` dengan `try-catch` yang hanya `log.debug`. Apa bedanya?
- **Kriteria tuntas:** Exception tersimpan di future yang tidak dibaca; handler tidak dipanggil. Varian: tetap tidak
  terlihat pada level log bawaan. Catat `ERROR` dengan id pekerjaan, atau pasang handler.
- **Jawaban keliru yang lazim:** "Spring selalu mencatat exception yang tidak ditangkap."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Baris `ERROR` muncul untuk kasus yang mana: `void`, future tidak dibaca, future dibaca?
- **Perintah:**
  ```
  cd ~/labs/spring/6-02 && L=src/main/java/lab/idp/notif/latihan; mkdir -p $L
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
