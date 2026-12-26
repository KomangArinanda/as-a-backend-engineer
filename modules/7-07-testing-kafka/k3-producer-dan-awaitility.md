# K3. Menguji producer dan menunggu hasil asinkron dengan Awaitility [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Producer tidak punya hasil untuk dicek selain **apa yang ada di topik**. Tesnya: kirim, lalu baca balik dengan
  consumer sendiri dan periksa key, isi, partisi. Consumer di sisi aplikasi bekerja asinkron, jadi tes harus
  **menunggu kondisi** sampai benar atau habis waktu. Itu tugas Awaitility. `Thread.sleep` menebak durasi: terlalu pendek
  membuat tes flaky, terlalu panjang membuat suite lambat.
- **Mekanisme:** (1) **Kirim, tunggu ack.** `kafka.send(...).get()` menunggu broker mengonfirmasi. Tanpa `get()`, tes membaca
  topik sebelum record ada. (2) **Baca balik.** `BantuKafka.baca(topik, n)` membuat consumer dengan group baru,
  `earliest`, dan membaca sampai `n` record atau 15 detik. Group baru supaya tidak mengganggu dan tidak terganggu. Yang
  dicek: `key` (`o-1`), isi JSON (`orderId`, `type`), dan partisi: key yang sama selalu di partisi yang sama (7-02).
  (3) **Awaitility.** `await().atMost(Duration.ofSeconds(20)).until(() -> kondisi)` memeriksa tiap 100 ms (bawaan) dan
  lulus begitu kondisi benar. Batas atas boleh longgar: tes yang lulus tidak membayarnya. (4) **Kenapa `sleep` flaky.**
  Latensi dari sebelum `kirim` sampai baris muncul, dengan consumer baru tiap kali (consumer harus bergabung ke group dulu):
  di mesin sepi kurang lebih 30 ms (median 12 run, sesekali 150 sampai 260 ms). Di mesin sangat sibuk (load average kurang
  lebih 50): median kurang lebih 150 ms, ekor 525 ms (20 run: 49 sampai 525). Tes dengan `sleep(20)` gagal kurang lebih
  1 sampai 3 dari 20 ulangan di mesin sepi, dan 14 sampai 17 dari 20 di mesin sibuk. Awaitility 0 dari 20 dalam semua run.
  `atMost(200 ms)` merah 0 sampai 1 dari 20 per run di mesin sibuk: flaky yang jarang, tetap flaky. (5) **Menunggu "tidak ada apa-apa".** Sinyal selesainya
  adalah **offset group ter-commit** (`terkomit`), bukan baris di database (K4). Kondisi yang bisa berarti "belum mulai"
  tidak boleh jadi sinyal selesai.
- **Analogi:** Menunggu kiriman paket: mengecek tiap beberapa menit sampai tiba (Awaitility) lawan menunggu tepat 3 jam
  lalu pulang (sleep). Analogi ini berhenti di satu titik: tes yang lulus harus mengerti kapan paket pasti tidak akan
  tiba (batas waktu), dan itu keputusan yang kamu tulis, bukan hasil tebakan.
- **Contoh konkret:** `ProduserTest` mengirim `o-1` ke topik tiga partisi, membaca balik, dan menegaskan satu record dengan
  key `o-1` dan JSON berisi `"orderId":"o-1"`. `TidurTest` (20 ulangan, `sleep(20)`) kadang merah. Diganti Awaitility: hijau,
  waktu kurang lebih sama. Dengan `await().atMost(Duration.ofMillis(200))` (pola "cepat gagal") tiga run memberi 0, 1, 1
  merah dari 20 (`ConditionTimeout ... within 200 milliseconds`): batas atas bukan target performa.
- **Salah kaprah umum:** (1) "Naikkan `sleep` sampai hijau." Itu menyembunyikan flaky dan memperlambat semua tes, 20 tes
  dengan `sleep(5000)` berarti lebih dari 100 detik. (2) "Awaitility membuat tes lambat." Ia lulus begitu kondisi benar.
  (3) "Tes producer cukup mock `KafkaTemplate`." Itu K1: serializer dan partisi tidak ikut. (4) "`send` tanpa `get()` sudah
  cukup." Futurenya belum selesai, record mungkin belum ada. (5) "Batas `atMost` pendek supaya cepat gagal." Di CI lambat itu
  flaky lagi.
- **Pendalaman:** [S] `pollInterval` pendek (10 ms) untuk kondisi murah, dan `ignoreExceptions()` bila kondisi bisa melempar
  sesaat. [B] `KafkaTestUtils.getSingleRecord` untuk satu record.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes consumer lulus di laptop dan gagal acak di CI. Isinya `kirim(...)`, `Thread.sleep(500)`, lalu
  `assertThat(fulfillment).isEqualTo(1)`. Jelaskan penyebabnya dan tulis ulang kondisi tunggunya. Kenapa menaikkan
  menjadi `sleep(5000)` bukan perbaikan?
- **Pertanyaan varian:** Tes `await().until(() -> fulfillment == 1)` lulus, tetapi consumer-nya salah dan membuat dua baris
  untuk event yang sama beberapa milidetik kemudian. Kenapa tes tetap hijau, dan apa sinyal yang kamu tunggu?
- **Kriteria tuntas:** `sleep` menebak durasi, sedangkan latensi bervariasi dengan beban mesin: terlalu pendek
  merah acak, terlalu panjang memperlambat semua. Pakai Awaitility dengan kondisi yang menyatakan "selesai". Batas atas
  longgar karena tes yang lulus tidak membayarnya. Varian: kondisi "ada satu baris" benar sebelum event kedua diproses.
  Tunggu sinyal selesai (offset ter-commit sama dengan jumlah record), baru tegaskan jumlah baris.
- **Jawaban keliru yang lazim:** "Pakai `sleep` lebih lama untuk memberi consumer waktu."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua puluh ulangan tes yang tidur 20 ms: berapa yang merah? Dan sesudah diganti
  Awaitility, berapa yang merah dan apakah waktunya naik?
- **Perintah:**
  ```
  cd ~/labs/spring/7-07
  cp $A/solusi/DasarTes.java src/test/java/lab/idp/checkout/
  cat > src/test/java/lab/idp/checkout/ProduserTest.java <<'EOF'
  package lab.idp.checkout;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Test;

  class ProduserTest extends DasarTes {

      @Test
      void event_terkirim_dengan_key_dan_isi_yang_benar() throws Exception {
          String topik = topikBaru(3);
          kirim(topik, "o-1");
          var rec = baca(topik, 1);
          assertThat(rec).hasSize(1);
          assertThat(rec.get(0).key()).isEqualTo("o-1");
          assertThat(rec.get(0).value()).contains("\"orderId\":\"o-1\"").contains("\"type\":\"OrderCreated\"");
      }

      @Test
      void key_yang_sama_selalu_di_partisi_yang_sama() throws Exception {
          String topik = topikBaru(3);
          for (int i = 0; i < 3; i++) kirim(topik, "o-1");
          kirim(topik, "o-2");
          var rec = baca(topik, 4);
          assertThat(rec).hasSize(4);
          assertThat(rec.stream().filter(r -> r.key().equals("o-1")).map(r -> r.partition()).distinct()).hasSize(1);
      }
  }
  EOF
  uji -Dtest=ProduserTest
  cp $A/awal/TidurTest.java src/test/java/lab/idp/checkout/
  for i in 1 2 3; do uji -Dtest=TidurTest | head -1; done
  T=src/test/java/lab/idp/checkout/TidurTest.java
  sed -i.bak 's/Thread.sleep(20);/await().atMost(java.time.Duration.ofSeconds(20)).until(() -> baris("SELECT count(*) FROM fulfillment") == 1);/; s/^import static org.assertj/import static org.awaitility.Awaitility.await;\nimport static org.assertj/' $T && rm $T.bak
  for i in 1 2 3; do uji -Dtest=TidurTest | head -1; done
  ```
- **Hasil diharapkan:** `ProduserTest`: `Tests run: 2, Failures: 0` (kelas kurang lebih 10 sampai 15 detik). Tiga run `sleep(20)`:
  `Failures` dari 1 sampai 3 dari dua puluh di mesin sepi, dan bisa 14 sampai 17 di mesin sibuk (jumlahnya berbeda tiap run).
  Tiga run Awaitility: `Failures: 0`, waktu kelas kurang lebih sama (17 sampai 30 detik, sebagian besar membuat topik).
  Kalau `sleep(20)` hijau semua, mesinmu cepat atau sepi: jalankan ulang sambil membuka build lain.
- **Gerbang 2:** Kalau `ProduserTest` menggantung 15 detik lalu `hasSize` gagal dengan daftar kosong: `baca` tidak
  menemukan record. Periksa apakah `kirim` memakai topik yang sama dan apakah `DasarTes` memakai `@DynamicPropertySource`.
