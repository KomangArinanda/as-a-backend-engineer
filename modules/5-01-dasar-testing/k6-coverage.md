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

## Studi kasus (dipakai di halaman materi)
`Sapaan.untuk` punya line coverage penuh dari satu tes, tetapi satu cabang tak tercakup:
`panggilan == null` berujung `NullPointerException`. Tes sisi itu merah, hijau setelah nilai awal
`"Pelanggan"`. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah PR hanya menghapus 200 baris kelas data yang tidak pernah disentuh tes. Coverage naik
  dari 70% ke 78%. Apakah kualitas tes naik? Apa yang kamu tulis di komentar review?
- **Pertanyaan varian:** Satu tes integration menjalankan alur pesanan dan hanya menegaskan status `200`.
  Laporan menunjukkan `HargaService` 100% baris dan cabang. Apa yang sudah terbukti tentang
  `HargaService`, dan apa yang belum?
- **Kriteria tuntas:** Tidak: tes sama persis, yang mengecil hanya pembaginya. Komentar: angka naik karena
  kode dihapus, bukan karena ada perilaku baru yang dibuktikan. Varian: terbukti hanya bahwa semua
  baris dan cabang itu dijalankan tanpa membuat respons selain 200. Nilai harga belum ditegaskan;
  tulis unit test dengan hasil yang diharapkan.
- **Jawaban keliru yang lazim:** "Naik 8% berarti lebih aman." "100% berarti harganya benar."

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
  mengulang `K6Test` (tetap hijau; coverage hanya turun satu baris, `return 5` tidak lagi tercapai), lalu mengembalikannya dengan
  `cp src/main/java/lab/idp/toko/HitungOrder.java.bak src/main/java/lab/idp/toko/HitungOrder.java`, lalu
  `rm src/main/java/lab/idp/toko/HitungOrder.java.bak`. Pakai `cp`, bukan `mv`: `mv` membawa waktu ubah
  yang lama, jadi Maven tidak mengompilasi ulang dan kelas yang bermutasi tetap dipakai.
