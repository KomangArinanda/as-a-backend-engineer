# Break-it

Hanya di lab (`~/labs/jvm-lab`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil.
Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Memori naik terus
- **Prasyarat:** tugas mandiri lolos review hasil. JDK dan `jcmd` ada.
- **Sabotase (perintah):** mentor menulis `Pelayan.java` ke lab, lalu meminta
  mentee menjalankannya tanpa membuka isinya:
  ```
  cd ~/labs/jvm-lab
  cat > Pelayan.java <<'EOF'
  import java.util.HashMap;
  import java.util.Map;

  public class Pelayan {
      static final Map<Long, byte[]> HASIL = new HashMap<>();
      public static void main(String[] args) throws Exception {
          long id = 0;
          while (true) {
              id++;
              HASIL.put(id, new byte[20_000]);
              if (id % 200 == 0) System.out.println("request " + id + " selesai");
              Thread.sleep(10);
          }
      }
  }
  EOF
  java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=$HOME/labs/jvm-lab/dumps Pelayan.java
  ```
- **Gejala:** Log "request N selesai" berjalan lancar sekitar setengah menit
  (kurang lebih 3.000 request), lalu program mati dengan
  `java.lang.OutOfMemoryError: Java heap space` dan muncul file `.hprof`.
  TODO(verify): waktu pasti di VPS.
- **Petunjuk 1 (penuntun):** Jalankan ulang, dan selagi jalan, lihat objek
  apa yang paling banyak di heap. Alat apa dari JDK yang bisa melakukannya?
- **Petunjuk 2 (arah):** `jcmd <pid> GC.class_histogram | head`. Kelas apa
  yang jumlahnya naik terus tiap kamu ulang perintahnya? Sekarang buka kode:
  siapa yang menahan array itu supaya tidak dibuang GC?
- **Akar masalah:** `HASIL` adalah field `static` (GC root) yang terus diisi
  dan tidak pernah dikurangi, jadi tiap hasil tetap terjangkau selamanya.
- **Perbaikan benar:** Jangan menyimpan hasil per request tanpa batas. Pilih:
  tidak menyimpan, atau pakai cache berbatas (mis. `LinkedHashMap` dengan
  `removeEldestEntry`, atau library cache dengan ukuran maksimum dan TTL).
  Menaikkan `-Xmx` atau me-restart tiap malam bukan perbaikan.
- **Pemulihan lab:** `rm -f Pelayan.java dumps/*.hprof`
- **Pertanyaan pencegahan:** "Metrik atau alarm apa yang memberi tahu kamu
  memori naik terus beberapa jam sebelum service mati?"

## Skenario 2: Kelas yang hilang di server
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):** mentor menyiapkan dua kelas, membangunnya, lalu
  menghapus satu hasil build, seperti jar yang tidak lengkap di server:
  ```
  mkdir -p ~/labs/jvm-lab/hilang && cd ~/labs/jvm-lab/hilang
  cat > Util.java <<'EOF'
  public class Util { static String salam() { return "halo"; } }
  EOF
  cat > Main.java <<'EOF'
  public class Main { public static void main(String[] a) { System.out.println(Util.salam()); } }
  EOF
  javac Main.java Util.java && java Main
  rm Util.class
  ```
  Lalu minta mentee menjalankan `java Main` dan mendiagnosisnya.
- **Gejala:** `Exception in thread "main" java.lang.NoClassDefFoundError: Util`,
  dengan `Caused by: java.lang.ClassNotFoundException: Util`. Padahal
  `Util.java` jelas ada di folder yang sama.
- **Petunjuk 1 (penuntun):** Baca pesan pertama. Apa yang dicari JVM dan di mana
  ia mencarinya? `.java` atau `.class`?
- **Petunjuk 2 (arah):** `ls` folder itu. Bandingkan dengan hasil
  `java -Xlog:class+load:file=load.log Main`. Kelas mana yang berhasil dimuat sebelum gagal? (`load.log` panjang: `grep -E 'Main|Util' load.log`.)
- **Akar masalah:** JVM mencari `Util.class` di classpath saat `Main` pertama kali
  memakainya. Berkasnya tidak ada, jadi gagal. Kode sumber tidak dipakai saat runtime.
- **Perbaikan benar:** Bangun ulang semua kelas (`javac Main.java Util.java`) atau,
  di project sungguhan, pastikan jar berisi semua kelas dan dependency
  berskop runtime (lihat `1-01`: `unzip -l` dan `dependency:tree`). Jangan
  menyalin berkas `.class` sembarangan ke server.
- **Pemulihan lab:** `cd ~/labs/jvm-lab && rm -rf hilang`
- **Pertanyaan pencegahan:** "Bagaimana kamu mendeteksi jar yang tidak lengkap
  sebelum sampai di production, misalnya di CI?"
