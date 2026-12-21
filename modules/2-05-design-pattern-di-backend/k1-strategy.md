# K1. Strategy: ganti cara kerja tanpa `if/else` berantai [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Satu pekerjaan, banyak cara melakukannya. Hitung biaya transfer
  tetap Rp2.500, kartu 2,9%, e-wallet 1,5%. **Strategy** memisahkan "pekerjaan"
  dari "caranya": kamu membuat satu interface, tiap cara jadi satu
  implementasi, dan pemanggil memilih salah satu. Daftar `if/else` yang
  tumbuh tiap ada metode baru berubah menjadi daftar implementasi.
- **Mekanisme:** Interface dengan satu method (`Biaya.hitung(jumlah)`). Tiap
  cara menjadi class, record, atau **lambda** (interface satu method boleh
  ditulis sebagai lambda, lihat `2-02`). Pemilih menyimpannya di `Map<String,
  Biaya>` atau menerimanya sebagai parameter. `Comparator` adalah Strategy yang
  sudah kamu pakai: `list.sort(strategiUrut)`. Menambah cara baru berarti
  menambah satu entri, tanpa menyentuh kode pemanggil.
- **Analogi:** Navigasi di ponsel: tujuan sama, kamu memilih rute mobil, motor,
  atau jalan kaki. Aplikasinya tidak ditulis ulang tiap ganti rute. Analogi ini
  berhenti di satu titik: ponsel selalu menawarkan rute, sedangkan kodemu harus
  memutuskan apa yang terjadi kalau kamu memilih rute yang tidak ada.
- **Contoh konkret:** `biayaLama("EWALLET", jumlah)` jatuh ke `else` dan
  mengembalikan 0, karena yang menulis lupa menambah cabang. Dengan `Map`,
  `STRATEGI.get("QRIS")` mengembalikan `null` dan ketahuan di tempat yang jelas.
- **Salah kaprah umum:** (1) "Strategy berarti harus membuat banyak class."
  Lambda cukup untuk cara yang pendek. (2) "`if/else` selalu buruk." Dua cabang
  yang jarang berubah lebih jelas ditulis langsung. (3) "Cabang `else` terakhir
  aman sebagai nilai bawaan." Ia menelan kasus yang kamu lupa, diam-diam.
- **Pendalaman:** [S] Strategy dengan `enum` yang punya method. [S] Kode yang
  memakai Spring menyuntikkan semua implementasi sebagai `Map<String, Biaya>`.
  [B] State pattern dan bedanya dengan Strategy.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim menambah metode bayar QRIS minggu depan, dan bulan depan
  dua lagi. Kode sekarang `if/else` di satu method berisi 40 baris. Kenapa
  Strategy lebih aman, dan apa yang harus dilakukan kode saat kode metode tidak
  dikenal?
- **Pertanyaan varian:** Kamu punya `list.sort(...)` yang butuh urutan berbeda
  di tiga layar. Di mana Strategy-nya, dan apa yang kamu tulis sendiri?
- **Kriteria tuntas:** Strategy membuat tiap cara berdiri sendiri: menambah
  cara baru tidak mengubah cara lama dan tidak mengubah pemanggil, jadi risiko
  salah edit turun. Kode tidak dikenal harus ditolak dengan jelas (exception
  atau error), bukan jatuh ke nilai bawaan. Varian: `Comparator` yang kamu
  berikan ke `sort` adalah Strategy-nya. Yang kamu tulis hanya pembanding
  (lambda), urutannya dikerjakan `sort`.
- **Jawaban keliru yang lazim:** "Strategy dipakai supaya kode lebih cepat."
  "Cukup menambah `else if` baru."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Versi `if/else` dan versi `Map` dijalankan
  untuk tiga metode. Di baris mana hasil keduanya berbeda, dan kenapa? Apa
  hasil pengurutan nama menurut panjang, dari terpanjang?
- **Perintah:**
  ```
  mkdir -p ~/labs/pola && cd ~/labs/pola
  cat > Strategi.java <<'EOF'
  import java.math.BigDecimal;
  import java.math.RoundingMode;
  import java.util.*;

  public class Strategi {
      interface Biaya { BigDecimal hitung(BigDecimal jumlah); }

      static BigDecimal biayaLama(String metode, BigDecimal jumlah) {
          if (metode.equals("TRANSFER")) return new BigDecimal("2500");
          else if (metode.equals("KARTU"))
              return jumlah.multiply(new BigDecimal("0.029")).setScale(0, RoundingMode.HALF_UP);
          else return BigDecimal.ZERO;
      }

      static final Map<String, Biaya> STRATEGI = Map.of(
          "TRANSFER", j -> new BigDecimal("2500"),
          "KARTU", j -> j.multiply(new BigDecimal("0.029")).setScale(0, RoundingMode.HALF_UP),
          "EWALLET", j -> j.multiply(new BigDecimal("0.015")).setScale(0, RoundingMode.HALF_UP));

      public static void main(String[] args) {
          BigDecimal jumlah = new BigDecimal("100000");
          for (String m : List.of("TRANSFER", "KARTU", "EWALLET")) {
              System.out.println(m + " lama=" + biayaLama(m, jumlah) + " baru=" + STRATEGI.get(m).hitung(jumlah));
          }
          List<String> nama = new ArrayList<>(List.of("budi", "Ani", "citra"));
          nama.sort(Comparator.comparing(String::length).reversed());
          System.out.println(nama);
      }
  }
  EOF
  java Strategi.java
  ```
- **Hasil diharapkan:** `TRANSFER lama=2500 baru=2500`, `KARTU lama=2900
  baru=2900`, `EWALLET lama=0 baru=1500`, lalu `[citra, budi, Ani]`.
  Versi lama menelan EWALLET sebagai 0 tanpa error.
- **Gerbang 2:** Kalau mentee menjawab bahwa hasilnya sama: minta ia membaca
  baris `EWALLET` dan bertanya cabang mana yang dimasuki di `biayaLama`.
