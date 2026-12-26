# K3. Penanganan error terpusat dengan Problem Details [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Satu class `@RestControllerAdvice` mengubah exception menjadi respons berbentuk
  **Problem Details** (`application/problem+json`): `type`, `title`, `status`, `detail`,
  `instance`, plus tambahan milikmu (di sini `errors` per field). Standarnya **RFC 9457**, yang
  menggantikan RFC 7807 (slide masih menyebut 7807).
- **Mekanisme:** Spring menyediakan `ProblemDetail` dan class dasar `ResponseEntityExceptionHandler`
  yang sudah menangani exception bawaan MVC (body tidak terbaca, method salah, validasi). Kamu
  meng-`override` method-nya untuk menambah isi, dan menambah `@ExceptionHandler` untuk exception
  domain. Handler yang tipenya paling spesifik menang. Service melempar exception bermakna;
  advice yang memutuskan status HTTP. Properti `spring.mvc.problemdetails.enabled=true` menyalakan
  bentuk standar tanpa kode, tetapi tanpa rincian per field.
- **Analogi:** Loket pengaduan tunggal dengan formulir yang sama untuk semua keluhan. Analogi ini
  berhenti di satu titik: loket ini hanya menerima keluhan yang lewat controller; error di filter
  (misalnya keamanan) tidak sampai ke sini.
- **Contoh konkret:** Hands-on: tiga bentuk respons untuk kegagalan yang sama.
- **Salah kaprah umum:** (1) "`try-catch` di tiap controller sama saja." Bentuknya akan berbeda-beda.
  (2) "`ProblemDetail` otomatis menyebut field yang salah." Harus kamu isi. (3) "Klien boleh
  membaca `detail` dengan `if`." `detail` untuk manusia; kode program memakai `status` dan `type`.
- **Fakta tambahan (ada di halaman):** `getFieldErrors()` berisi satu entri per pelanggaran, jadi
  satu field bisa muncul dua kali; menampungnya di `Map` per field menghilangkan pesan. Validasi
  body dan parameter punya method `override` yang berbeda.
- **Pendalaman:** [S] `type` berupa URI milikmu untuk tiap jenis masalah.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Advice punya handler `RuntimeException` (menjawab `500`) dan handler
  `StokHabisException`, turunan `IllegalStateException` (menjawab `409`). Rekanmu menambah
  `KuponHangusException extends RuntimeException` dan melemparnya dari service. Status apa yang
  keluar untuk stok habis dan kupon hangus, kenapa, dan apa yang kamu tambahkan?
- **Pertanyaan varian:** Aturan "stok tidak boleh minus" juga dipanggil job impor malam. Rekanmu
  mengubah service supaya **mengembalikan** `ProblemDetail` saat stok kurang, bukan melempar.
  Apa akibatnya untuk job itu?
- **Kriteria tuntas:** `409` dan `500`: handler paling spesifik menang, kupon hanya cocok dengan
  `RuntimeException`; tambah handler sendiri dengan status yang beralasan (`409`/`422`). Varian:
  job menerima objek web yang tidak ia pahami; penolakan bisa terabaikan karena tidak ada
  exception, dan perubahan sebelumnya dalam transaksi tidak di-rollback otomatis.
- **Jawaban keliru yang lazim:** "Keduanya `409` karena sama-sama aturan bisnis."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tanpa advice apa pun, apakah respons `400` memberi tahu
  klien field mana yang salah?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/TiketController.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.validation.Valid;
  import jakarta.validation.constraints.NotBlank;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class TiketController {

      static class TiketHabisException extends RuntimeException {
          TiketHabisException() { super("tiket sudah habis"); }
      }

      record Pesan(@NotBlank String nama) {}

      @PostMapping("/latihan/tiket")
      Pesan pesan(@Valid @RequestBody Pesan p) { throw new TiketHabisException(); }
  }
  EOF
  cek() { api /latihan/tiket -i -H "$J" -d '{"nama":""}' | grep -vE '^(Date|Transfer|Connection)'; }
  nyala; cek; mati
  nyala --spring.mvc.problemdetails.enabled=true; cek; mati
  cat > $L/TiketAdvice.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.http.*;
  import org.springframework.web.bind.MethodArgumentNotValidException;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.context.request.WebRequest;
  import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

  @RestControllerAdvice
  class TiketAdvice extends ResponseEntityExceptionHandler {

      @Override
      protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
              HttpHeaders headers, HttpStatusCode status, WebRequest request) {
          ex.getBody().setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                  .map(e -> e.getField() + ": " + e.getDefaultMessage()).toList());
          return handleExceptionInternal(ex, ex.getBody(), headers, status, request);
      }

      @ExceptionHandler
      ProblemDetail habis(TiketController.TiketHabisException ex) {
          return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
      }
  }
  EOF
  nyala; cek; api /latihan/tiket -H "$J" -d '{"nama":"Ani"}'; api /latihan/tiket; mati
  rm -r $L
  ```
- **Hasil diharapkan:** Pertama: `400`, `application/json`, hanya `timestamp`, `status`, `error`,
  `path`. Kedua: `application/problem+json` dengan `detail` umum (`Invalid request content.`),
  `title`, `status`; tetap tanpa field. Ketiga: ada `errors` berisi `nama: ...`. Body sah dijawab
  `409` `tiket sudah habis`. `GET` ke URL itu dijawab `405` berbentuk problem, gratis dari class
  dasar.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjuk baris mana yang menambah `errors`
  dan baris mana yang memilih `409`.
