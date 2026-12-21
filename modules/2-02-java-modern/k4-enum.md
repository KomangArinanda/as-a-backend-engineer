# K4. Enum: himpunan nilai yang tetap [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Enum** adalah tipe dengan himpunan nilai tetap yang kamu
  sebutkan sendiri, misalnya status pesanan `BARU, DIBAYAR, DIKIRIM, BATAL`.
  Enum menggantikan `String` atau angka ajaib untuk nilai seperti ini, sehingga
  salah ketik ketahuan saat kompilasi, bukan di production.
- **Mekanisme:** Tiap konstanta adalah objek tunggal. Enum boleh punya field,
  konstruktor, dan method (`aktif()`, `label()`). `values()` mengembalikan semua
  konstanta, `valueOf("NAMA")` mengubah teks jadi konstanta (melempar
  `IllegalArgumentException` kalau tidak ada). `switch` pada enum boleh tanpa
  `default` kalau semua konstanta tercakup, dan compiler memperingatkan bila
  ada yang terlewat. Bandingkan enum dengan `==` (aman, karena tunggal).
  `EnumMap` adalah Map cepat untuk kunci enum.
- **Analogi:** enum itu tombol pilihan di formulir (radio button): pengguna
  hanya bisa memilih yang tersedia, tidak bisa mengetik bebas. Analogi ini
  berhenti di data dari luar: teks dari JSON atau database tetap bisa
  salah, jadi `valueOf` perlu ditangani.
- **Contoh konkret:** `enum Status { BARU, DIBAYAR, DIKIRIM, BATAL }` dengan
  method `aktif()` yang mengembalikan `this != BATAL`. Aturan "pesanan aktif"
  hidup di satu tempat, bukan tersebar di banyak `if`.
- **Salah kaprah umum:** (1) "String konstan sudah cukup." `"DIBAYAR"` dan
  `"DIBAYARR"` sama-sama lolos kompilasi. (2) "Enum hanya daftar nama." Ia
  bisa punya perilaku. (3) "Menyimpan `ordinal()` ke database itu aman."
  Urutan konstanta berubah kalau ada yang disisipkan, dan data lama jadi
  salah. Simpan namanya. (4) "`valueOf` mengembalikan `null` kalau tidak
  ada." Ia melempar exception.
- **Pendalaman:** [S] `EnumMap` dan `EnumSet`. [S] enum dengan method abstrak
  per konstanta. [B] enum sebagai singleton.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim menyimpan status pesanan sebagai `String`. Ada baris di
  database dengan `"DIBAYARR"` (salah ketik) dan laporan diam-diam melewatkannya.
  Bagaimana enum mencegah ini, dan di titik mana kamu masih perlu berhati-hati?
- **Pertanyaan varian:** Kenapa menyimpan `ordinal()` ke database itu berbahaya?
- **Kriteria tuntas:** Dengan enum, kode hanya bisa menyebut konstanta yang
  ada, jadi salah ketik gagal saat kompilasi. Titik berhati-hati: saat
  mengubah teks dari luar (database, JSON) ke enum, `valueOf` melempar
  `IllegalArgumentException` bila tidak cocok, jadi tangani. Varian:
  `ordinal()` adalah nomor urut, yang bergeser kalau konstanta baru
  disisipkan, sehingga data lama berubah makna. Simpan nama konstanta.
- **Jawaban keliru yang lazim:** "Pakai `static final String` saja, sama."
  "Simpan angka, lebih hemat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Enum `Pesanan` punya label dan method
  `aktif()`. Apa keluaran loop atas `values()`? Apa yang terjadi pada
  `valueOf("DIBAYARR")`?
- **Perintah:**
  ```
  cd ~/labs/java-modern
  cat > Status.java <<'EOF'
  import java.util.*;

  public class Status {
      enum Pesanan {
          BARU("Baru dibuat"), DIBAYAR("Sudah dibayar"), DIKIRIM("Dalam pengiriman"), BATAL("Dibatalkan");
          private final String label;
          Pesanan(String label) { this.label = label; }
          String label() { return label; }
          boolean aktif() { return this != BATAL; }
      }
      static String langkah(Pesanan p) {
          return switch (p) {
              case BARU -> "tunggu pembayaran";
              case DIBAYAR -> "siapkan barang";
              case DIKIRIM -> "pantau kurir";
              case BATAL -> "tidak ada";
          };
      }
      public static void main(String[] args) {
          for (Pesanan p : Pesanan.values()) System.out.println(p + " | " + p.label() + " | aktif=" + p.aktif() + " | " + langkah(p));
          System.out.println(Pesanan.valueOf("DIBAYAR").ordinal());
          try { Pesanan.valueOf("DIBAYARR"); } catch (IllegalArgumentException e) { System.out.println("valueOf salah: " + e.getMessage()); }
          Map<Pesanan, Integer> hitung = new EnumMap<>(Pesanan.class);
          hitung.merge(Pesanan.BARU, 1, Integer::sum);
          System.out.println(hitung);
      }
  }
  EOF
  java Status.java
  ```
- **Hasil diharapkan:** empat baris `BARU | Baru dibuat | aktif=true | tunggu
  pembayaran` dan seterusnya (`BATAL` dengan `aktif=false`), lalu `1`, lalu
  `valueOf salah: No enum constant Status.Pesanan.DIBAYARR`, lalu `{BARU=1}`.
- **Gerbang 2:** Minta mentee menghapus satu `case` dari `switch` dan
  membaca pesan compiler. Lalu tanya kenapa itu keuntungan dibanding
  rangkaian `if` pada String.
