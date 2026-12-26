# K5. Ketahanan outbound: error, lambat, respons rusak, retry, dan tidak ada order setengah jadi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pihak luar akan gagal. Tes integrasi memaksa kegagalan itu dengan WireMock dan
  menegaskan tiga hal: **respons ke klien** (502 yang rapi, bukan 500), **status akhir di
  database** (tidak ada order setengah jadi), dan **perilaku outbound** (berapa kali dipanggil,
  berapa lama menunggu).
- **Mekanisme:** `PaymentClient` punya aturan. 5xx dan timeout dicoba ulang sampai
  `payment.max-percobaan`. 4xx dan respons rusak (JSON tanpa `ref`, status bukan `APPROVED`)
  **tidak** dicoba ulang, karena mengulang tidak mengubah jawabannya. Habis percobaan, ia
  melempar `PembayaranGagalException`. `OrderService.checkout` berjalan dalam **satu
  transaksi**: simpan order, bayar, tandai `DIBAYAR`. Exception menggulung transaksi, jadi
  `orders` dan `order_items` kosong (kompensasi lewat rollback). `OrderService.bayar(id)` untuk
  order yang sudah ada: gagal berarti status tetap `BARU` dan bisa dicoba lagi. Empat kasus
  yang diuji: (1) **500 terus**: dua panggilan, 502, tabel kosong. (2) **500 lalu sukses**
  (WireMock scenario: dua stub dengan state): dua panggilan, `DIBAYAR`, `payment_ref`
  tersimpan. (3) **Lambat**: stub dengan `withFixedDelay` lebih besar dari
  `payment.timeout-ms`. Waktu tunggu terbatas pada timeout kali percobaan, bukan delay gateway.
  Profil tes menurunkan timeout supaya tes cepat (K6). (4) **Respons rusak**: satu panggilan,
  502, tabel kosong. Dua catatan jujur. Pertama, transaksi DB terbuka selama panggilan HTTP:
  koneksi pool tertahan paling lama timeout kali percobaan. Alternatif (simpan `BARU`,
  commit, bayar di luar transaksi, lalu `DIBAYAR` atau `DIBATALKAN`) mengubah kompensasi
  menjadi kode eksplisit. Kedua, kalau gateway sempat menagih lalu timeout, retry berisiko
  tagihan ganda, itu sebabnya request membawa `Idempotency-Key` (diverifikasi di K3).
- **Analogi:** Kasir yang menelepon bank: bila saluran sibuk, ia mencoba sekali lagi. Bila
  bank menjawab "kartu ditolak", ia tidak menelepon ulang. Bila bank tidak menjawab terlalu
  lama, ia membatalkan struk. Analogi ini berhenti di satu titik: bila bank sudah menagih
  tetapi jawabannya hilang, kasir tidak tahu. Itu butuh rekonsiliasi, di luar jangkauan tes ini.
- **Contoh konkret:** `K5Test` menegaskan dua kasus: 500 terus (502, `orders` dan `order_items`
  nol, dua panggilan) dan gateway lambat (502 dalam waktu singkat, tabel kosong). Waktu tes timeout
  dicetak.
- **Salah kaprah umum:** (1) "Cukup menegaskan 502." Order setengah jadi baru terlihat dengan
  menghitung baris di database. (2) "Retry selalu baik." Mengulang 4xx atau respons rusak
  hanya membuang waktu, dan mengulang tagihan tanpa idempotency berbahaya. (3) "Tes timeout
  harus menunggu gateway selesai." Tes selesai ketika klien menyerah.
- **Pendalaman:** [S] Circuit breaker dan bulkhead (bukan topik modul ini). [B] Outbox dan
  saga untuk kompensasi lintas sistem (7-05).
- **Studi kasus halaman:** pool 2, gateway lambat di dalam transaksi: `GET /orders/1` ikut 500
  (`Connection is not available`). Memindah panggilan ke luar transaksi (`TransactionTemplate`)
  membuat GET 200, dengan konsekuensi order gagal tersimpan `DIBATALKAN`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Timeout 500 ms, `max-percobaan` 3. Pada satu checkout, gateway menjawab panggilan
  pertama sesudah 2 detik, lalu menjawab panggilan berikutnya `400` seketika. Berapa panggilan,
  berapa lama kira-kira, apa status ke klien, apa isi tabel, dan bagaimana kamu meniru urutan ini
  di WireMock?
- **Pertanyaan varian:** Gateway menjawab 429 (terlalu banyak request) sekali, lalu 200. Dengan
  kode sekarang: berapa panggilan, apa status ke klien, apa isi tabel? Tepatkah keputusan itu?
- **Kriteria tuntas:** Dua panggilan: timeout diulang, `400` tidak, jadi jatah ketiga tidak
  dipakai. Kurang lebih setengah detik. `502`, `orders` dan `order_items` kosong. WireMock:
  scenario, stub pertama dengan `withFixedDelay(2000)` memindahkan state, stub kedua `400`,
  lalu `verify(2, ...)`. Bonus: percobaan pertama bisa saja tetap ditagih di gateway, rollback
  tidak membatalkannya.
  Varian: 429 termasuk 4xx, jadi satu panggilan, 502, tabel kosong.
  Kurang tepat: 429 sifatnya sementara, layak diulang dengan jeda dan batas percobaan.
- **Jawaban keliru yang lazim:** "Tiga panggilan, karena batasnya tiga." "Kosong di database
  berarti pelanggan pasti tidak ditagih."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di tes lambat: gateway menunda 3 detik, timeout 0,5
  detik, dua percobaan. Kira-kira berapa milidetik sampai klien menerima 502?
- **Perintah:**
  ```
  cd ~/labs/spring/5-05
  cat > src/test/java/lab/idp/toko/K5Test.java <<'EOF'
  package lab.idp.toko;

  import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
  import static com.github.tomakehurst.wiremock.client.WireMock.post;
  import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
  import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;
  import org.springframework.http.MediaType;

  class K5Test extends IntegrationTestBase {

      static final String BODY = "{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":2,\"harga\":25000.00}]}";

      private int hitung(String tabel) {
          return jdbc.queryForObject("SELECT count(*) FROM " + tabel, Integer.class);
      }

      @Test
      void gatewayError500Terus_tidakAdaOrderSetengahJadi() {
          jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");
          WM.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withStatus(500)));

          http.post().uri("/orders/checkout").contentType(MediaType.APPLICATION_JSON).body(BODY)
                  .exchange().expectStatus().isEqualTo(502);

          assertThat(hitung("orders")).isZero();
          assertThat(hitung("order_items")).isZero();
          WM.verify(2, postRequestedFor(urlEqualTo("/payments")));
      }

      @Test
      void gatewayLambat_timeoutDipotongLebihAwal() {
          jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");
          WM.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withStatus(200).withFixedDelay(3000)
                  .withHeader("Content-Type", "application/json").withBody("{\"status\":\"APPROVED\",\"ref\":\"X\"}")));

          long mulai = System.nanoTime();
          http.post().uri("/orders/checkout").contentType(MediaType.APPLICATION_JSON).body(BODY)
                  .exchange().expectStatus().isEqualTo(502);
          long ms = (System.nanoTime() - mulai) / 1_000_000;

          System.out.println(">> durasi ms=" + ms);
          assertThat(ms).isLessThan(2500);
          assertThat(hitung("orders")).isZero();
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K5Test > k5.log 2>&1
  grep -E ">> |Tests run:|BUILD" k5.log | cut -c1-120
  ```
- **Hasil diharapkan:** `>> durasi ms=` kira-kira 1000 sampai 1100 (dua kali timeout, sedikit
  lebih; angkamu bisa berbeda), `Tests run: 2, Failures: 0`, `BUILD SUCCESS`. Bukan 6000
  (dua kali delay gateway). Asersi batas atas 2500 ms bergantung mesin: bila terlalu ketat di
  mesin yang lambat, naikkan sedikit dan catat alasannya.
- **Gerbang 2:** Kalau mentee menaruh `Thread.sleep` untuk "menunggu retry": tanya "siapa yang
  menunggu, tes atau klien, dan apa yang membuat tes selesai?" Tes tidak perlu tidur.
