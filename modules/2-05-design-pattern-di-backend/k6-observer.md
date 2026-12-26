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
- **Fakta di halaman:** Tanpa pendengar, `terbit` tidak melakukan apa-apa dan
  tidak error. Pendengar jalan di thread penerbit. Studi kasus: `daftar(...)`
  dipanggil tiap akun dibuat, jadi surel terkirim 1, 2, lalu 3 kali.
  TODO(verify): potongan Spring (`publishEvent`, `@EventListener`) di halaman
  belum dijalankan.
- **Salah kaprah umum:** (1) "Observer membuat pendengar berjalan terpisah."
  Bawaannya tidak: semuanya berurutan di thread yang sama. (2) "Urutan
  pendengar tidak penting." Urutan daftar menentukan siapa yang kena dampak.
  (3) "Event cocok untuk semua hal." Kalau kamu butuh hasil dari pendengar
  atau jaminan semuanya sukses, panggilan langsung lebih jujur.
- **Pendalaman:** [S] Event asinkron dan konsekuensinya pada transaksi.
  [B] Reactive streams.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pendengar kirim email butuh 3 detik, jadi tim
  menjalankannya di thread lain. Penerbit masih membungkus `terbit(...)` dengan
  `try/catch`. Apa yang berubah kalau email gagal, dan apa yang kamu tambahkan?
- **Pertanyaan varian:** Penerbit mengirim objek `Pesanan` yang bisa diubah.
  Pendengar pertama mengganti alamatnya. Apa yang dilihat pendengar kedua, dan
  bagaimana mencegahnya?
- **Kriteria tuntas:** Exception terjadi di thread lain, jadi `catch` milik
  penerbit tidak pernah melihatnya. Tangkap dan catat di dalam tugas itu
  sendiri, dan pikirkan percobaan ulang atau antrean supaya tidak hilang.
  Varian: semua pendengar memegang objek yang sama, jadi yang kedua melihat
  alamat yang sudah diganti. Kirim data yang tidak bisa diubah (record, dengan
  `List.copyOf` untuk list).
- **Jawaban keliru yang lazim:** "`try/catch` di penerbit tetap menangkap."
  "Tiap pendengar dapat salinan sendiri."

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
