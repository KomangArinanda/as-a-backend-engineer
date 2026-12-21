# Break-it

Hanya di lab (`~/labs/pola`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil.
Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Metode yang belum ada malah gratis
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/pola
  cat > Bayar.java <<'EOF'
  import java.math.BigDecimal;
  import java.math.RoundingMode;

  public class Bayar {
      static BigDecimal biaya(String metode, BigDecimal jumlah) {
          if (metode.equals("TRANSFER")) return new BigDecimal("2500");
          else if (metode.equals("KARTU"))
              return jumlah.multiply(new BigDecimal("0.029")).setScale(0, RoundingMode.HALF_UP);
          else if (metode.equals("EWALLET"))
              return jumlah.multiply(new BigDecimal("0.015")).setScale(0, RoundingMode.HALF_UP);
          else return BigDecimal.ZERO;
      }

      public static void main(String[] args) {
          BigDecimal jumlah = new BigDecimal("100000");
          BigDecimal total = BigDecimal.ZERO;
          for (String m : new String[] {"KARTU", "QRIS", "EWALLET"}) {
              BigDecimal b = biaya(m, jumlah);
              System.out.println(m + " biaya=" + b);
              total = total.add(b);
          }
          System.out.println("pendapatan biaya=" + total);
      }
  }
  EOF
  java Bayar.java
  ```
  Beri tahu mentee: "QRIS belum kita dukung, tapi tadi pagi ada transaksi QRIS
  yang lolos dan biayanya nol. Kenapa tidak ada yang menolaknya?"
- **Gejala:** `QRIS biaya=0` dan `pendapatan biaya=4400`. Tidak ada error, tidak
  ada log. Transaksi yang seharusnya ditolak ikut diproses.
- **Petunjuk 1 (penuntun):** Ikuti `"QRIS"` di method `biaya`. Cabang mana yang
  dimasuki?
- **Petunjuk 2 (arah):** Apa yang dijanjikan `else` terakhir untuk semua
  kode yang tidak kamu kenal?
- **Akar masalah:** `else` terakhir mengembalikan `ZERO` untuk kode apa pun
  yang tidak dikenal, jadi kasus yang terlupa diam-diam dianggap gratis.
- **Perbaikan benar:** Pakai Factory/Strategy yang melempar
  `IllegalArgumentException` untuk kode asing (`dari(kode)`), dan tangani
  penolakannya di pemanggil. Jangan menambah cabang `QRIS` dengan biaya
  tebakan, dan jangan mempertahankan `else` yang menelan semuanya.
- **Pemulihan lab:** `rm -f Bayar.java`
- **Pertanyaan pencegahan:** "Tes apa yang menangkap ini?" (Kode metode yang
  tidak dikenal harus menghasilkan penolakan, bukan angka.)

## Skenario 2: Pengguna melihat sapaan orang lain
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/pola
  cat > Sesi.java <<'EOF'
  public class Sesi {
      static class Layanan {
          private String pengguna;
          void mulai(String u) { pengguna = u; }
          String sapa() { return "halo " + pengguna; }
      }

      static final Layanan TUNGGAL = new Layanan();

      static Thread request(String nama, long tunda, long baca) {
          return new Thread(() -> {
              try {
                  Thread.sleep(tunda);
                  TUNGGAL.mulai(nama);
                  Thread.sleep(baca);
                  System.out.println("request " + nama + " -> " + TUNGGAL.sapa());
              } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
          });
      }

      public static void main(String[] args) throws Exception {
          Thread a = request("Ani", 0, 200);
          Thread b = request("Budi", 100, 200);
          a.start(); b.start();
          a.join(); b.join();
      }
  }
  EOF
  java Sesi.java
  ```
  Beri tahu mentee: "Ani melapor dapat sapaan 'halo Budi'. Di komputermu
  sendiri tidak pernah terjadi."
- **Gejala:** `request Ani -> halo Budi` dan `request Budi -> halo Budi`. Hanya
  terjadi karena dua request tumpang tindih. Sendirian, hasilnya benar.
- **Petunjuk 1 (penuntun):** Berapa objek `Layanan` yang ada, dan siapa saja
  yang memakainya?
- **Petunjuk 2 (arah):** Di mana nama pengguna disimpan, dan siapa lagi yang
  bisa menimpanya antara `mulai` dan `sapa`?
- **Akar masalah:** Singleton `TUNGGAL` menyimpan `pengguna` di field. Dua
  request memakai objek yang sama, jadi request kedua menimpa data request
  pertama sebelum dibaca.
- **Perbaikan benar:** Jangan simpan data per request di field singleton.
  Terima `pengguna` sebagai parameter (`sapa(String pengguna)`) atau pakai
  variabel lokal. Jangan menambah `synchronized` pada semua method atau
  memperpanjang `sleep`.
- **Pemulihan lab:** `rm -f Sesi.java`
- **Pertanyaan pencegahan:** "Kenapa bug ini lolos di staging?" (Staging
  jarang punya request bersamaan, dan tes dijalankan satu per satu.)
