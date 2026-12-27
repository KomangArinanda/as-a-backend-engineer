# K4. Log terstruktur tanpa data rahasia [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Log JSON bisa difilter per field, bukan ditebak dengan regex. Format tidak menyaring
  isi: rahasia yang kamu tulis tetap tersimpan.
- **Mekanisme:** `logging.structured.format.console=ecs` mengubah tiap baris jadi satu objek JSON.
  Isi MDC dan `addKeyValue(...)` menjadi field sendiri. Objek yang di-log ikut memanggil
  `toString()`, dan `toString()` bawaan `record` mencetak semua field. Catat hanya field yang perlu
  (id, status, jumlah), bukan objek request utuh. Exception sebagai argumen terakhir ditulis
  bersama stack trace. URL yang memuat key di query string juga rahasia.
- **Analogi:** Formulir berkolom lebih mudah dicari daripada surat panjang. Tetapi formulir yang
  memuat nomor kartu tetap berbahaya kalau ditaruh di meja depan.
- **Contoh konkret:** Hands-on: `record` utuh lawan field pilihan, format teks lawan ECS.
- **Salah kaprah umum:** (1) "Ini cuma log `DEBUG`." Level bisa dinaikkan kapan saja. (2) "Sudah
  disamarkan di dashboard." Berkas aslinya sudah berisi rahasia. (3) Mencatat header
  `Authorization` atau body mentah untuk debug.
- **Pendalaman:** [S] Retensi dan hak akses log. [B] Menyamarkan lewat layout khusus sebagai lapis
  kedua, bukan pengganti disiplin di kode.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu menulis `log.error("bayar gagal id={}", id, e)`, dengan `e` dari library
  pihak lain. Di pesanmu cuma ada id. Apa yang harus kamu periksa sebelum bilang baris ini aman?
- **Pertanyaan varian:** Dengan format ECS, rekanmu menulis
  `log.atInfo().addKeyValue("pelanggan", pelanggan).log("baru")`, `pelanggan` sebuah `record`
  berisi id, nama, dan nomor KTP. Apa yang tersimpan?
- **Kriteria tuntas:** Pesan exception, penyebabnya (`cause`), dan stack trace ikut tertulis, dan
  pesannya bisa memuat data request (misalnya email di error constraint). Picu errornya dengan data
  palsu lalu cari di log; kalau bocor, catat jenis atau kode error saja. Varian: seluruh isi record
  lewat `toString()`, termasuk nomor KTP, sebagai teks di field `pelanggan`; kirim id saja.
- **Jawaban keliru yang lazim:** "Pakai JSON supaya aman."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Saat `record` di-log, field mana yang tercetak? Di format
  ECS, di mana `orderId` dan `traceId` muncul?
- **Perintah:**
  ```
  cd ~/labs/spring/6-04 && L=src/main/java/lab/idp/pesanan/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-04 tidak ada, ulangi Persiapan"
  cat > $L/K4Controller.java <<'EOF'
  package lab.idp.pesanan.latihan;

  import org.slf4j.Logger;
  import org.slf4j.LoggerFactory;
  import org.slf4j.MDC;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class K4Controller {
      private static final Logger log = LoggerFactory.getLogger(K4Controller.class);

      record Login(String email, String password) {
      }

      @GetMapping("/latihan/k4")
      void k4() {
          MDC.put("traceId", "jejak4");
          log.info("utuh {}", new Login("sari@contoh.id", "kunci-sari"));
          log.atInfo().addKeyValue("userId", 7).log("pilihan");
          MDC.remove("traceId");
      }
  }
  EOF
  nyala; api /latihan/k4; grep -E 'utuh|pilihan' app.log | sed 's/.*K4Controller *: //'
  nyala --logging.structured.format.console=ecs; api /latihan/k4; grep -E 'utuh|pilihan' app.log
  mati; rm $L/K4Controller.java; rmdir $L; rm target/classes/lab/idp/pesanan/latihan/K4Controller*.class
  ```
- **Hasil diharapkan:** Format teks: `utuh Login[email=sari@contoh.id, password=kunci-sari]`. Format
  ECS: tiap baris JSON, `"message"` masih memuat password, baris `pilihan` punya `"userId":7`, dan
  keduanya punya `"traceId":"jejak4"`.
- **Gerbang 2:** Minta mentee menulis ulang baris `utuh` supaya aman.
