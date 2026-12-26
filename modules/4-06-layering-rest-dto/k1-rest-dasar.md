# K1. REST dasar: resource, metode, status, dan JSON [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** REST memodelkan **benda** (resource) sebagai URL, dan **tindakan** sebagai metode HTTP.
  `GET` membaca, `POST` membuat, `PUT` mengganti, `PATCH` mengubah sebagian, `DELETE` menghapus.
  Hasilnya dilaporkan lewat **status code**, bukan lewat teks di body.
- **Mekanisme:** `@RestController` = `@Controller` + `@ResponseBody`: nilai kembalian ditulis
  sebagai body. `@RequestMapping` memberi awalan, `@GetMapping` dkk. memilih metode.
  `@PathVariable` mengambil bagian path (identitas), `@RequestParam` mengambil query string
  (saringan, halaman), `@RequestBody` mengubah JSON menjadi objek. `ResponseEntity` mengatur
  status dan header. JSON dikerjakan Jackson; di versi referensi ini seri baru (`tools.jackson`).
- **Ganti vs ubah:** `PUT` mengganti seluruh resource, jadi field yang tidak dikirim ikut hilang
  (`null`) kalau server tidak menolaknya. Untuk mengubah sebagian, sediakan `PATCH`.
- **Analogi:** Perpustakaan: rak dan nomor buku adalah URL, "pinjam" atau "kembalikan" adalah
  metode, stempel petugas adalah status. Analogi ini berhenti di satu titik: HTTP tidak mengingat
  siapa kamu di antara dua permintaan.
- **Contoh konkret:** Hands-on: resource `catatan` di memori.
- **Salah kaprah umum:** (1) "`200` dengan `{"success":false}` itu wajar." Klien, proxy, dan
  monitoring membaca status. (2) "`POST /createCatatan`." Kata kerja sudah ada di metode. (3) "400,
  404, 405, 415 harus kutulis sendiri semua." Banyak yang sudah dikerjakan Spring.
- **Pendalaman:** [S] idempoten: `GET`, `PUT`, `DELETE` boleh diulang dengan efek sama, `POST`
  tidak. Format error yang rapi ada di 4-07.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi mobile mengirim `DELETE /alamat/5`, sinyal putus sebelum jawaban tiba, lalu
  ia mengirim ulang dan mendapat `404`. Apakah ini bug server? Apa yang sebaiknya aplikasi lakukan?
- **Pertanyaan varian:** Rekanmu membuat `GET /langganan/7/hapus` supaya bisa jadi tautan di email. Apa yang bisa salah,
  dan apa gantinya?
- **Kriteria tuntas:** Bukan bug: permintaan pertama sudah menghapus. Idempoten berarti keadaan server sama
  walau diulang, status jawabannya boleh beda. Aplikasi boleh menganggap tujuan tercapai (atau
  memastikan dengan `GET`). Varian: `GET` dianggap hanya membaca, jadi pratinjau tautan, prefetch,
  atau pemindai email bisa memanggilnya tanpa niat pengguna; tautan membuka halaman konfirmasi yang
  lalu mengirim `DELETE` atau `POST`.
- **Jawaban keliru yang lazim:** "Idempoten berarti jawabannya wajib `204` dua kali."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Status untuk: id tidak ada, `id=abc`, metode `PUT` yang
  tidak didaftarkan, body bukan JSON, dan body `{}`?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/toko/latihan
  cat > src/main/java/lab/idp/toko/latihan/CatatanController.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.net.URI;
  import java.util.ArrayList;
  import java.util.List;
  import org.springframework.http.ResponseEntity;
  import org.springframework.web.bind.annotation.*;

  @RestController
  @RequestMapping("/latihan/catatan")
  class CatatanController {

      record Catatan(int id, String isi) {}
      record CatatanBaru(String isi) {}

      private final List<Catatan> daftar = new ArrayList<>(List.of(new Catatan(1, "beli kopi")));

      @GetMapping
      List<Catatan> semua(@RequestParam(defaultValue = "") String cari) {
          return daftar.stream().filter(c -> c.isi().contains(cari)).toList();
      }

      @GetMapping("/{id}")
      ResponseEntity<Catatan> satu(@PathVariable int id) {
          return daftar.stream().filter(c -> c.id() == id).findFirst()
                  .map(ResponseEntity::ok)
                  .orElseGet(() -> ResponseEntity.notFound().build());
      }

      @PostMapping
      ResponseEntity<Catatan> tambah(@RequestBody CatatanBaru baru) {
          Catatan c = new Catatan(daftar.size() + 1, baru.isi());
          daftar.add(c);
          return ResponseEntity.created(URI.create("/latihan/catatan/" + c.id())).body(c);
      }

      @DeleteMapping("/{id}")
      ResponseEntity<Void> hapus(@PathVariable int id) {
          boolean ada = daftar.removeIf(c -> c.id() == id);
          return ada ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
      }
  }
  EOF
  nyala
  J='Content-Type: application/json'
  api '/latihan/catatan?cari=teh'; api /latihan/catatan/1; api /latihan/catatan/9
  api /latihan/catatan -i -H "$J" -d '{"isi":"beli teh"}'
  api /latihan/catatan/1 -X DELETE; api /latihan/catatan/1 -X DELETE
  api /latihan/catatan/abc; api /latihan/catatan -X PUT; api /latihan/catatan -d 'isi=x'
  api /latihan/catatan -H "$J" -d '{"isi":'
  api /latihan/catatan/2 -H 'Accept: application/xml'
  api /latihan/catatan -H "$J" -d '{}'
  api /latihan/catatan
  grep -o 'jackson-databind-[^:]*' cp.txt | head -1
  mati; rm -r src/main/java/lab/idp/toko/latihan
  ```
- **Hasil diharapkan:** `[]` dengan `200`; satu catatan `200`; `404` tanpa body. `POST` menjawab
  `201` dengan `Location: /latihan/catatan/2`. `DELETE` pertama `204`, kedua `404`. Lalu `400`
  (`abc`), `405` (`PUT`), `415` (tanpa `Content-Type` JSON), `400` (JSON rusak), `406` (klien
  minta XML), `201` untuk `{}` dengan `"isi":null`, lalu `500` saat daftar dibaca: data kosong
  yang diterima tadi membuat saringan kena `NullPointerException` (validasi ada di 4-07). Baris
  terakhir menunjukkan jar `jackson-databind` seri baru.
- **Gerbang 2:** Kalau mentee hanya menyalahkan `GET` yang `500`: tanya kapan data rusaknya masuk,
  dan siapa yang seharusnya menolaknya.
