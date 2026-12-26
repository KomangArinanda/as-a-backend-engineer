# K5. Waktu: java.time dan zona waktu [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Waktu itu licin karena ada dua pertanyaan berbeda. **"Kapan
  persisnya?"** (satu titik di garis waktu, sama untuk semua orang) dan
  **"jam dan tanggal berapa di dinding?"** (tergantung zona). Paket
  `java.time` memisahkan keduanya lewat tipe berbeda. Salah memilih tipe
  adalah sumber bug laporan yang meleset satu hari.
- **Mekanisme:** `Instant` = titik waktu absolut (UTC). Itu yang sebaiknya
  disimpan di database dan dikirim antar service. `LocalDate`/`LocalDateTime`
  = tanggal dan jam **tanpa zona**: tidak bisa jadi titik waktu sebelum
  ditempeli zona. `ZonedDateTime` = tanggal+jam+zona (`ZoneId.of("Asia/Jakarta")`).
  Mengubah Instant ke tanggal selalu butuh zona: `instant.atZone(zona).toLocalDate()`.
  `Duration` mengukur selang waktu (jam, menit). `Period` mengukur tanggal
  kalender. Objek `java.time` tidak bisa diubah. `LocalDate.now()` memakai
  zona **sistem** mesin, jadi hasilnya berbeda di server lain.
- **Analogi:** `Instant` itu koordinat GPS: sama bagi siapa pun. `LocalDate`
  itu tulisan di kalender dinding: bisa berbeda bergantung kamu berdiri di
  kota mana. Analogi ini berhenti di aturan zona: ada waktu musim panas dan
  aturan yang berubah, jadi pakai nama zona, bukan angka selisih sendiri.
- **Contoh konkret:** pesanan dibuat `2026-03-01T17:30:00Z`. Di UTC itu 1
  Maret. Di Jakarta (tujuh jam lebih maju dari UTC) itu sudah 2 Maret pukul 00:30. Laporan harian untuk tim di Jakarta
  harus mengelompokkan menurut zona Jakarta.
- **Salah kaprah umum:** (1) "`LocalDateTime` cukup untuk semua." Ia tidak
  tahu zona, jadi tidak jelas kapan persisnya. (2) "Simpan jam lokal di
  database." Simpan `Instant` atau UTC. (3) "`LocalDate.now()` selalu benar."
  Bergantung zona mesin. (4) "`Date` dan `Calendar` lama tidak masalah."
  Keduanya mudah salah dan bisa berubah, hindari di kode baru. (5) "Tambah
  satu bulan ke 31 Januari = 31 Februari." Hasilnya disesuaikan ke 28 Februari.
- **Tambahan di halaman:** Pada hari pergantian waktu musim panas,
  `plus(Period.ofDays(1))` menjaga jam dinding, `plus(Duration.ofDays(1))`
  menambah 24 jam. Studi kasus: tagihan berantai `plusMonths(1)` dari 31
  Januari menetap di tanggal 28; hitung dari tanggal mulai.
- **Pendalaman:** [S] `DateTimeFormatter` dan pola tampilan. [S] waktu musim
  panas dan `ZonedDateTime.plus`. [B] `Clock` untuk membuat kode mudah dites.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Voucher berlaku "sampai 31 Desember". Sistem menyimpan batasnya
  sebagai `Instant` `2026-12-31T00:00:00Z` dan pelanggan di Jakarta mengeluh
  vouchernya mati pukul 07.00 tanggal 31. Jelaskan, lalu tentukan batas yang
  benar.
- **Pertanyaan varian:** Tanggal lahir pelanggan: kamu simpan sebagai `Instant`
  atau `LocalDate`? Kenapa?
- **Kriteria tuntas:** `00:00Z` adalah pukul 07.00 di Jakarta, dan itu awal
  hari, bukan akhir. Batas yang benar: awal 1 Januari 2027 di `Asia/Jakarta`
  (`LocalDate.of(2027, 1, 1).atStartOfDay(zona).toInstant()`, yaitu
  `2026-12-31T17:00:00Z`), berlaku selama sekarang sebelum batas itu. Varian:
  `LocalDate`; itu tanggal kalender, bukan satu saat, dan konversi zona bisa
  menggesernya sehari.
- **Jawaban keliru yang lazim:** "Tambah tujuh jam." (tetap awal hari)
  "Semua tanggal harus `Instant`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Satu `Instant` `2026-03-01T17:30:00Z`
  diubah ke tanggal menurut UTC dan menurut Asia/Jakarta. Apakah tanggalnya
  sama? Berapa hasil `31 Januari + 1 bulan`?
- **Perintah:**
  ```
  cd ~/labs/java-modern
  cat > Waktu.java <<'EOF'
  import java.time.*;
  import java.time.format.DateTimeFormatter;

  public class Waktu {
      public static void main(String[] args) {
          Instant t = Instant.parse("2026-03-01T17:30:00Z");
          ZoneId jakarta = ZoneId.of("Asia/Jakarta");
          System.out.println("instant     : " + t);
          System.out.println("tanggal UTC : " + t.atZone(ZoneOffset.UTC).toLocalDate());
          System.out.println("tanggal WIB : " + t.atZone(jakarta).toLocalDate());
          System.out.println("jam WIB     : " + t.atZone(jakarta).toLocalTime());
          System.out.println("format      : " + t.atZone(jakarta).format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")));
          Duration d = Duration.between(t, t.plus(Duration.ofMinutes(90)));
          System.out.println("durasi      : " + d + " = " + d.toMinutes() + " menit");
          System.out.println("31 Jan + 1 bln: " + LocalDate.of(2026, 1, 31).plusMonths(1));
          LocalDateTime tanpaZona = LocalDateTime.of(2026, 3, 1, 12, 0);
          System.out.println("tanpa zona -> instant: " + tanpaZona.atZone(jakarta).toInstant());
      }
  }
  EOF
  java Waktu.java
  ```
- **Hasil diharapkan:** tanggal UTC `2026-03-01`, tanggal WIB `2026-03-02`,
  jam WIB `00:30`, durasi `PT1H30M = 90 menit`, `2026-02-28`, dan
  `2026-03-01T05:00:00Z`. Format bulan bisa berbeda sedikit tergantung
  bahasa mesin.
- **Gerbang 2:** Kalau mentee memprediksi tanggal sama: minta ia menghitung
  jam di Jakarta untuk 17:30 UTC. Tanya juga, kalau pesanan itu dihitung di
  laporan 1 Maret, siapa yang akan protes?
