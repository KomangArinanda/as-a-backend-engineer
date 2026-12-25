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
- **Pendalaman:** [S] `type` berupa URI milikmu untuk tiap jenis masalah.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kenapa exception domain tidak membawa status HTTP sendiri, dan siapa yang
  memetakannya?
- **Pertanyaan varian:** Aturan yang sama dipanggil dari consumer pesan (tanpa HTTP). Apa yang
  dipakai ulang, apa yang tidak?
- **Kriteria tuntas:** Service tidak tahu pemanggilnya (4-06 K2); advice di lapisan web yang
  memetakan. Varian: exception dan aturan dipakai ulang; advice tidak, consumer punya penanganan
  sendiri.
- **Jawaban keliru yang lazim:** "Biar `ResponseStatusException` saja di service."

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
