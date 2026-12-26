# K1. Multipart dan batas ukuran [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Upload HTTP memakai `multipart/form-data`: satu body berisi beberapa **bagian**, tiap
  bagian punya nama, nama berkas, `Content-Type`, dan isi. Batas ukuran harus dipasang di
  konfigurasi, dan kamu harus tahu apa yang klien lihat saat batas itu terlampaui.
- **Mekanisme:** Server memecah body menjadi `MultipartFile`, dan secara bawaan menulisnya dulu ke
  berkas sementara. Dua batas: `spring.servlet.multipart.max-file-size` (satu berkas, bawaan 1 MB)
  dan `max-request-size` (seluruh body, bawaan 10 MB). Lewat batas, Spring melempar
  `MaxUploadSizeExceededException` **sebelum controller jalan**, jadi `413`. Server lalu menutup
  koneksi. Klien yang masih sibuk mengirim bisa hanya melihat koneksi putus, bukan `413`.
  `server.tomcat.max-swallow-size` mengatur seberapa banyak sisa body yang masih dibaca server.
- **Analogi:** Petugas paket yang menimbang di pintu. Kardus terlalu berat ditolak sebelum masuk
  gudang. Analogi ini berhenti di satu titik: kurir yang masih mendorong kardus saat pintu ditutup
  tidak sempat mendengar alasannya.
- **Contoh konkret:** Hands-on: berkas 1,5 MB ditolak tanpa satu baris kode pun darimu.
- **Salah kaprah umum:** (1) "Cek `file.getSize()` di controller sudah cukup." Berkasnya sudah
  diterima utuh, dan di atas batas bawaan controller tidak pernah dipanggil. (2) "Klien pasti
  menerima `413`." Tidak selalu. (3) "`Content-Length` bisa dipercaya sebagai satu-satunya batas."
  Ia isian klien dan bisa tidak ada (chunked).
- **Pendalaman:** [S] Proxy di depan aplikasi (misalnya Nginx, `client_max_body_size`) punya batas
  sendiri. TODO(verify): uji di balik proxy.

## Studi kasus (dipakai di halaman materi)
Aturan 5 MB hanya ditulis sebagai `if` di controller, tanpa setelan upload. Berkas 1.500.000 byte
dijawab `413` dengan body kosong dan controller tidak dipanggil, karena batas bawaan 1 MB.
Dengan `max-file-size=5MB`, `max-request-size=6MB`, dan advice: berkas itu `200`, berkas
6.000.000 byte `413` "Maximum upload size exceeded". Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Hanya `max-file-size=5MB` yang diatur. Seseorang mengirim empat foto 3 MB
  sekaligus. Apa hasilnya, dan kenapa?
- **Pertanyaan varian:** `max-file-size` dan `max-request-size` sama-sama `4MB`. Formulir mengirim
  satu berkas tepat 4.194.304 byte beserta isian `judul`. Diterima atau ditolak, dan kenapa?
- **Kriteria tuntas:** `413`: tiap berkas sah, tetapi totalnya lewat batas bawaan per request
  (10 MB). Varian: `413`; berkasnya pas di batas per berkas, tetapi batas per request menghitung
  seluruh body (boundary, header tiap bagian, isian lain), jadi lewat. Beri `max-request-size`
  kelonggaran di atas batas berkas.
- **Jawaban keliru yang lazim:** "Diterima, karena tiap foto di bawah 5 MB."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tanpa konfigurasi apa pun, apakah berkas 1,5 MB diterima?
  Dan bagaimana kalau request-nya bukan multipart?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/berkas/latihan; mkdir -p $L contoh
  head -c 500000 /dev/zero > contoh/500k.bin; head -c 1500000 /dev/zero > contoh/1500k.bin
  cat > $L/UkuranController.java <<'EOF'
  package lab.idp.berkas.latihan;

  import org.springframework.http.MediaType;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.multipart.MultipartFile;

  @RestController
  class UkuranController {

      @PostMapping("/latihan/ukuran")
      String ukuran(@RequestParam("file") MultipartFile file) {
          return file.getOriginalFilename() + " " + file.getSize() + " byte";
      }

      @PostMapping(value = "/latihan/ketat", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
      String ketat(@RequestParam("file") MultipartFile file) {
          return ukuran(file);
      }
  }
  EOF
  nyala
  api /latihan/ukuran -F file=@contoh/500k.bin
  api /latihan/ukuran -F file=@contoh/1500k.bin
  api /latihan/ukuran -F lain=@contoh/500k.bin
  api /latihan/ukuran -d a=1
  api /latihan/ketat -d a=1
  cat > $L/Advice.java <<'EOF'
  package lab.idp.berkas.latihan;

  import org.springframework.web.bind.annotation.RestControllerAdvice;
  import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

  @RestControllerAdvice
  class Advice extends ResponseEntityExceptionHandler {}
  EOF
  nyala
  api /latihan/ukuran -F file=@contoh/1500k.bin -i | grep -vE '^(Date|Transfer|HTTP/1.1 100)'
  python3 $A/kirim.py /latihan/ukuran
  nyala --spring.servlet.multipart.max-file-size=2MB
  api /latihan/ukuran -F file=@contoh/1500k.bin
  mati; rm $L/*.java; rmdir $L
  ```
- **Hasil diharapkan:** Berurutan: `200` `500000 byte`; `413` dengan body kosong; `400` (bagian
  `file` tidak ada); `500` untuk yang bukan multipart; `415` pada `/latihan/ketat`. Dengan advice:
  `413`, `application/problem+json`, `Maximum upload size exceeded`, dan `Connection: close`.
  `kirim.py` (20 MB) kurang lebih `klien gagal: BrokenPipeError`, bukan `413`; hasilnya bisa
  berbeda antar OS. Dengan batas 2 MB: `200` `1500000 byte`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `kirim.py` tidak melihat
  status, padahal `curl` melihatnya.
