# K6. Observer: memberi tahu pihak lain tanpa mengenal mereka [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Setelah pesanan dibayar, sistem harus mengirim email, mengurangi
  stok, dan mencatat audit. Kalau `bayar()` memanggil ketiganya langsung, ia
  tahu terlalu banyak. **Observer** membalik hubungannya: penerbit menyimpan
  daftar pendengar dan memanggil semuanya saat ada kejadian. Penerbit tidak
  tahu siapa pendengarnya, dan pendengar baru bisa ditambah tanpa mengubah
  penerbit.
- **Mekanisme:** `List<Consumer<String>> pendengar`. `daftar(...)` menambah,
  `terbit(kejadian)` memanggil tiap pendengar secara berurutan. Pendengar
  boleh berupa lambda. Di Spring: `ApplicationEventPublisher.publishEvent(...)`
  dan `@EventListener`. **Bahaya:** secara bawaan semua pendengar berjalan di
  thread dan transaksi yang sama, jadi satu pendengar yang melempar exception
  menghentikan sisanya dan membatalkan penerbit.
- **Analogi:** Papan pengumuman RT: ketua menempel satu kertas, siapa pun
  yang berlangganan membacanya. Ketua tidak mengetuk pintu satu per satu.
  Analogi ini berhenti di satu titik: di papan, satu warga yang tidak membaca
  tidak mengganggu yang lain. Di kode, satu pendengar yang error bisa
  menghentikan semuanya.
- **Contoh konkret:** Tiga pendengar: email, audit (melempar error), stok. Saat
  `terbit("P1")`, email jalan, audit meledak, stok tidak pernah dipanggil.
- **Salah kaprah umum:** (1) "Observer membuat pendengar berjalan terpisah."
  Bawaannya tidak: semuanya berurutan di thread yang sama. (2) "Urutan
  pendengar tidak penting." Urutan daftar menentukan siapa yang kena dampak.
  (3) "Event cocok untuk semua hal." Kalau kamu butuh hasil dari pendengar
  atau jaminan semuanya sukses, panggilan langsung lebih jujur.
- **Pendalaman:** [S] Event asinkron dan konsekuensinya pada transaksi.
  [B] Reactive streams.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Setelah pesanan dibayar, ada tiga pendengar. Pendengar kedua
  melempar exception. Apa yang terjadi pada yang ketiga, dan pada pesanan?
  Bagaimana kamu mengamankannya?
- **Pertanyaan varian:** Tim memindahkan pendengar email ke luar transaksi
  supaya email tidak terkirim kalau pembayaran batal. Apa risikonya?
- **Kriteria tuntas:** Pendengar ketiga tidak berjalan, dan exception naik ke
  penerbit sehingga pembayaran ikut gagal (kalau satu transaksi). Pengamanan:
  tangkap exception per pendengar (`try/catch` di loop), catat, lanjutkan.
  Varian: email bisa hilang kalau proses mati sebelum terkirim, jadi perlu
  antrean atau percobaan ulang. Itu kompromi, bukan perbaikan gratis.
- **Jawaban keliru yang lazim:** "Pendengar berjalan di thread masing-masing."
  "Exception satu pendengar tidak mempengaruhi yang lain."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pendengar kedua melempar error. Baris
  mana yang tercetak, dan apakah "stok" muncul? Lalu bagaimana dengan versi aman?
- **Perintah:**
  ```
  cd ~/labs/pola
  cat > Amati.java <<'EOF'
  import java.util.*;
  import java.util.function.Consumer;

  public class Amati {
      static class Penerbit {
          private final List<Consumer<String>> pendengar = new ArrayList<>();
          void daftar(Consumer<String> p) { pendengar.add(p); }
          void terbit(String e) { for (Consumer<String> p : pendengar) p.accept(e); }
          void terbitAman(String e) {
              for (Consumer<String> p : pendengar) {
                  try { p.accept(e); }
                  catch (RuntimeException ex) { System.out.println("pendengar gagal: " + ex.getMessage()); }
              }
          }
      }

      public static void main(String[] args) {
          Penerbit pen = new Penerbit();
          pen.daftar(e -> System.out.println("email: struk " + e));
          pen.daftar(e -> { throw new IllegalStateException("audit gagal"); });
          pen.daftar(e -> System.out.println("stok: kurangi " + e));
          try { pen.terbit("P1"); }
          catch (IllegalStateException ex) { System.out.println("terbit gagal: " + ex.getMessage()); }
          System.out.println("--- aman ---");
          pen.terbitAman("P1");
      }
  }
  EOF
  java Amati.java
  ```
- **Hasil diharapkan:** `email: struk P1`, `terbit gagal: audit gagal`,
  `--- aman ---`, `email: struk P1`, `pendengar gagal: audit gagal`, `stok:
  kurangi P1`.
- **Gerbang 2:** Kalau mentee bilang "stok seharusnya tetap jalan": minta ia
  menunjuk baris di `terbit` yang membuat pengecualian keluar dari loop.
