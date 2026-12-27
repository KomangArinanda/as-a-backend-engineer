# K3. MDC dan filter `traceId` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Beri tiap request satu `traceId`, taruh di **MDC**, dan semua log selama request itu
  membawanya. Bersihkan di `finally`.
- **Mekanisme:** MDC adalah peta kecil yang menempel pada **thread**. Filter paling depan mengisi
  MDC, meneruskan request, lalu menghapusnya. Server memakai ulang thread, jadi yang tidak dihapus
  terbawa ke request berikutnya. `traceId` dari client harus divalidasi (panjang dan karakter)
  sebelum masuk log. Log yang ditulis **sesudah** filter selesai, misalnya error yang ditangkap
  server, tidak membawa `traceId`. Tangani error di `@RestControllerAdvice` supaya lognya ditulis
  saat MDC masih terisi.
- **Analogi:** Gelang pasien. Semua sampel dan catatan memakai nomor yang sama, dan gelangnya
  dilepas sebelum pasien berikutnya.
- **Contoh konkret:** Hands-on: satu thread server, filter yang lupa membersihkan.
- **Salah kaprah umum:** (1) "`traceId` ikut ke thread `@Async`." Tidak (modul 6-02). (2) Menyalin
  header client mentah ke log. (3) "Semua log pasti kena." Log startup dan log di luar request tidak.
- **Pendalaman:** [S] `traceId` diteruskan ke layanan lain lewat header. [B] Micrometer Tracing dan
  standar W3C `traceparent`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Job terjadwal jalan tiap jam dan menulis puluhan baris log. Tidak ada request
  HTTP. Bagaimana baris satu kali jalan bisa dikumpulkan, dan apa yang tidak boleh lupa?
- **Pertanyaan varian:** Client yang rajin mencoba ulang mengirim `X-Trace-Id` yang sama untuk tiga
  request. Id-nya lolos validasi. Apa akibatnya saat kamu menyelidiki, dan apa usulmu?
- **Kriteria tuntas:** Buat id per jalan, `MDC.put` di awal job dan `remove` di `finally` (filter
  web tidak dilewati job). Varian: ketiga percobaan tercampur di satu id, karena nilainya dikuasai
  client; tambahkan id buatan server per request sebagai field lain, id client tetap disimpan.
- **Jawaban keliru yang lazim:** "MDC otomatis bersih saat request selesai."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Server diberi satu thread. Request `a` tidak membersihkan
  MDC. Apa yang dilihat request `b` sebelum ia mengisi MDC?
- **Perintah:**
  ```
  cd ~/labs/spring/6-04 && L=src/main/java/lab/idp/pesanan/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-04 tidak ada, ulangi Persiapan"
  cat > $L/K3Controller.java <<'EOF'
  package lab.idp.pesanan.latihan;

  import org.slf4j.MDC;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class K3Controller {
      @GetMapping("/latihan/k3")
      String k3(@RequestParam String id, @RequestParam boolean bersih) {
          String sisa = MDC.get("traceId");
          MDC.put("traceId", id);
          try {
              return "sisa=" + sisa + " sekarang=" + MDC.get("traceId");
          } finally {
              if (bersih) MDC.remove("traceId");
          }
      }
  }
  EOF
  nyala --server.tomcat.threads.max=1 --server.tomcat.threads.min-spare=1
  for q in 'id=a&bersih=false' 'id=b&bersih=true' 'id=c&bersih=true'; do api "/latihan/k3?$q"; done
  mati; rm $L/K3Controller.java; rmdir $L; rm target/classes/lab/idp/pesanan/latihan/K3Controller.class
  ```
- **Hasil diharapkan:** `sisa=null sekarang=a`, lalu `sisa=a sekarang=b` (bocor), lalu
  `sisa=null sekarang=c`.
- **Gerbang 2:** Minta mentee menunjuk di filter buatannya nanti, di mana tiga hal terjadi:
  validasi, pasang, lepas.
