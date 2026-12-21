# Break-it

Hanya di lab (`~/labs/java-dasar`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil.
Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Kupon yang bisa dipakai dua kali
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/java-dasar
  cat > Kupon.java <<'EOF'
  import java.util.*;

  public class Kupon {
      static class Kode { final String isi; Kode(String isi) { this.isi = isi; } }

      public static void main(String[] args) {
          Set<Kode> terpakai = new HashSet<>();
          terpakai.add(new Kode("HEMAT10"));
          boolean bolehLagi = !terpakai.contains(new Kode("HEMAT10"));
          System.out.println("kupon HEMAT10 boleh dipakai lagi? " + bolehLagi);
      }
  }
  EOF
  java Kupon.java
  ```
- **Gejala:** Tercetak `true`. Padahal kupon `HEMAT10` sudah dicatat sebagai
  terpakai. Tidak ada error.
- **Petunjuk 1 (penuntun):** `contains` mencari objek yang "sama". Menurut
  Java, kapan dua objek `Kode` dianggap sama?
- **Petunjuk 2 (arah):** Bandingkan `new Kode("A").equals(new Kode("A"))`.
  Lalu lihat bagaimana kelas `Kode` didefinisikan: ada `equals`? Ada `hashCode`?
- **Akar masalah:** `Kode` tidak punya `equals` dan `hashCode`, jadi dua
  objek isi sama dianggap berbeda (perbandingan alamat).
- **Perbaikan benar:** Jadikan `Kode` sebuah `record Kode(String isi) {}`, atau
  tulis `equals` dan `hashCode` berdasarkan `isi`. Jangan mengakali dengan
  menyimpan `String` mentah tanpa memahami kenapa.
- **Pemulihan lab:** `rm -f Kupon.java`
- **Pertanyaan pencegahan:** "Tes apa yang menangkap ini sebelum production?"
  (Masukkan dua objek berbeda dengan isi sama, pastikan dianggap satu.)

## Skenario 2: Impor yang "sukses" tapi kurang
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/java-dasar
  cat > Impor.java <<'EOF'
  import java.math.BigDecimal;
  import java.util.*;

  public class Impor {
      public static void main(String[] args) {
          List<String> baris = List.of("Kaus;75000", "Topi;empat puluh", "Tas;120000", "Syal;", "Jaket;300000");
          BigDecimal total = BigDecimal.ZERO;
          int masuk = 0;
          for (String b : baris) {
              try {
                  BigDecimal harga = new BigDecimal(b.split(";")[1]);
                  total = total.add(harga); masuk++;
              } catch (Exception e) { }
          }
          System.out.println("selesai. diimpor=" + masuk + " total=" + total);
      }
  }
  EOF
  java Impor.java
  ```
- **Gejala:** Tercetak `selesai. diimpor=3 total=495000`. Daftar berisi 5 baris,
  tetapi tidak ada tanda dua baris hilang. Tidak ada error.
- **Petunjuk 1 (penuntun):** Lima baris masuk, tiga yang tercatat. Ke mana
  dua sisanya pergi, dan siapa yang tahu?
- **Petunjuk 2 (arah):** Lihat blok `catch`. Cetak `e` di dalamnya untuk
  tahu exception apa saja yang terjadi. Apakah semuanya jenis yang sama?
- **Akar masalah:** `catch (Exception e) { }` menelan dua exception berbeda
  (`NumberFormatException` dan `ArrayIndexOutOfBoundsException`) tanpa
  mencatat apa pun.
- **Perbaikan benar:** Tangkap tipe yang spesifik, catat nomor baris dan
  alasannya, hitung yang gagal, dan laporkan di ringkasan (seperti `KatalogMini`).
  Memeriksa jumlah kolom lebih dulu mencegah `ArrayIndexOutOfBoundsException`
  sejak awal.
- **Pemulihan lab:** `rm -f Impor.java`
- **Pertanyaan pencegahan:** "Metrik atau cek apa yang membuat impor yang
  kehilangan baris langsung ketahuan?" (Jumlah baris masuk vs jumlah baris
  diproses, error yang dihitung.)
