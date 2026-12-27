# K2. Connect timeout dan read timeout [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Setiap panggilan keluar harus punya batas waktu tunggu. Kamu yang menentukan, bukan
  layanan di seberang.
- **Mekanisme:** **Connect timeout** membatasi waktu membuka koneksi. **Read timeout** membatasi waktu
  menunggu jawaban sesudah request terkirim. Di proyek ini: `spring.http.clients.connect-timeout` dan
  `spring.http.clients.read-timeout`. Tanpa batas, thread request ikut menunggu selama apa pun.
  Thread server terbatas, jadi satu dependency lambat bisa menghabiskan semuanya. Timeout **tidak**
  membatalkan pekerjaan di seberang: hasilnya "tidak diketahui", bukan "gagal".
- **Analogi:** Menunggu teman di halte dengan batas 10 menit. Kamu pergi, tetapi dia bisa saja tetap
  datang.
- **Contoh konkret:** Hands-on: stub lambat 4 detik, dengan dan tanpa read timeout.
- **Salah kaprah umum:** (1) "Library pasti punya default yang masuk akal." Jangan andalkan; tulis
  sendiri. (2) "Timeout berarti tidak tertagih." (3) "Timeout panjang lebih aman." Ia menahan thread
  lebih lama.
- **Pendalaman:** [S] Total waktu = percobaan × (timeout + jeda), harus di bawah timeout pemanggilmu.
  [B] Deadline yang diteruskan antarlayanan.
- **Tambahan untuk halaman:** nilai tanpa satuan dibaca **milidetik**: `read-timeout=30` artinya
  30 ms, tulis `30s` atau `500ms`. Connect timeout habis sebelum request terkirim. Read timeout habis
  sesudah request dikirim, jadi hasilnya tidak diketahui.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu request checkout memanggil cek stok (read timeout 2 detik), lalu cek poin (read
  timeout 3 detik), berurutan. Aplikasi mobile yang memanggilmu menyerah sesudah 4 detik. Aman?
- **Pertanyaan varian:** Gateway sering butuh 10 detik untuk memproses. Rekanmu menaikkan connect timeout dari
  `500ms` ke `30s` dan membiarkan read timeout `2s`. Apa akibatnya?
- **Kriteria tuntas:** Tidak aman: terburuk paling sedikit 5 detik (keduanya dijumlah), pemanggil sudah pergi
  padahal server masih bekerja; perkecil atau buat anggaran total di bawah 4 detik. Varian: tidak
  menolong, lama memproses dibatasi read timeout, jadi tetap putus di 2 detik; saat gateway tidak bisa
  disambung, thread malah bisa tertahan sampai 30 detik.
- **Jawaban keliru yang lazim:** "Aman, tidak ada satu timeout pun yang lebih dari 4 detik."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Stub ditunda 4 detik, read timeout 1 detik. Berapa tagihan
  yang tercatat di stub?
- **Perintah:**
  ```
  cd ~/labs/spring/6-06 && L=src/main/java/lab/idp/bayar/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-06 tidak ada, ulangi Persiapan"
  cat > $L/K2Controller.java <<'EOF'
  package lab.idp.bayar.latihan;

  import java.util.Map;
  import org.springframework.core.NestedExceptionUtils;
  import org.springframework.http.MediaType;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.client.ResourceAccessException;
  import org.springframework.web.client.RestClient;

  @RestController
  class K2Controller {
      private final RestClient http;

      K2Controller(RestClient.Builder builder) {
          this.http = builder.build();
      }

      @GetMapping("/latihan/k2")
      String k2() {
          try {
              return http.post().uri("http://localhost:58662/charges")
                      .contentType(MediaType.APPLICATION_JSON)
                      .body(Map.of("orderId", "k2", "amount", 100))
                      .retrieve().body(String.class).trim();
          } catch (ResourceAccessException e) {
              return "tidak ada jawaban: " + NestedExceptionUtils.getMostSpecificCause(e).getClass().getSimpleName();
          }
      }
  }
  EOF
  stub && atur delayMs=4000
  nyala && api /latihan/k2
  kosong; atur delayMs=4000
  nyala --spring.http.clients.read-timeout=1s && api /latihan/k2
  hitung
  mati; stubmati; rm $L/K2Controller.java target/classes/lab/idp/bayar/latihan/K2Controller.class; rmdir $L
  ```
- **Hasil diharapkan:** Tanpa timeout: JSON tagihan, `waktu` kurang lebih 4 detik. Dengan timeout:
  `tidak ada jawaban: HttpTimeoutException`, `waktu` kurang lebih 1 detik (request pertama bisa lebih
  lama). `hitung` menampilkan `tagihan=1`: sudah tertagih walau kamu menyerah.
- **Gerbang 2:** Minta mentee menjelaskan apa yang akan ia katakan ke pelanggan pada kasus kedua.
