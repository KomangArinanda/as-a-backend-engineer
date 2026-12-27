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
- **Tambahan untuk halaman:** satu key mewakili satu niat tagihan, dengan isi yang sama. Retry di
  dua lapisan saling mengalikan: tiap lapisan 1 + 2 percobaan menghasilkan 3 × 3 = 9 panggilan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Key disimpan per order. Order masih `PENDING` dari percobaan senilai 100. Pelanggan lalu
  menambah barang, jadi 150, dan menekan bayar dengan key lama. Apa risikonya, dan apa yang benar?
- **Pertanyaan varian:** Job mengirim `DELETE /sesi/abc`. Jawabannya hilang, lalu ulangannya dibalas `404`.
  Apakah operasi ini aman diulang, dan apakah `404` itu berarti gagal?
- **Kriteria tuntas:** Gateway bisa menolak atau mengembalikan tagihan lama 100 (tergantung gateway), jadi
  150 tidak boleh dianggap lunas. Pastikan dulu nasib percobaan lama: kalau 100 sudah terpotong, jangan
  tagih 150 penuh (tagih selisihnya atau kembalikan dulu yang 100); kalau pasti tidak terpotong, tagih
  150 dengan key baru. Varian: aman, keadaan akhirnya sama (sesi tidak ada); `404` pada ulangan wajar
  dan tujuannya sudah tercapai.
- **Jawaban keliru yang lazim:** "Aman, key-nya sama jadi otomatis tertagih 150."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Gateway menagih lalu jawabannya hilang, dan kamu retry. Berapa
  tagihan tanpa key? Dengan key?
- **Perintah:**
  ```
  cd ~/labs/spring/6-06 && L=src/main/java/lab/idp/bayar/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-06 tidak ada, ulangi Persiapan"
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
