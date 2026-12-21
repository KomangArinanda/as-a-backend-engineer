# K6. Exception: menangkap, melempar, dan tidak menelan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Exception** adalah cara Java melaporkan "sesuatu yang tidak
  seharusnya terjadi". Saat dilempar, program berhenti di titik itu dan
  naik ke pemanggil sampai ada `catch` yang menangani, atau program mati
  dengan **stack trace**. Kamu menangkap exception untuk **memutuskan apa
  yang harus kamu kerjakan**, bukan untuk membuat error tidak terlihat.
- **Mekanisme:** `try { ... } catch (Tipe e) { ... } finally { ... }`.
  `finally` selalu jalan, dipakai untuk bersih-bersih. Exception **checked**
  (turunan `Exception`, mis. `IOException`) wajib ditangani atau dideklarasikan
  `throws`. Exception **unchecked** (turunan `RuntimeException`, mis.
  `NullPointerException`) tidak wajib. `try-with-resources` menutup
  resource (`AutoCloseable`) otomatis, dalam urutan terbalik dari pembukaannya.
  Kamu bisa membuat exception sendiri (`extends RuntimeException`) untuk
  kesalahan bisnis. Stack trace dibaca dari atas: baris pertama adalah apa
  yang gagal, baris-baris di bawahnya adalah siapa yang memanggil.
- **Analogi:** exception itu alarm kebakaran. Kalau kamu mencopot baterainya
  (`catch (Exception e) {}`), tidak ada yang berbunyi, tetapi apinya tetap ada.
  Analogi ini berhenti di tindakan: alarm tidak memadamkan api, kamu yang
  memutuskan: evakuasi, padamkan, atau panggil bantuan.
- **Contoh konkret:** impor CSV: baris dengan angka salah melempar
  `NumberFormatException`. Kamu menangkapnya per baris, mencatat nomor baris
  dan alasannya, lalu lanjut ke baris berikutnya. Di akhir, ringkasan melaporkan
  berapa baris gagal.
- **Salah kaprah umum:** (1) "`catch (Exception e) {}` membuat program lebih
  stabil." Ia menyembunyikan bug. Hasilnya salah tanpa jejak. (2) "Tangkap
  `Exception` saja supaya aman." Tangkap tipe yang kamu tahu cara menanganinya.
  (3) "Cetak stack trace lalu lanjut itu cukup." Pastikan hasilnya tetap benar
  atau gagal dengan jelas. (4) "`finally` bisa dilewati." Ia jalan juga saat
  exception dilempar atau ada `return`.
- **Pendalaman:** [S] membungkus exception dengan penyebab (`new X("...", e)`)
  supaya jejak asli tidak hilang. [S] pemetaan exception ke HTTP status di
  Track 1. [B] *suppressed exception*.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Impor 5 baris berakhir dengan "selesai, 3 diimpor" tanpa
  pesan error. Kodenya membungkus parsing dengan `catch (Exception e) {}`.
  Kenapa ini berbahaya dan apa yang kamu ubah?
- **Pertanyaan varian:** `try-with-resources` membuka resource A lalu B.
  Terjadi exception di dalam blok. Dalam urutan apa keduanya ditutup?
- **Kriteria tuntas:** Dua baris hilang tanpa jejak, jadi data tidak lengkap
  dan tidak ada yang tahu. Perbaikan: tangkap tipe spesifik, catat baris
  dan alasan, hitung yang gagal, dan laporkan di ringkasan. Varian: B ditutup
  dulu, lalu A (terbalik dari urutan buka), sebelum `catch` jalan.
- **Jawaban keliru yang lazim:** "Tambah `printStackTrace()` di `catch` kosong."
  (Masih lanjut dengan hasil salah.) "Tangkap `Throwable`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Urutan cetakan apa yang muncul dari
  `parseInt("abc")` di dalam `try/catch/finally`? Dan untuk dua resource
  yang dibuka di `try-with-resources`, lalu satu exception dilempar?
- **Perintah:**
  ```
  cd ~/labs/java-dasar
  cat > Galat.java <<'EOF'
  public class Galat {
      static class StokHabisException extends RuntimeException {
          StokHabisException(String pesan) { super(pesan); }
      }
      static class Sumber implements AutoCloseable {
          final String nama;
          Sumber(String nama) { this.nama = nama; System.out.println("buka " + nama); }
          public void close() { System.out.println("tutup " + nama); }
      }
      static int ambil(int stok, int minta) {
          if (minta > stok) throw new StokHabisException("minta " + minta + ", sisa " + stok);
          return stok - minta;
      }
      public static void main(String[] args) {
          try { Integer.parseInt("abc"); }
          catch (NumberFormatException e) { System.out.println("1) " + e.getMessage()); }
          finally { System.out.println("2) finally selalu jalan"); }
          try (Sumber a = new Sumber("A"); Sumber b = new Sumber("B")) {
              System.out.println("pakai");
              ambil(3, 5);
          } catch (StokHabisException e) {
              System.out.println("3) " + e.getMessage());
          }
      }
  }
  EOF
  java Galat.java
  ```
- **Hasil diharapkan:** `1) For input string: "abc"`, `2) finally selalu jalan`,
  `buka A`, `buka B`, `pakai`, `tutup B`, `tutup A`, `3) minta 5, sisa 3`.
- **Gerbang 2:** Kalau mentee memprediksi `tutup A` lebih dulu: tanya "kalau
  B dibuka setelah A dan bergantung pada A, mana yang aman ditutup lebih dulu?"
  Minta mentee mengubah `catch` jadi kosong dan melihat jejaknya hilang.
