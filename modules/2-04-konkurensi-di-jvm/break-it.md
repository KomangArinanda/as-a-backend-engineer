# Break-it

Hanya di lab (`~/labs/jvm-lab`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil.
Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Stok kembali negatif
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/jvm-lab
  cat > Stok.java <<'EOF'
  import java.util.concurrent.*;

  public class Stok {
      static int stok = 10;

      static boolean beli() {
          if (stok > 0) {
              try { Thread.sleep(1); } catch (InterruptedException e) {}
              stok--;
              return true;
          }
          return false;
      }

      public static void main(String[] args) throws Exception {
          ExecutorService pool = Executors.newFixedThreadPool(20);
          for (int i = 0; i < 20; i++) pool.submit(Stok::beli);
          pool.shutdown();
          pool.awaitTermination(5, TimeUnit.SECONDS);
          System.out.println("stok akhir: " + stok);
      }
  }
  EOF
  java Stok.java
  ```
- **Gejala:** `stok akhir:` bernilai negatif (mis. -8), padahal stok awal 10
  dan hanya 20 pembeli. Dijalankan ulang, angkanya bisa berbeda.
- **Petunjuk 1 (penuntun):** Di method `beli()`, ada dua langkah: cek dan
  ubah. Apa yang bisa terjadi di antara keduanya kalau 20 thread masuk bersamaan?
- **Petunjuk 2 (arah):** Cari cara membuat cek dan ubah menjadi satu gerakan
  yang tidak bisa disela. Ada dua jalan yang sudah kamu lihat di modul ini.
- **Akar masalah:** cek-lalu-ubah tidak atomik. Banyak thread lolos
  `stok > 0` sebelum satu pun sempat mengurangi.
- **Perbaikan benar:** `AtomicInteger` dengan loop `compareAndSet`, atau
  `synchronized` pada `beli()`. Perbaikan yang salah: menambah `volatile`
  atau mengurangi `sleep` (hanya menyembunyikan jendela waktunya).
- **Pemulihan lab:** `rm -f Stok.java`
- **Pertanyaan pencegahan:** "Bagaimana kamu menulis tes yang menangkap bug ini
  sebelum production?" (Banyak thread, banyak pengulangan, cek invarian di akhir.)

## Skenario 2: Service macet tanpa error
- **Prasyarat:** skenario 1 sudah dipulihkan. `jcmd` ada.
- **Sabotase (perintah):**
  ```
  cd ~/labs/jvm-lab
  cat > Macet.java <<'EOF'
  import java.util.concurrent.*;

  public class Macet {
      public static void main(String[] args) throws Exception {
          ExecutorService pool = Executors.newFixedThreadPool(2);
          for (int i = 0; i < 2; i++) pool.submit(() -> tungguAnak(pool));
          System.out.println("dua task diserahkan, menunggu...");
          Thread.sleep(60_000);
      }
      static void tungguAnak(ExecutorService pool) {
          try { pool.submit(() -> "anak").get(); } catch (Exception e) {}
      }
  }
  EOF
  java Macet.java
  ```
- **Gejala:** Program mencetak satu baris lalu diam selama satu menit.
  CPU hampir 0%. Tidak ada error.
- **Petunjuk 1 (penuntun):** Saat program diam, buka terminal kedua. Alat JDK
  apa yang menampilkan apa yang sedang dikerjakan tiap thread?
- **Petunjuk 2 (arah):** `jcmd <pid> Thread.print`. Cari thread `pool-1-thread-1`
  dan `pool-1-thread-2`. Statusnya apa, dan sedang menunggu apa (`FutureTask`)?
- **Akar masalah:** Dua task induk memegang kedua thread pool, lalu masing-masing
  menunggu task anak di pool yang sama. Anak tidak pernah dapat thread.
  Deadlock (macet selamanya).
- **Perbaikan benar:** Jangan menunggu hasil task lain di pool yang sama.
  Pisahkan pool untuk task anak, atau pakai `CompletableFuture` tanpa `get()`
  yang memblokir. Menaikkan ukuran pool hanya menunda masalahnya.
- **Pemulihan lab:** `pkill -f Macet.java; rm -f Macet.java`
- **Pertanyaan pencegahan:** "Alarm atau metrik apa yang memberi tahu kamu pool
  macet sebelum pelanggan melapor?" (Jumlah thread aktif dan panjang antrean.)
