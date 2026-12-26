# K6. Profil tes, `@DynamicPropertySource`, jam tetap, dan menjaga suite tetap cepat [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes integrasi memakai konfigurasi **sungguhan** dengan beberapa nilai diganti:
  alamat gateway, timeout, jam. Ada tiga alat: profil `test`, `@DynamicPropertySource`, dan
  `@TestConfiguration`. Kecepatan suite ditentukan oleh **berapa konteks berbeda** yang naik
  dan seberapa kecil timeout tes.
- **Mekanisme:** (1) **Profil.** `@ActiveProfiles("test")` memuat `application-test.properties`
  di atas `application.properties`. Di sana kita menurunkan `payment.timeout-ms` dan
  mengaktifkan `spring.sql.init.mode=always` untuk skema tes. Profil hanya untuk nilai yang statis.
  (2) **`@DynamicPropertySource`.** Untuk nilai yang baru diketahui saat tes jalan (port acak
  WireMock). Method `static` mendaftarkan properti dengan `Supplier`, dibaca saat konteks dibuat.
  Prioritasnya lebih tinggi dari berkas properti. (3) **`@TestConfiguration`.** Menambah atau
  mengganti bean khusus tes, misalnya `Clock.fixed(...)` dengan `@Primary`. Aturan: tanpa `sleep` dan
  tanpa jam sistem, jadi tes yang menyentuh waktu memakai jam tetap. (4) **Cache konteks.**
  Setiap kombinasi konfigurasi berbeda membuat konteks baru: `@Import` konfigurasi lain,
  profil lain, properti lain, atau `@MockitoBean`. Satu konteks tambahan kurang lebih satu
  detik dan memegang koneksi dan thread-nya. Kelompokkan tes dengan konfigurasi sama, dan
  hindari `@DirtiesContext`. (5) **Timeout kecil di profil tes.** Dengan timeout 500 ms,
  tes gateway lambat dan dua percobaan kurang lebih 1,5 detik. Dengan 2000 ms kurang lebih 4,5
  detik. Angka mesinmu bisa berbeda. Tes tetap menguji aturan yang sama.
- **Analogi:** Meja kerja yang disiapkan ulang tiap kali ada alat baru: pindah alat berarti
  menata lagi. Analogi ini berhenti di satu titik: meja lama tetap tersimpan di cache, jadi tes
  yang kembali ke konfigurasi lama tidak membayar lagi.
- **Contoh konkret:** `K6Test` menambah `@Import(JamTetap.class)` dengan `Clock.fixed`. Ia
  menegaskan `dibuat` di JSON dan di kolom `created_at` sama dengan waktu tetap. Karena
  konfigurasinya berbeda dari `K5Test`, ada dua konteks.
- **Salah kaprah umum:** (1) "Mengganti satu bean itu murah." Ia membuat konteks baru. Menaruh
  `@MockitoBean` di satu kelas saja menambah satu konteks (diuji: tiga konfigurasi, tiga konteks).
  (2) "Timeout produksi dipakai di tes supaya realistis." Tes jadi lambat tanpa menambah
  keyakinan. (3) "`Instant.now()` di tes tidak masalah." Tes yang bergantung jam gagal di
  tengah malam atau pada mesin lambat.
- **Pendalaman:** [B] Mengukur waktu start konteks dan menambahkan satu aturan tim "maksimal N
  konteks". [B] `spring.test.context.cache.maxSize`.
- **Studi kasus halaman:** empat kelas dengan properti berbeda = empat konteks, masing-masing
  pool 10; database dengan `max_connections=25` menolak (`too many clients already`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Supaya cepat, tim menurunkan `payment.timeout-ms` di profil tes menjadi 20.
  Suite hijau di laptop, kadang merah di CI yang sibuk. Tes mana yang paling mungkin merah, dan
  kenapa?
- **Pertanyaan varian:** Dengan jam tetap 2026-01-01, kamu butuh order yang umurnya sudah tiga
  hari. Bagaimana menyiapkannya tanpa `sleep` dan tanpa menambah konteks?
- **Kriteria tuntas:** Tes yang mengharapkan sukses (dan yang menghitung panggilan persis):
  jawaban stub yang normal pun bisa lewat 20 ms di mesin sibuk atau pada panggilan pertama, lalu
  diulang atau berakhir 502. Tes yang memang mengharapkan gagal tetap hijau. Beri kelonggaran;
  yang perlu kecil hanya relatif terhadap delay buatan. Varian: tanam baris lewat `JdbcTemplate`
  dengan `created_at` 2025-12-29 (tiga hari sebelum jam tetap); jangan membuat jam baru.
- **Jawaban keliru yang lazim:** "Tambahkan `@DirtiesContext` supaya bersih."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `K5Test` dan `K6Test` dijalankan bersama. Berapa konteks
  naik? Nilai `dibuat` seperti apa yang dijawab server untuk `K6Test`?
- **Perintah:**
  ```
  cd ~/labs/spring/5-05
  cat > src/test/java/lab/idp/toko/K6Test.java <<'EOF'
  package lab.idp.toko;

  import static org.assertj.core.api.Assertions.assertThat;

  import java.time.Clock;
  import java.time.Instant;
  import java.time.ZoneOffset;
  import org.junit.jupiter.api.Test;
  import org.springframework.boot.test.context.TestConfiguration;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Import;
  import org.springframework.context.annotation.Primary;
  import org.springframework.http.MediaType;

  @Import(K6Test.JamTetap.class)
  class K6Test extends IntegrationTestBase {

      @TestConfiguration(proxyBeanMethods = false)
      static class JamTetap {
          @Bean
          @Primary
          Clock jamTes() {
              return Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
          }
      }

      @Test
      void waktuDibuatMengikutiJamTes() {
          jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");

          http.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                  .body("{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":1,\"harga\":1000.00}]}")
                  .exchange().expectStatus().isCreated()
                  .expectBody().jsonPath("$.dibuat").isEqualTo("2026-01-01T00:00:00Z");

          assertThat(jdbc.queryForObject("SELECT to_char(created_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI') FROM orders", String.class))
                  .isEqualTo("2026-01-01T00:00");
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest='K5Test,K6Test' > k6.log 2>&1
  grep -E "Tests run:|BUILD" k6.log | tail -2 | cut -c1-120
  echo "konteks Spring naik: $(grep -c ' Started K[56]Test in' k6.log)"
  ```
- **Hasil diharapkan:** `Tests run: 3, Failures: 0, Errors: 0`, `BUILD SUCCESS`, dan
  `konteks Spring naik: 2`. `K6Test` menegaskan `2026-01-01T00:00:00Z`. Konteks kedua
  naik jauh lebih cepat dari yang pertama (container dan WireMock sudah ada), kurang lebih
  sepersekian detik sampai satu detik.
- **Gerbang 2:** Bagian [S]. Kalau waktu tidak cukup, catat sebagai utang dan lanjut ke lab.
