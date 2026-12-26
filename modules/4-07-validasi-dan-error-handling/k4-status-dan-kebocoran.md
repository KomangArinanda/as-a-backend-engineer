# K4. Memilih status code dan tidak membocorkan isi perut [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Status memberi tahu klien **apa yang harus ia lakukan**. Pesan internal (stack trace,
  SQL, path, nama class) tinggal di log. Klien mendapat pesan generik plus id korelasi.

| Status | Arti | Contoh toko | Klien |
|---|---|---|---|
| `400` | bentuk request salah | JSON rusak, field kosong, angka negatif | perbaiki request |
| `422` | bentuk benar, isi melanggar aturan | total di atas batas | ubah isinya |
| `409` | bentrok dengan keadaan sekarang | order `PAID` dibayar lagi | baca ulang keadaan |
| `404` | sumber daya tidak ada | order tidak ditemukan | berhenti mencari |
| `500` | salah server | bug, database bermasalah | lapor, sertakan id |

- **Mekanisme:** Batas `400`/`422` adalah kesepakatan tim; yang penting konsisten. Untuk exception
  tak dikenal, satu `@ExceptionHandler(Exception.class)` mencatat `log.error` lengkap dengan
  `errorId`, lalu menjawab `500` generik. Advice itu **harus** turunan
  `ResponseEntityExceptionHandler`: tanpanya, handler `Exception` ikut menelan `405` dan `400`
  bawaan menjadi `500`.
- **Analogi:** Kasir bilang "transaksi gagal, nomor laporan 123", bukan membacakan catatan
  gudang. Analogi ini berhenti di satu titik: penyerang membaca setiap kata pesanmu.
- **Contoh konkret:** Hands-on: advice polos lalu advice aman.
- **Salah kaprah umum:** (1) "`200` dengan `success:false` lebih ramah." Monitoring, cache, dan
  retry membaca status, bukan body. (2) "`ex.getMessage()` membantu klien." Ia membocorkan.
  (3) "Semua kegagalan `400` saja." Klien tidak tahu apakah mengulang berguna.
- **Fakta tambahan (ada di halaman):** kejadian bisnis yang wajar butuh exception dan handler
  sendiri; kalau jatuh ke handler `Exception`, statusnya `500`, klien bisa mengulang dan alarm 5xx
  berbunyi.
- **Pendalaman:** [S] `errorId` diganti trace id dari tracing (modul observability).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Saat bayar, layanan bank menjawab "limit kartu tidak cukup". Rekanmu ingin
  `500` karena penolakannya datang dari sistem lain, dan meneruskan teks jawaban bank apa adanya.
  Status apa yang kamu pilih, apa isi responsnya, dan apa yang dicatat?
- **Pertanyaan varian:** Handler `DataIntegrityViolationException` menjawab `409` dengan `detail`
  berisi pesan asli database. Apa masalahnya? Bagaimana kalau pelanggarannya ternyata kolom
  `NOT NULL` yang lupa diisi kode kita?
- **Kriteria tuntas:** `422` atau `409` dengan alasan (bukan bug server, mengulang dengan data sama
  tidak berguna); kalimat sendiri yang memberi tahu tindakan (ganti cara bayar); jawaban asli bank
  di log. Varian: bocor nama tabel/kolom/constraint dan nilai data; petakan hanya constraint yang
  dikenal ke kalimat sendiri; `NOT NULL` karena bug adalah `500` generik ber-`errorId` dan di-log.
- **Jawaban keliru yang lazim:** "`409` untuk semua pelanggaran constraint."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Advice `catch Exception` yang polos: apa status `DELETE` ke
  URL yang hanya punya `GET`?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/RusakController.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.web.bind.annotation.*;

  @RestController
  class RusakController {

      @GetMapping("/latihan/rusak")
      String rusak() {
          throw new IllegalStateException("gagal baca /srv/toko/kunci.pem: SELECT * FROM rahasia");
      }
  }
  EOF
  cat > $L/RusakAdvice.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.http.*;
  import org.springframework.web.bind.annotation.*;

  @RestControllerAdvice // sengaja polos
  class RusakAdvice {

      @ExceptionHandler(Exception.class)
      ProblemDetail semua(Exception ex) {
          return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
      }
  }
  EOF
  nyala; api /latihan/rusak; api /latihan/rusak -X DELETE; mati
  cat > $L/RusakAdvice.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.UUID;
  import org.slf4j.LoggerFactory;
  import org.springframework.http.*;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

  @RestControllerAdvice
  class RusakAdvice extends ResponseEntityExceptionHandler {

      @ExceptionHandler(Exception.class)
      ProblemDetail semua(Exception ex) {
          String errorId = UUID.randomUUID().toString();
          LoggerFactory.getLogger(RusakAdvice.class).error("errorId={}", errorId, ex);
          ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                  "Terjadi kesalahan di server.");
          p.setProperty("errorId", errorId);
          return p;
      }
  }
  EOF
  nyala; api /latihan/rusak; api /latihan/rusak -X DELETE
  ID=$(curl -s localhost:$APP_PORT/latihan/rusak | python3 -c 'import json,sys; print(json.load(sys.stdin)["errorId"])')
  grep -A2 "errorId=$ID" app.log
  mati; rm -r $L
  ```
- **Hasil diharapkan:** Polos: `500` dengan path berkas dan SQL di `detail`, dan `DELETE` juga
  `500`. Aman: `500` dengan `detail` generik dan `errorId`; `DELETE` menjadi `405`; log memuat
  `errorId` yang sama diikuti exception lengkap.
- **Gerbang 2:** Kalau mentee menganggap id korelasi hiasan: "Klien melapor 'error'. Di antara
  ribuan baris log, bagaimana kamu menemukan miliknya?"
