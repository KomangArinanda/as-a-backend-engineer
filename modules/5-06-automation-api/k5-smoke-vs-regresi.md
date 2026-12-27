# K5. Smoke vs regresi: kecil dan cepat setelah deploy, lebar sesekali [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Satu suite automation tidak cocok untuk semua waktu. **Smoke** kecil dan cepat
  (kurang lebih detik): "service ini hidup dan jalur utamanya jalan?" Dijalankan setiap kali
  lingkungan baru naik, terutama setelah deploy. **Regresi** lebih lebar (semua alur dan
  kegagalan penting), lebih lambat, dijalankan lebih jarang. Keduanya melapor lewat **kode
  keluar**: `0` lolos, bukan nol gagal.
- **Mekanisme:** (1) **Memilih smoke**: health, plus satu alur utama yang menyentuh semua
  komponen (service, database, gateway). Bukan kasus tepi. Kalau smoke merah, rilis berhenti. (2)
  **Menandai**: `@Tag("smoke")` pada tes yang masuk smoke. Maven memilih lewat
  `-Dgroups=smoke`, dan `-DexcludedGroups=smoke` untuk sisanya. Skrip shell `curl` juga sah untuk
  smoke karena tidak perlu JDK di mesin deploy. (3) **Kapan jalan**: smoke di tiap deploy
  (staging dan produksi, dengan penjaga K4). Regresi di tiap merge ke cabang utama atau malam
  hari, di lingkungan efemeral yang dibuang. (4) **Urutan di pipeline**: bangun jar dan image,
  `up -d --wait`, smoke, regresi, lalu `down -v` yang **selalu** jalan (juga saat tes gagal). Tiap
  langkah berhenti pada kode keluar bukan nol. (5) **Laporan**: kode keluar untuk mesin, dan
  `target/surefire-reports` (XML) untuk manusia dan alat pipeline. Pesan gagal harus menyebut apa
  yang dipanggil. (6) **Smoke di produksi**: hanya yang aman (baca, atau data tes bertanda),
  dan hanya dengan host yang ditulis eksplisit di `HOST_DIIZINKAN`.
- **Pipa:** `./mvnw test | tee log` keluar 0 walau tes gagal, karena yang dilaporkan kode `tee`.
  Pakai `set -o pipefail`.
- **Analogi:** Dokter yang mengukur denyut dan suhu setiap pasien masuk (smoke), dan melakukan
  pemeriksaan lengkap setahun sekali (regresi). Analogi ini berhenti di satu titik: pemeriksaan
  lengkap pada software murah dan otomatis, jadi sebaiknya jalan sesering mungkin, tidak setahun
  sekali. Yang membedakan hanya biaya waktu dan risikonya.
- **Contoh konkret:** `SmokeTest` ditandai `smoke` dan jalan kurang lebih satu detik. Dengan app
  dihentikan, `kesehatan.sh` keluar `1` dan `-Dgroups=smoke` gagal dengan
  `gagal memanggil http://127.0.0.1:58560/actuator/health`. Pipeline berhenti, dan tidak ada yang
  perlu membuka log untuk tahu "service mati".
- **Salah kaprah umum:** (1) "Smoke = tes yang paling sederhana saja." Actuator health memang
  memeriksa database, tetapi tidak memeriksa gateway dan tidak menjalankan alur bisnis. Perlu satu
  alur yang menyentuh database dan gateway. (2) "Regresi di tiap commit." Terlalu lambat untuk umpan balik. (3) "Kode
  keluar urusan nanti." Tanpa kode keluar yang benar, pipeline hijau walau tes merah.
- **Pendalaman:** [S] Retry untuk kegagalan jaringan sesaat, dan kenapa retry di tes bisa
  menyembunyikan bug. [B] Paralel antar kelas tes (butuh data unik, K4).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Setelah refactor, semua `@Tag("smoke")` tidak sengaja terhapus. Langkah
  `./mvnw test -Dgroups=smoke` di pipeline tetap hijau. Kenapa, dan bagaimana membuatnya merah?
- **Pertanyaan varian:** Rekan menulis `./kesehatan.sh || echo "smoke gagal"` di skrip deploy supaya
  log-nya jelas. Apa akibatnya, dan bagaimana menulisnya?
- **Kriteria tuntas:** Tidak ada tes yang terpilih, jadi tidak ada yang gagal dan kode keluarnya 0.
  Pakai `-DfailIfNoTests=true`, atau tegaskan jumlah tes yang jalan lebih dari nol. Varian: `echo`
  berhasil, jadi kode keluar gabungan 0 dan deploy lanjut. Tulis
  `./kesehatan.sh || { echo "smoke gagal"; exit 1; }`.
- **Jawaban keliru yang lazim:** "Kalau hijau, berarti smoke jalan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa tes yang jalan dengan `-Dgroups=smoke`, dan
  berapa kode keluar `kesehatan.sh` saat app dihentikan?
- **Perintah:** Tandai `SmokeTest`, buat skrip health, lalu matikan app dan lihat kegagalannya.
  ```
  cd ~/labs/spring/5-06/tes-api
  cat > src/test/java/lab/idp/api/SmokeTest.java <<'EOF'
  package lab.idp.api;

  import static org.assertj.core.api.Assertions.assertThat;

  import org.junit.jupiter.api.Tag;
  import org.junit.jupiter.api.Test;

  class SmokeTest extends ApiTestBase {

      @Tag("smoke")
      @Test
      void healthUp() {
          Respons r = get("/actuator/health");
          assertThat(r.status()).isEqualTo(200);
          assertThat(r.body().path("status").asString()).isEqualTo("UP");
      }
  }
  EOF
  cat > kesehatan.sh <<'EOF'
  #!/usr/bin/env bash
  curl -sf "${BASE_URL:?BASE_URL wajib diisi}/actuator/health" | grep -q '"status":"UP"'
  EOF
  chmod +x kesehatan.sh
  export BASE_URL=http://127.0.0.1:58560 WM_URL=http://127.0.0.1:56457
  ./mvnw test -Dgroups=smoke 2>&1 | grep -E "Tests run:.*[0-9]$"
  ./mvnw test -DexcludedGroups=smoke 2>&1 | grep -E "Tests run:.*[0-9]$"
  ./kesehatan.sh; echo "sehat: $?"
  docker compose -p idp-lab-5-06 -f ../toko/compose.yaml stop app > /dev/null 2>&1
  ./kesehatan.sh; echo "app mati: $?"
  ./mvnw test -Dgroups=smoke > s.log 2>&1; echo "smoke app mati: $?"; grep -o "gagal memanggil [^ ]*" s.log | head -1
  docker compose -p idp-lab-5-06 -f ../toko/compose.yaml up -d --wait > /dev/null 2>&1; echo "app naik lagi: $?"
  rm s.log
  ```
- **Hasil diharapkan:** `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` untuk smoke, lalu
  `Tests run: 3` atau lebih untuk sisanya (jumlah mengikuti tesmu). Kalau sisanya `Failures: 1`, itu
  `K4Test.pelangganEmailTetap` yang sengaja merah di K4. Perbaiki dulu di K4, lalu ulangi langkah ini. `sehat: 0`, `app mati: 1`,
  `smoke app mati: 1` dengan `gagal memanggil http://127.0.0.1:58560/actuator/health`, dan
  `app naik lagi: 0`. Waktu smoke kurang lebih satu sampai dua detik di luar unduhan, bergantung mesinmu.
- **Gerbang 2:** Tanya mentee kenapa `down -v` sebaiknya tidak ada di skrip smoke: smoke
  boleh jalan di lingkungan yang bukan milik skripnya.
