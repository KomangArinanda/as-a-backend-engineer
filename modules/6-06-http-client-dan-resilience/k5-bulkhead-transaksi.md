# K5. Bulkhead, batas koneksi, dan transaksi [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Batasi berapa panggilan yang boleh berjalan bersamaan ke satu dependency, dan jangan
  memanggil HTTP sambil memegang transaksi database.
- **Mekanisme:** **Bulkhead** memberi jatah. `@ConcurrencyLimit` bawaan Spring membatasi pemanggilan
  method; bawaannya **menunggu** giliran (`BLOCK`), `policy = REJECT` menolak seketika dengan
  `InvocationRejectedException`. Batas koneksi HTTP tergantung library di bawah `RestClient`, jadi
  jangan berasumsi ia membatasimu. TODO(verify): batas koneksi per host tiap library. Di dalam
  `@Transactional`, koneksi database dipegang sampai method selesai, termasuk selama menunggu HTTP.
  Pool habis, semua query ikut antre. Pola aman: commit `PENDING`, panggil HTTP, simpan hasil di
  transaksi kedua.
- **Analogi:** Sekat kapal. Satu ruang bocor, ruang lain tetap kering.
- **Contoh konkret:** Hands-on: batas 2 panggilan, lalu pool 1 koneksi yang tersandera.
- **Salah kaprah umum:** (1) "Transaksi membatalkan tagihan kalau rollback." Database tidak bisa
  membatalkan HTTP. (2) "Perbesar pool saja." Hanya menunda.
- **Pendalaman:** [B] Outbox dan job rekonsiliasi untuk baris `PENDING`.
- **Tambahan untuk halaman:** rollback hanya membatalkan perubahan database. Yang sudah dikirim
  lewat HTTP tetap terjadi, jadi urutan "simpan dulu atau panggil dulu" menentukan sisa kerusakannya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `@ConcurrencyLimit(3)` tanpa `policy`, tiap panggilan ke mitra 2 detik, 12 request datang
  bersamaan, dan pemanggilmu menyerah sesudah 5 detik. Apa yang terjadi?
- **Pertanyaan varian:** Pool database 10 koneksi, method `@Transactional` memanggil mitra di tengahnya, masuk
  2 request per detik. Mitra biasanya menjawab 3 detik, hari ini 8 detik. Apa yang dialami halaman lain
  yang hanya membaca database?
- **Kriteria tuntas:** Bawaannya menunggu: selesai per gelombang di detik 2, 4, 6, 8, jadi 6 request
  terjawab tepat waktu dan 6 lagi ditinggal pemanggil, padahal panggilannya tetap dikirim ke mitra. Kalau
  tidak boleh antre, pakai `REJECT`. Varian: biasanya kira-kira 6 koneksi tersandera, masih ada sisa; di
  8 detik butuh 16, pool habis, halaman lain ikut antre atau gagal walau database sehat. Keluarkan
  panggilan dari transaksi.
- **Jawaban keliru yang lazim:** "Yang kesembilan dan seterusnya langsung ditolak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Batas 2, enam request bersamaan: berapa ditolak? Pool 1 koneksi:
  apa yang terjadi pada query lain selama HTTP berjalan di dalam transaksi?
- **Perintah:**
  ```
  cd ~/labs/spring/6-06 && L=src/main/java/lab/idp/bayar/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-06 tidak ada, ulangi Persiapan"
  cat > $L/K5Client.java <<'EOF'
  package lab.idp.bayar.latihan;

  import java.util.Map;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.http.MediaType;
  import org.springframework.resilience.annotation.ConcurrencyLimit;
  import org.springframework.resilience.annotation.EnableResilientMethods;
  import org.springframework.stereotype.Component;
  import org.springframework.web.client.RestClient;

  @Configuration
  @EnableResilientMethods
  class K5Config {}

  @Component
  class K5Client {
      private final RestClient http;

      K5Client(RestClient.Builder builder) {
          this.http = builder.build();
      }

      @ConcurrencyLimit(limit = 2, policy = ConcurrencyLimit.ThrottlePolicy.REJECT)
      String bayar() {
          return call();
      }

      String call() {
          return http.post().uri("http://localhost:58662/charges").contentType(MediaType.APPLICATION_JSON)
                  .body(Map.of("orderId", "k5", "amount", 100)).retrieve().body(String.class);
      }
  }
  EOF
  cat > $L/K5Controller.java <<'EOF'
  package lab.idp.bayar.latihan;

  import org.springframework.jdbc.core.simple.JdbcClient;
  import org.springframework.resilience.InvocationRejectedException;
  import org.springframework.transaction.annotation.Transactional;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class K5Controller {
      private final K5Client client;
      private final JdbcClient jdbc;

      K5Controller(K5Client client, JdbcClient jdbc) {
          this.client = client;
          this.jdbc = jdbc;
      }

      @GetMapping("/latihan/k5")
      String limit() {
          try {
              client.bayar();
              return "diterima\n";
          } catch (InvocationRejectedException e) {
              return "ditolak\n";
          }
      }

      @Transactional
      @GetMapping("/latihan/k5/dalam")
      String dalam() {
          jdbc.sql("select 1").query(Integer.class).single();
          return client.call();
      }

      @GetMapping("/latihan/k5/luar")
      String luar() {
          jdbc.sql("select 1").query(Integer.class).single();
          return client.call();
      }

      @GetMapping("/latihan/k5/db")
      String db() {
          return jdbc.sql("select 'db ok'").query(String.class).single();
      }
  }
  EOF
  stub && nyala --spring.datasource.hikari.maximum-pool-size=1
  atur delayMs=1500
  for i in $(seq 6); do curl -s localhost:58660/latihan/k5 > k5-$i.txt & P="$P $!"; done; wait $P; P=
  cat k5-*.txt | sort | uniq -c; hitung
  atur delayMs=3000
  for m in dalam luar; do
    curl -s -o /dev/null localhost:58660/latihan/k5/$m & P=$!
    sleep 1; curl -s -m 1 -o /dev/null -w "$m: db %{http_code}\n" localhost:58660/latihan/k5/db; wait $P; P=
  done
  mati; stubmati; rm k5-*.txt $L/K5Client.java $L/K5Controller.java target/classes/lab/idp/bayar/latihan/K5*.class; rmdir $L
  ```
- **Hasil diharapkan:** `2 diterima`, `4 ditolak`, `maxSerentak=2`. Lalu `dalam: db 000` (tidak dapat
  koneksi dalam 1 detik) dan `luar: db 200`.
- **Gerbang 2:** Minta mentee menunjuk di `PaymentService` awal, baris mana yang menyandera koneksi.
