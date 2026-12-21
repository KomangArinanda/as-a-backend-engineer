# K5. Decorator dan Proxy: membungkus tanpa mengubah isi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kamu ingin menambah kerja di sekitar sebuah objek (log, diskon,
  coba ulang, transaksi) tanpa mengubah class aslinya. **Decorator** adalah
  objek yang punya interface sama dengan yang dibungkus, menyimpan objek asli
  di dalamnya, dan menambah sesuatu sebelum atau sesudah meneruskan panggilan.
  **Proxy** adalah bentuk dekat: pembungkus yang mengatur akses, dan boleh
  dibuat otomatis lewat reflection (kamu sudah melihatnya di `2-02`).
- **Mekanisme:** `record PakaiLog(Metode dalam)` mengimplementasikan `Metode`.
  Method-nya memanggil `dalam.biaya(...)` lalu mencetak. Pembungkus bisa
  ditumpuk: `new PakaiLog(new PakaiDiskon(new Dasar(...)))`. **Urutan
  menentukan hasil**: log di luar melihat angka akhir, log di dalam melihat
  angka sebelum diskon. Contoh JDK: `new BufferedReader(new FileReader(...))`
  dan `Collections.unmodifiableList(...)`. Spring membungkus bean dengan proxy
  untuk `@Transactional` dan `@Cacheable`.
- **Analogi:** Casing ponsel: ponselnya tetap sama, casing menambah
  perlindungan, dan kamu bisa menumpuk pelindung layar di bawahnya. Analogi
  ini berhenti di satu titik: pelindung layar harus dipasang sebelum casing,
  sedangkan di kode, urutan bungkus kamu pilih sendiri dan efeknya berbeda.
- **Contoh konkret:** `PakaiLog(PakaiDiskon(Dasar(2500), 1000))` mencetak
  keluaran akhir `1500`. `PakaiDiskon(PakaiLog(Dasar(2500)), 1000)` mencetak
  `2500` di log, lalu hasil akhirnya tetap `1500`.
- **Salah kaprah umum:** (1) "Decorator itu pewarisan (`extends`)." Pewarisan
  tidak bisa ditumpuk dan tidak bisa dipilih saat jalan. (2) "Urutan bungkus
  tidak berpengaruh." Berpengaruh pada apa yang tiap lapisan lihat. (3)
  "Pembungkus boleh mengubah arti method." Ia harus tetap memenuhi janji
  interface.
- **Pendalaman:** [S] Decorator yang menambah *retry* dan *timeout*. [S] Proxy
  untuk akses lambat (*lazy loading*). [B] Aspect-oriented programming.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu ingin menambah log ke 8 implementasi metode bayar.
  Kenapa menulis log di tiap implementasi buruk, dan apa yang kamu tulis dengan
  Decorator?
- **Pertanyaan varian:** Decorator log ditaruh di luar diskon lalu dipindah ke
  dalam. Apa yang berubah pada log, dan apakah hasil akhir berubah?
- **Kriteria tuntas:** Menulis log di 8 tempat berarti 8 kali menyalin dan
  tiap tambahan baru bisa lupa. Satu `PakaiLog` yang membungkus `Metode` apa
  pun cukup, dan implementasi aslinya tidak disentuh. Varian: log di luar
  melihat angka setelah diskon, log di dalam melihat angka sebelum diskon.
  Hasil akhir sama karena diskon dan log tidak saling mengubah.
- **Jawaban keliru yang lazim:** "Buat subclass `MetodeKartuDenganLog`."
  "Taruh log di class dasar semua metode."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dua susunan bungkus untuk biaya dasar 2500
  dan diskon 1000. Apa yang dicetak log di tiap susunan, dan berapa hasil
  akhirnya?
- **Perintah:**
  ```
  cd ~/labs/pola
  cat > Hias.java <<'EOF'
  import java.math.BigDecimal;

  public class Hias {
      interface Metode { BigDecimal biaya(BigDecimal jumlah); }

      record Dasar(BigDecimal tetap) implements Metode {
          public BigDecimal biaya(BigDecimal j) { return tetap; }
      }
      record PakaiDiskon(Metode dalam, BigDecimal potongan) implements Metode {
          public BigDecimal biaya(BigDecimal j) {
              return dalam.biaya(j).subtract(potongan).max(BigDecimal.ZERO);
          }
      }
      record PakaiLog(Metode dalam, String label) implements Metode {
          public BigDecimal biaya(BigDecimal j) {
              BigDecimal hasil = dalam.biaya(j);
              System.out.println("[" + label + "] " + j + " -> " + hasil);
              return hasil;
          }
      }

      public static void main(String[] args) {
          BigDecimal seratus = new BigDecimal("100000");
          Metode dasar = new Dasar(new BigDecimal("2500"));
          BigDecimal seribu = new BigDecimal("1000");

          Metode logLuar = new PakaiLog(new PakaiDiskon(dasar, seribu), "luar");
          System.out.println("akhir " + logLuar.biaya(seratus));

          Metode logDalam = new PakaiDiskon(new PakaiLog(dasar, "dalam"), seribu);
          System.out.println("akhir " + logDalam.biaya(seratus));
      }
  }
  EOF
  java Hias.java
  ```
- **Hasil diharapkan:** `[luar] 100000 -> 1500`, `akhir 1500`, `[dalam] 100000
  -> 2500`, `akhir 1500`.
- **Gerbang 2:** Kalau mentee tidak bisa menjelaskan angka `2500` di log
  `dalam`: minta ia menggambar susunan bungkus dari luar ke dalam dan
  menandai di lapisan mana angka diskon sudah dikurangkan.
