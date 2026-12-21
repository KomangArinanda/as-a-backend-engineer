# Break-it

Hanya di lab (`~/labs/java-modern`, laptop atau VPS). Jalankan skill
`preflight` (kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos
review hasil. Jangan beri tahu mentee isi sabotase sebelum dia mencoba
mendiagnosis.

## Skenario 1: Laporan beda satu hari dengan keuangan
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):**
  ```
  cd ~/labs/java-modern
  cat > Harian.java <<'EOF'
  import java.math.BigDecimal;
  import java.time.*;
  import java.util.*;
  import java.util.stream.*;

  public class Harian {
      record Pesanan(String pelanggan, BigDecimal total, Instant dibuat) {}
      public static void main(String[] args) {
          List<Pesanan> data = List.of(
              new Pesanan("Ani", new BigDecimal("150000"), Instant.parse("2026-03-01T16:30:00Z")),
              new Pesanan("Budi", new BigDecimal("200000"), Instant.parse("2026-03-01T17:30:00Z")),
              new Pesanan("Citra", new BigDecimal("75000"), Instant.parse("2026-03-02T10:00:00Z")));
          Map<LocalDate, BigDecimal> perHari = data.stream().collect(
              Collectors.groupingBy(p -> p.dibuat().atZone(ZoneOffset.UTC).toLocalDate(), TreeMap::new,
                  Collectors.reducing(BigDecimal.ZERO, Pesanan::total, BigDecimal::add)));
          perHari.forEach((t, v) -> System.out.println(t + " " + v));
      }
  }
  EOF
  java Harian.java
  ```
  Beri tahu mentee: "Keuangan bilang 1 Maret seharusnya 150000 dan 2 Maret
  275000. Kenapa laporan kamu beda?"
- **Gejala:** Keluaran `2026-03-01 350000` dan `2026-03-02 75000`. Tidak ada
  error, hanya angka yang tidak cocok dengan keuangan.
- **Petunjuk 1 (penuntun):** Pesanan Budi dibuat `17:30` UTC. Jam berapa itu di
  Jakarta, dan tanggal berapa?
- **Petunjuk 2 (arah):** Lihat zona yang dipakai di `atZone(...)`. Siapa yang
  menentukan "hari" dalam laporan bisnis: server atau tim keuangan?
- **Akar masalah:** Pengelompokan memakai zona UTC, sedangkan bisnis
  menghitung "hari" menurut Asia/Jakarta. Pesanan dekat tengah malam
  Jakarta jatuh di tanggal berbeda.
- **Perbaikan benar:** `atZone(ZoneId.of("Asia/Jakarta"))` (zona bisnis
  diambil dari satu konstanta). Jangan menambah tujuh jam ke data atau
  mengganti zona server.
- **Pemulihan lab:** `rm -f Harian.java`
- **Pertanyaan pencegahan:** "Tes apa yang menangkap ini?" (Data dekat
  tengah malam di zona bisnis, bukan hanya siang hari.)

## Skenario 2: Job berhenti jam tiga pagi
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/java-modern
  cat > Cari.java <<'EOF'
  import java.util.*;

  public class Cari {
      record Pelanggan(int id, String email) {}
      static final List<Pelanggan> DB = List.of(new Pelanggan(1, "ani@contoh.id"), new Pelanggan(2, "budi@contoh.id"));
      static Optional<Pelanggan> cari(int id) { return DB.stream().filter(p -> p.id() == id).findFirst(); }

      public static void main(String[] args) {
          for (int id : new int[] {1, 2, 3}) {
              System.out.println("kirim ke " + cari(id).get().email());
          }
      }
  }
  EOF
  java Cari.java
  ```
- **Gejala:** Dua baris `kirim ke ...` lalu program mati dengan
  `NoSuchElementException: No value present`. Id 3 menghentikan seluruh job,
  termasuk pelanggan setelahnya.
- **Petunjuk 1 (penuntun):** Id mana yang memicu error, dan apa isi hasil
  `cari(3)`?
- **Petunjuk 2 (arah):** Tipe kembalian `cari` sudah memberi tahu bahwa hasilnya
  mungkin tidak ada. Apa yang dikerjakan baris pemanggil terhadap informasi itu?
- **Akar masalah:** `Optional.get()` dipanggil tanpa memeriksa kosong.
  Pelanggan 3 tidak ada, jadi Optional kosong dan `get()` melempar exception
  yang menghentikan loop.
- **Perbaikan benar:** Putuskan eksplisit: `ifPresent` atau `map` dan lewati
  yang tidak ada (kalau normal), atau `orElseThrow` dengan exception
  bermakna lalu tangani per id supaya satu data buruk tidak menghentikan
  semua (kalau salah). Jangan membungkus dengan `catch` kosong.
- **Pemulihan lab:** `rm -f Cari.java`
- **Pertanyaan pencegahan:** "Bagaimana kamu memastikan satu data buruk tidak
  menghentikan job batch penuh?" (Tangani per item, hitung yang gagal.)
