# K4. Streaming dan header unduh yang aman [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Salin berkas sebagai **aliran** (sedikit demi sedikit), jangan muat utuh ke memori.
  Saat mengirim balik, server yang menentukan `Content-Type`, menyuruh browser **mengunduh**, dan
  melarangnya menebak tipe.
- **Mekanisme:** `getBytes()` atau `readAllBytes()` membuat array sebesar berkas di heap; beberapa
  request sekaligus menghabiskannya. `Files.copy(stream, path)` dan `FileSystemResource` memakai
  buffer kecil. Header: `Content-Disposition: attachment` (unduh, jangan tampilkan),
  `X-Content-Type-Options: nosniff` (jangan menebak tipe dari isi). `ContentDisposition` milik
  Spring mengurus tanda kutip dan huruf non-ASCII di nama.
- **Analogi:** Memindahkan air dengan selang, bukan menampungnya dulu di satu ember raksasa.
  Analogi ini berhenti di satu titik: server sudah menampung upload di disk sementara, jadi
  disk-mu juga harus cukup.
- **Contoh konkret:** Hands-on: berkas 60 MB dengan heap 64 MB.
- **Salah kaprah umum:** (1) "`MultipartFile` otomatis hemat memori." Hanya kalau kamu membacanya
  sebagai stream. (2) "`filename=\"` + nama + `\"` sudah benar." Tanda kutip di nama merusak
  header. (3) "`Content-Type` yang benar sudah cukup." Tanpa `attachment`, isi aktif bisa tampil
  di origin-mu.
- **Pendalaman:** [S] Menyajikan unduhan dari domain terpisah; object storage dengan URL
  bertanda tangan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tes lokalmu dengan berkas 100 KB lolos. Kenapa `getBytes()` bisa menjatuhkan
  layanan di produksi walau batas ukuran 20 MB?
- **Pertanyaan varian:** Produk ingin PDF tampil langsung di browser (`inline`). Apa yang kamu
  syaratkan sebelum setuju?
- **Kriteria tuntas:** Memori = ukuran berkas kali jumlah request bersamaan; batas per berkas tidak
  membatasi total. Varian: hanya tipe dari deteksi server yang ada di allow-list, `nosniff`, dan
  idealnya origin terpisah; HTML dan SVG tetap `attachment`.
- **Jawaban keliru yang lazim:** "Tinggal naikkan heap."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Heap 64 MB, berkas 60 MB. Endpoint mana yang gagal:
  `getBytes()` atau yang menyalin stream?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/berkas/latihan; mkdir -p $L contoh data/latihan
  head -c 60000000 /dev/zero > contoh/60m.bin
  cat > $L/AlirController.java <<'EOF'
  package lab.idp.berkas.latihan;

  import java.io.IOException;
  import java.io.InputStream;
  import java.nio.charset.StandardCharsets;
  import java.nio.file.Files;
  import java.nio.file.Path;
  import org.springframework.core.io.FileSystemResource;
  import org.springframework.core.io.Resource;
  import org.springframework.http.*;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.multipart.MultipartFile;

  @RestController
  class AlirController {

      @PostMapping("/latihan/bytes")
      long bytes(@RequestParam("file") MultipartFile file) throws IOException {
          byte[] semua = file.getBytes();
          return Files.write(Path.of("data/latihan/a"), semua).toFile().length();
      }

      @PostMapping("/latihan/alir")
      long alir(@RequestParam("file") MultipartFile file) throws IOException {
          try (InputStream in = file.getInputStream()) {
              Files.deleteIfExists(Path.of("data/latihan/b"));
              return Files.copy(in, Path.of("data/latihan/b"));
          }
      }

      @GetMapping("/latihan/unduh")
      ResponseEntity<Resource> unduh() {
          String nama = "laporan \"akhir\" é.bin";
          return ResponseEntity.ok()
                  .contentType(MediaType.APPLICATION_OCTET_STREAM)
                  .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                          .filename(nama, StandardCharsets.UTF_8).build().toString())
                  .header("X-Content-Type-Options", "nosniff")
                  .body(new FileSystemResource("data/latihan/b"));
      }
  }
  EOF
  HEAP=64m nyala --spring.servlet.multipart.max-file-size=100MB --spring.servlet.multipart.max-request-size=100MB
  api /latihan/bytes -F file=@contoh/60m.bin
  grep -m1 -o 'java.lang.OutOfMemoryError.*' app.log
  api /latihan/alir -F file=@contoh/60m.bin
  curl -s -D - -o contoh/hasil.bin localhost:$APP_PORT/latihan/unduh | grep -E '^(Content|X-)'
  cmp contoh/hasil.bin contoh/60m.bin && echo sama
  mati; rm $L/*.java contoh/60m.bin contoh/hasil.bin data/latihan/*; rmdir $L data/latihan
  ```
- **Hasil diharapkan:** `bytes` menjawab `500` dan log memuat `OutOfMemoryError: Java heap space`.
  `alir` menjawab `60000000` status `200`. Header: `Content-Disposition: attachment;` dengan
  `filename=` (kutip di-escape) dan `filename*=UTF-8''...`, `X-Content-Type-Options: nosniff`,
  `Content-Length: 60000000`. Lalu `sama`, dengan heap tetap 64 MB.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjuk baris yang mengalokasikan memori
  sebesar berkas.
