# K6. Cakupan (coverage): apa yang diukur dan apa yang tidak [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Coverage** mengukur seberapa banyak kode produksi **dijalankan** saat tes
  berjalan: baris dan cabang (`if`) yang tersentuh. Ia **tidak** mengukur apakah tes
  memeriksa hasilnya. Coverage rendah memberi tahu bagian mana yang pasti tidak
  teruji. Coverage tinggi **tidak** membuktikan kode benar. Angka bukan tujuan, ia petunjuk.
- **Mekanisme:** **JaCoCo** memasang agent ke JVM tes, mencatat baris dan cabang yang
  dilewati, lalu membuat laporan (HTML dan CSV) di `target/site/jacoco/`. Dua ukuran
  yang kamu lihat: **line coverage** (baris yang dijalankan) dan **branch coverage** (tiap
  sisi `if`). Satu baris `if (a || b)` bisa tersentuh sementara satu cabangnya tidak. Tes
  tanpa assert (K3) tetap menaikkan coverage penuh. Jebakan mengejar angka: orang menulis
  tes yang hanya memanggil method, demi hijau di gerbang CI. Angka naik, kualitas tidak.
  JaCoCo tidak dikelola versinya oleh Boot, jadi kamu mencari versinya sendiri di Maven
  Central (cari `jacoco-maven-plugin`) dan menaruhnya di properti pom.
  TODO(verify): kebijakan versi plugin yang disarankan tim.
- **Analogi:** Daftar hadir kelas. Semua nama tercentang hadir, tetapi daftar itu tidak
  menunjukkan siapa yang mengerti pelajaran. Analogi ini berhenti di sini: hadir bukan
  perilaku yang bisa dimanipulasi dengan satu baris kode, coverage bisa.
- **Contoh konkret:** Satu tes tanpa assert yang memanggil semua jalur `HitungOrder`
  menghasilkan 0 baris tak tercakup, dan mutasi `>=` jadi `>` tetap lolos.
- **Salah kaprah umum:** (1) "100% coverage berarti bebas bug." Tidak: coverage
  mengukur eksekusi, bukan pembuktian. (2) "Targetkan angka tertentu di semua kelas."
  Angka yang dipaksa menghasilkan tes pengisi. (3) "Coverage rendah berarti tesnya jelek."
  Bisa berarti kode itu memang belum diuji, dan itu informasi yang berguna.
- **Pendalaman:** [S] pengecualian kelas (konfigurasi, DTO). [B] mutation testing
  (mengubah kode sengaja, lalu melihat tes yang gagal), yang menjawab pertanyaan "apakah
  tesmu bisa gagal".

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Laporan menunjukkan `OrderService` 100% line coverage, namun bug
  diskon lolos ke produksi. Jelaskan dua cara itu bisa terjadi. Lalu: manajer meminta
  "naikkan coverage jadi 90% minggu ini". Apa yang kamu lakukan, dan apa yang kamu laporkan?
- **Pertanyaan varian:** Kapan coverage rendah justru informasi yang paling berguna?
- **Kriteria tuntas:** (1) tes menyentuh baris tapi tidak menegaskan hasilnya (assert
  lemah atau tidak ada), (2) baris tersentuh tetapi cabang atau nilai batas tidak (hanya
  satu sisi `if`). Respons: pilih modul berisiko, tulis tes perilaku yang bermakna,
  laporkan angka disertai apa yang kini terbukti (bukan sekadar angka). Varian: coverage
  rendah di kode yang berisiko menunjuk celah nyata.
- **Jawaban keliru yang lazim:** "Tambah tes tanpa assert supaya angka naik."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Satu tes tanpa assert apa pun memanggil `total`
  dengan tiga subtotal berbeda dan menelan semua exception. Berapa baris
  `HitungOrder` yang tak tercakup? Apakah tes itu akan gagal kalau batas diskon diubah?
- **Perintah:** Pom lab memakai versi plugin yang kamu cari sendiri.
  ```
  cp $REPO/modules/5-01-dasar-testing/aset/pom-jacoco.xml pom.xml
  grep jacoco.plugin.version pom.xml
  ```
  Cek angka versi di properti itu terhadap Maven Central (cari `jacoco-maven-plugin`)
  dan ubah bila perlu. Lalu tulis tes tanpa assert:
  ```
  cat > src/test/java/lab/idp/latihan/K6Test.java <<'EOF'
  package lab.idp.latihan;

  import java.math.BigDecimal;
  import java.util.List;
  import lab.idp.toko.HitungOrder;
  import lab.idp.toko.HitungOrder.Item;
  import org.junit.jupiter.api.Test;

  class K6Test {

      @Test
      void menyentuhSemuaBaris() {
          var hitung = new HitungOrder();
          for (String harga : new String[] {"100.00", "500000.00", "1000000.00"}) {
              hitung.total(List.of(new Item("A", new BigDecimal(harga), 1)));
          }
          try {
              hitung.total(List.of());
          } catch (IllegalArgumentException e) {
              // ditelan
          }
          try {
              new Item("A", new BigDecimal("-1"), 1);
          } catch (IllegalArgumentException e) {
              // ditelan
          }
          try {
              new Item("A", BigDecimal.ONE, 0);
          } catch (IllegalArgumentException e) {
              // ditelan
          }
      }
  }
  EOF
  ```
  ```
  ./mvnw test -Dtest=K6Test 2>&1 | grep -E "Tests run:|BUILD"
  awk -F, 'NR>1 && $3 ~ /^HitungOrder/ {print $3, "baris_tak_tercakup=" $8, "cabang_tak_tercakup=" $6}' target/site/jacoco/jacoco.csv
  ```
- **Hasil diharapkan:** `Tests run: 1, Failures: 0`, `BUILD SUCCESS`, lalu dua baris:
  `HitungOrder.Item baris_tak_tercakup=0 cabang_tak_tercakup=1` dan
  `HitungOrder baris_tak_tercakup=0 cabang_tak_tercakup=1`. Semua baris tercakup, padahal
  tes tidak menegaskan apa pun. Dua cabang yang tersisa adalah pemeriksaan `null`
  (`harga == null` dan `items == null`) yang tidak pernah dilewati. Buka juga
  `target/site/jacoco/index.html` di browser.
- **Gerbang 2:** Kalau mentee mengira 0 baris tak tercakup berarti aman: minta ia
  menjalankan `sed -i.bak 's/compareTo(BATAS_5_PERSEN) >= 0/compareTo(BATAS_5_PERSEN) > 0/' src/main/java/lab/idp/toko/HitungOrder.java`,
  mengulang `K6Test` (tetap hijau, coverage tetap penuh), lalu mengembalikannya dengan
  `mv src/main/java/lab/idp/toko/HitungOrder.java.bak src/main/java/lab/idp/toko/HitungOrder.java`.
