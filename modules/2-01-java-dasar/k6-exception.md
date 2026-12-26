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

## Fakta tambahan (dipakai halaman materi)
- Tanpa `catch` di method, exception naik ke pemanggil; kalau tidak ada yang
  menangkap, thread berhenti dan stack trace dicetak.
- try-with-resources menutup resource sebelum `catch` jalan.
- Membungkus exception tanpa cause membuang pesan dan jejak asli; kirim `e`
  supaya muncul `Caused by:` (studi kasus).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Method `bayar()` melempar exception di dalam `try`, dan blok
  `finally`-nya berisi `return true;`. Pemanggil menerima `true` dan tidak ada
  error sama sekali. Kenapa?
- **Pertanyaan varian:** Satu `try/catch` membungkus seluruh loop yang memproses
  100 pesanan. Pesanan ke-2 gagal. Apa yang terjadi pada pesanan 3 sampai 100,
  dan apa yang kamu ubah?
- **Kriteria tuntas:** `return` di `finally` menggantikan exception yang sedang
  naik, jadi kegagalannya hilang. Perbaikan: jangan `return` (atau melempar) dari
  `finally`; pakai untuk bersih-bersih saja. Varian: loop berhenti di pesanan
  ke-2, sisanya tidak diproses. Perbaikan: `try/catch` di dalam loop, catat yang
  gagal, lanjut (kalau aman untuk dilanjutkan).
- **Jawaban keliru yang lazim:** "`finally` tidak berpengaruh ke hasil."
  "Yang lain tetap jalan karena sudah ada `catch`."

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
