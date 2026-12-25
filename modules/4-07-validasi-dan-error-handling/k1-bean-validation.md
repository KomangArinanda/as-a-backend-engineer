# K1. Bean Validation di batas sistem [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Input dari luar diperiksa **di pintu masuk**, dengan anotasi pada DTO (`@NotBlank`,
  `@Size`, `@Positive`, `@Email`, `@NotNull`, `@NotEmpty`). `@Valid` yang menyalakan pemeriksaan.
  Sesudah lewat pintu, kode di dalam boleh percaya bentuk datanya.
- **Mekanisme:** Anotasi hanyalah metadata (2-02 K7). `@Valid` pada `@RequestBody` membuat Spring
  MVC menjalankan validator sebelum method dipanggil; gagal: `MethodArgumentNotValidException`,
  `400`. Objek bersarang butuh `@Valid` lagi (`List<@Valid Item>`). Constraint langsung di
  parameter (`@Positive int size`) divalidasi oleh *method validation* bawaan Spring MVC; gagal:
  `HandlerMethodValidationException`, juga `400`, dan ini berlaku untuk **seluruh** parameter
  method itu, termasuk body. Jangan menambah `@Validated` di class controller: itu jalur lama
  berbasis proxy yang melempar `ConstraintViolationException`, dan tanpa handler jadi `500`.
- **Analogi:** Petugas pemeriksa tiket di pintu bioskop. Analogi ini berhenti di satu titik:
  petugas itu hanya berdiri di pintu yang kamu beri `@Valid`.
- **Contoh konkret:** Hands-on: controller latihan.
- **Salah kaprah umum:** (1) "`@NotNull` di DTO sudah cukup." Tanpa `@Valid` di parameter, tidak
  ada yang membacanya. (2) "`@Email` menjamin alamatnya benar." `a@b` lolos. (3) "`@Positive`
  menolak field kosong." `null` dianggap sah oleh hampir semua constraint; pasangkan `@NotNull`.
- **Pendalaman:** [B] validation groups; pesan error per bahasa (`ValidationMessages`).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** DTO sudah penuh anotasi, tetapi data buruk tetap masuk. Sebutkan dua sebab.
- **Pertanyaan varian:** `quantity` bertipe `Integer` ber-`@Positive` saja. Apa yang terjadi kalau
  klien tidak mengirimnya, dan bagaimana menutupnya?
- **Kriteria tuntas:** Dua dari: `@Valid` hilang di parameter; `@Valid` hilang di objek bersarang;
  constraint menerima `null`; ada pintu masuk lain. Varian: lolos (`null` sah), tambah `@NotNull`.
- **Jawaban keliru yang lazim:** "Cek manual dengan `if` di service" (bukan jawaban sebabnya).

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Body yang sama buruknya dikirim ke endpoint tanpa dan dengan
  `@Valid`: statusnya? Lalu `@Positive` di path pada controller ber-`@Validated`?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/FormController.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.validation.Valid;
  import jakarta.validation.constraints.*;
  import java.util.List;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class FormController {

      record Baris(@NotBlank String produk) {}

      record Form(@NotBlank @Size(max = 20) String nama, @Email String email,
              @Positive Integer jumlah, List<@Valid Baris> baris) {}

      @PostMapping("/latihan/tanpa-valid")
      Form tanpa(@RequestBody Form form) { return form; }

      @PostMapping("/latihan/dengan-valid")
      Form dengan(@Valid @RequestBody Form form) { return form; }

      @GetMapping("/latihan/halaman")
      int halaman(@RequestParam @Positive @Max(100) int size) { return size; }
  }
  EOF
  cat > $L/LamaController.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.validation.constraints.Positive;
  import org.springframework.validation.annotation.Validated;
  import org.springframework.web.bind.annotation.*;

  @Validated // jalur lama: divalidasi proxy, bukan Spring MVC
  @RestController
  class LamaController {

      @GetMapping("/latihan/lama/{id}")
      long lama(@PathVariable @Positive long id) { return id; }
  }
  EOF
  # log DEBUG web supaya exception yang diselesaikan Spring ikut tercatat
  nyala --logging.level.web=DEBUG
  BURUK='{"nama":" ","email":"bukan-email","jumlah":-1,"baris":[{"produk":""}]}'
  api /latihan/tanpa-valid -H "$J" -d "$BURUK"
  api /latihan/dengan-valid -H "$J" -d "$BURUK"
  api /latihan/dengan-valid -H "$J" -d '{"nama":"Ani","email":"a@b"}'
  api '/latihan/halaman?size=0'
  api /latihan/lama/-1
  grep -oE '(MethodArgumentNotValidException|HandlerMethodValidationException|ConstraintViolationException)' app.log | sort -u
  mati; rm -r $L
  ```
- **Hasil diharapkan:** Tanpa `@Valid`: `200`, data buruk dipantulkan utuh. Dengan `@Valid`: `400`.
  `{"nama":"Ani","email":"a@b"}`: `200` (`jumlah` dan `baris` boleh `null`). `size=0`: `400`.
  `/latihan/lama/-1`: `500`. Log memuat ketiga nama exception. Body `400` belum menyebut field mana
  yang salah: itu urusan K3.
- **Gerbang 2:** Kalau mentee mengusulkan `@Validated` di controller: minta ia menunjuk status
  `/latihan/lama/-1`.
