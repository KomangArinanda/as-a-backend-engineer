# K2. Validator kustom: anotasi constraint buatanmu [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kalau aturan bentuk tidak ada di anotasi bawaan (format kode, hubungan antar field),
  buat dua hal: **anotasi** ber-`@Constraint` dan **class** `ConstraintValidator`.
- **Mekanisme:** Anotasi wajib punya `message`, `groups`, `payload`. `validatedBy` menunjuk class
  validator; `isValid` mengembalikan `true`/`false`. Konvensinya: `null` dianggap sah (urusan
  `@NotNull`). Validator harus **murni**: hanya melihat nilai yang diberikan. Aturan yang butuh
  data tersimpan (status sekarang, stok, email sudah dipakai) tempatnya di service, di dalam
  transaksi: hasil pengecekan di validator bisa basi sebelum data disimpan (3-07).
- **Analogi:** Cetakan kue: benda yang tidak pas bentuknya ditolak. Analogi ini berhenti di satu
  titik: cetakan tidak tahu apakah kuenya sudah dipesan orang lain.
- **Contoh konkret:** Hands-on: `@KodeVoucher`.
- **Salah kaprah umum:** (1) "Validator sebaiknya menolak `null`." Field opsional jadi mustahil.
  (2) "Cek transisi status di validator." Validator tidak tahu status sekarang. (3) "Satu regex
  di `@Pattern` selalu kalah dari validator sendiri." Untuk format sederhana `@Pattern` cukup;
  anotasi sendiri memberi nama pada aturan yang dipakai berulang.
- **Fakta tambahan (ada di halaman):** `isValid` menerima nilai persis seperti yang dikirim;
  `""` dan `null` berbeda. Constraint tingkat class (`@Target(ElementType.TYPE)`) menerima objek
  utuh. Transaksi saja belum tentu menutup celah cek-lalu-simpan; perlu kunci atau constraint (3-07).
- **Pendalaman:** [B] constraint tingkat class untuk membandingkan dua field; komposisi anotasi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua aturan untuk form pesan ruangan: (a) nomor HP diawali `08` dan 10 sampai 13
  digit; (b) jumlah tamu tidak melebihi kapasitas ruangan yang dipilih, dan kapasitas itu ada di
  tabel. Masing-masing di validator atau service? Kenapa?
- **Pertanyaan varian:** Field opsional `kodePromo` diberi validator
  `nilai == null || nilai.matches(...)`. Aplikasi mengirim `"kodePromo": ""` saat kolom
  dikosongkan, lalu pengguna ditolak. Kenapa, dan sebutkan satu cara memperbaikinya beserta
  akibatnya.
- **Kriteria tuntas:** (a) validator atau `@Pattern`, semua datanya ada di request. (b) service:
  butuh data tersimpan yang bisa berubah; dibaca dan dipakai dalam satu transaksi, dengan kunci
  bila perlu. Varian: `""` bukan `null`, jadi pola diperiksa dan gagal. Perbaikan yang diterima:
  klien tidak mengirim field atau mengirim `null` (klien lama tetap ditolak sampai diperbarui);
  server mengubah `""` menjadi `null` sebelum validasi; validator menerima teks kosong (kode di
  dalam harus siap menerima `""`).
- **Jawaban keliru yang lazim:** "Semua di validator, karena itu validasi"; "hapus validatornya".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Body `{}` ke endpoint ber-`@KodeVoucher`: lolos atau
  ditolak?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/KodeVoucher.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.validation.Constraint;
  import jakarta.validation.ConstraintValidator;
  import jakarta.validation.ConstraintValidatorContext;
  import jakarta.validation.Payload;
  import java.lang.annotation.*;

  @Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = KodeVoucher.Pemeriksa.class)
  public @interface KodeVoucher {

      String message() default "format kode harus HEMAT-angka";
      Class<?>[] groups() default {};
      Class<? extends Payload>[] payload() default {};

      class Pemeriksa implements ConstraintValidator<KodeVoucher, String> {
          @Override
          public boolean isValid(String nilai, ConstraintValidatorContext ctx) {
              return nilai == null || nilai.matches("HEMAT-\\d{1,3}");
          }
      }
  }
  EOF
  cat > $L/VoucherController.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.validation.Valid;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class VoucherController {

      record Pakai(@KodeVoucher String kode) {}

      @PostMapping("/latihan/voucher")
      Pakai pakai(@Valid @RequestBody Pakai p) { return p; }
  }
  EOF
  nyala
  api /latihan/voucher -H "$J" -d '{"kode":"HEMAT-20"}'
  api /latihan/voucher -H "$J" -d '{"kode":"gratis"}'
  api /latihan/voucher -H "$J" -d '{}'
  grep -oE 'default message \[format[^]]*\]' app.log | head -1
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `HEMAT-20` dijawab `200`; `gratis` dijawab `400`; `{}` dijawab `200`
  dengan `{"kode":null}`. Log memuat `default message [format kode harus HEMAT-angka]`.
- **Gerbang 2:** Kalau mentee ingin `{}` ditolak: anotasi mana yang ditambahkan, tanpa mengubah
  validator?
