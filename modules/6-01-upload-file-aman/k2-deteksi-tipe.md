# K2. Tipe dari isi berkas dan allow-list [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Nama, ekstensi, dan `Content-Type` semuanya diisi klien. Baca **isi** berkas untuk
  menebak tipenya, lalu terima hanya yang ada di **allow-list** (daftar yang boleh).
- **Mekanisme:** Banyak format punya penanda di byte awal (**magic bytes**): PNG, JPEG, PDF, dan
  seterusnya. Apache Tika mencocokkan penanda itu. `detect(stream)` hanya melihat isi.
  `detect(stream, nama)` juga memakai nama sebagai petunjuk, jadi input klien ikut menentukan
  hasil saat isinya tidak jelas. Berkas kosong tanpa nama terbaca `application/octet-stream`.
- **Analogi:** Memeriksa isi paket, bukan membaca label di kardusnya. Analogi ini berhenti di satu
  titik: petugas ini hanya mengintip lapisan paling atas.
- **Contoh konkret:** Hands-on: HTML yang mengaku `image/png`.
- **Salah kaprah umum:** (1) "Ekstensi `.png` berarti gambar." (2) "Deny-list `.exe` dan `.sh`
  cukup." Selalu ada tipe yang terlupa (HTML, SVG). (3) "Lolos magic bytes berarti aman." Berkas
  bisa diawali byte PNG lalu berisi skrip (**polyglot**).
- **Pendalaman:** [S] Untuk gambar, **re-encode** (baca lalu tulis ulang) membuang isi tambahan.
  SVG adalah dokumen aktif; jangan anggap gambar biasa.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kenapa allow-list lebih aman daripada daftar tipe terlarang?
- **Pertanyaan varian:** Produk minta menerima `.docx`. Apa yang berubah dari cara deteksimu, dan
  risiko apa yang masuk? (Petunjuk: `.docx` adalah arsip ZIP.)
- **Kriteria tuntas:** Allow-list gagal tertutup: tipe yang tidak terpikirkan otomatis ditolak.
  Varian: magic bytes saja hanya melihat ZIP; perlu pemeriksaan isi arsip, dan muncul risiko arsip
  berisi apa saja atau mengembang sangat besar. TODO(mentor): seberapa dalam jawaban varian.
- **Jawaban keliru yang lazim:** "Tambah saja `application/zip` ke daftar."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berkas kosong bernama `a.png`: apa kata Tika tanpa nama, dan
  dengan nama? Berkas berawalan byte PNG yang berisi `<script>`: lolos tidak?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/berkas/latihan; mkdir -p $L contoh
  printf '<!doctype html>\n<script>alert(1)</script>\n' > contoh/halaman.html
  printf 'catatan biasa\n' > contoh/catatan.txt
  printf '  <p>hai</p>' > contoh/potongan.html
  : > contoh/kosong.png
  printf '\211PNG\r\n\032\n' > contoh/polyglot.png; cat contoh/halaman.html >> contoh/polyglot.png
  cat > $L/TipeController.java <<'EOF'
  package lab.idp.berkas.latihan;

  import java.io.IOException;
  import java.io.InputStream;
  import org.apache.tika.Tika;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.multipart.MultipartFile;

  @RestController
  class TipeController {

      private final Tika tika = new Tika();

      @PostMapping("/latihan/tipe")
      String tipe(@RequestParam("file") MultipartFile file) throws IOException {
          String isi, isiNama;
          try (InputStream in = file.getInputStream()) {
              isi = tika.detect(in);
          }
          try (InputStream in = file.getInputStream()) {
              isiNama = tika.detect(in, file.getOriginalFilename());
          }
          return "klien=" + file.getContentType() + " isi=" + isi + " isi+nama=" + isiNama;
      }
  }
  EOF
  nyala
  cek() { api /latihan/tipe -F "file=@$1" | head -1; }
  cek 'contoh/halaman.html;type=image/png;filename=foto.png'
  cek 'contoh/catatan.txt;filename=catatan.png'
  cek contoh/potongan.html
  cek contoh/kosong.png
  cek contoh/polyglot.png
  mati; rm $L/*.java; rmdir $L
  ```
- **Hasil diharapkan:**
  ```
  klien=image/png isi=text/html isi+nama=text/html
  klien=image/png isi=text/plain isi+nama=text/plain
  klien=text/html isi=text/plain isi+nama=text/html
  klien=image/png isi=application/octet-stream isi+nama=image/png
  klien=image/png isi=image/png isi+nama=image/png
  ```
  Baris 3 dan 4: nama mengubah jawaban. Baris 5: polyglot lolos deteksi.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia memilih baris yang membuktikan bahwa memberi
  nama ke Tika itu berbahaya.
