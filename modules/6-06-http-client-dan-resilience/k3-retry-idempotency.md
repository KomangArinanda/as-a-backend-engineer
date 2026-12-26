# K3. Retry, backoff, jitter, dan idempotency key [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Ulangi hanya kegagalan sementara, hanya untuk operasi yang aman diulang, dengan jeda yang
  membesar dan diacak.
- **Mekanisme:** `@Retryable` bawaan Spring (aktifkan dengan `@EnableResilientMethods`): `maxRetries`
  adalah ulangan **di luar** percobaan pertama. `delay` dan `multiplier` memberi **backoff**
  eksponensial, `jitter` mengacaknya supaya ribuan client tidak menyerbu bersamaan. Bawaannya
  mengulang exception apa pun, jadi batasi dengan `includes`. `GET` umumnya idempoten, `POST` bayar
  tidak. Supaya aman, kirim **idempotency key**: satu key per tagihan, disimpan **sebelum** memanggil,
  dipakai sama persis di tiap ulangan. Gateway harus mendukungnya; cek dokumentasinya.
- **Analogi:** Nomor antrean di loket. Datang lagi dengan nomor yang sama tidak membuat pesanan baru.
- **Contoh konkret:** Hands-on: jawaban hilang, dengan dan tanpa key.
- **Salah kaprah umum:** (1) "Retry selalu menambah keandalan." Pada layanan yang kewalahan ia
  menambah beban. (2) "Key dibuat baru tiap percobaan." Sama saja tanpa key. (3) Retry bertumpuk di
  banyak lapisan mengalikan jumlah panggilan.
- **Pendalaman:** [S] Hormati header `Retry-After`. [B] Retry budget.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kenapa idempotency key disimpan di database sebelum memanggil gateway?
- **Pertanyaan varian:** Aplikasimu restart tepat sesudah gateway menagih, sebelum status disimpan.
  Apa yang terjadi saat pelanggan menekan bayar lagi?
- **Kriteria tuntas:** Supaya ulangan, juga sesudah restart, memakai key yang sama. Varian: baris
  `PENDING` masih menyimpan key, gateway mengembalikan tagihan lama, tidak ada tagihan baru.
- **Jawaban keliru yang lazim:** "Key cukup disimpan di variabel."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Gateway menagih lalu jawabannya hilang, dan kamu retry. Berapa
  tagihan tanpa key? Dengan key?
- **Perintah:**
  ```
  cd ~/labs/spring/6-06 && L=src/main/java/lab/idp/bayar/latihan; mkdir -p $L
  cat > $L/K3Config.java <<'EOF'
  package lab.idp.bayar.latihan;

  import org.springframework.context.annotation.Configuration;
  import org.springframework.resilience.annotation.EnableResilientMethods;

  @Configuration
  @EnableResilientMethods
  class K3Config {}
  EOF
  cat > $L/K3Client.java <<'EOF'
  package lab.idp.bayar.latihan;

  import java.util.Map;
  import org.springframework.http.MediaType;
  import org.springframework.resilience.annotation.Retryable;
  import org.springframework.stereotype.Component;
  import org.springframework.web.client.HttpServerErrorException;
  import org.springframework.web.client.RestClient;

  @Component
  class K3Client {
      private final RestClient http;

      K3Client(RestClient.Builder builder) {
          this.http = builder.build();
      }

      @Retryable(includes = HttpServerErrorException.class, maxRetries = 3, delay = 200, multiplier = 2, jitter = 50)
      String bayar(String key) {
          var req = http.post().uri("http://localhost:58662/charges").contentType(MediaType.APPLICATION_JSON);
          if (key != null) req.header("Idempotency-Key", key);
          return req.body(Map.of("orderId", "k3", "amount", 100)).retrieve().body(String.class).trim();
      }
  }
  EOF
  cat > $L/K3Controller.java <<'EOF'
  package lab.idp.bayar.latihan;

  import org.springframework.web.bind.annotation.*;

  @RestController
  class K3Controller {
      private final K3Client client;

      K3Controller(K3Client client) {
          this.client = client;
      }

      @GetMapping("/latihan/k3")
      String k3(@RequestParam(required = false) String key) {
          return client.bayar(key);
      }
  }
  EOF
  stub && nyala
  atur fail=2; api /latihan/k3; hitung
  grep POST stub.log
  kosong; atur lose=1; api /latihan/k3; hitung
  kosong; atur lose=1; api '/latihan/k3?key=order-k3'; hitung
  mati; stubmati; for f in K3Config K3Client K3Controller; do rm $L/$f.java target/classes/lab/idp/bayar/latihan/$f.class; done; rmdir $L
  ```
- **Hasil diharapkan:** Semua `status 200`. Kasus pertama `panggilan=3 tagihan=1`, dan jam di
  `stub.log` berjarak ratusan milidetik (jeda yang disetel 0,2 lalu 0,4 detik, diacak sedikit; jarak
  pertama bisa lebih lama karena aplikasi baru menyala). Tanpa key: `panggilan=2 tagihan=2`. Dengan key:
  `panggilan=2 tagihan=1`.
- **Gerbang 2:** Minta mentee menyebut operasi di proyeknya yang tidak boleh di-retry.
