# K5. Evolusi API: kompatibilitas mundur dan versi di URL [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Klien lama tidak ikut ter-deploy bersamamu. **Menambah** field opsional umumnya aman;
  **mengganti nama, menghapus, mengubah tipe atau arti**, atau menambah field request yang wajib
  akan mematahkan. Perubahan yang mematahkan diberi versi baru (`/api/v2/...`), `v1` tetap hidup
  sampai kliennya pindah.
- **Mekanisme:** Aman tidaknya bergantung pada klien: klien yang menolak field tak dikenal patah
  oleh penambahan sekalipun. Di server, field tak dikenal pada request diabaikan secara bawaan di
  versi referensi, jadi salah ketik nama field opsional lenyap diam-diam. Versi di URL paling
  mudah dilihat dan di-route. Aturan bisnis tetap satu di service; yang beda hanya DTO dan
  controller.
- **Analogi:** Colokan listrik: menambah stopkontak tidak mengganggu, mengganti bentuknya memaksa
  semua orang ganti alat. Analogi ini berhenti di satu titik: di API kamu sering tidak tahu siapa
  saja yang mencolok.
- **Contoh konkret:** Hands-on: skrip klien membaca `totalAmount`.
- **Salah kaprah umum:** (1) "Ganti nama field itu cuma refactor." Bagi klien itu kontrak.
  (2) "Semua perubahan perlu versi baru." Versi itu mahal: dua kontrak dirawat. (3) "Pengetatan
  validasi aman." Request yang dulu diterima sekarang ditolak: itu juga mematahkan.
- **Fakta tambahan (ada di halaman):** menambah field opsional di request aman; membuatnya wajib
  di `v1` menolak klien lama. Server tetap `200` saat klien patah membaca respons.
- **Pendalaman:** [B] versi lewat header atau media type, dan dukungan versioning bawaan Spring.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Mana yang mematahkan klien lama, dan kenapa: (a) field respons `status` mendapat
  nilai baru `REFUNDED`; (b) endpoint daftar menerima query parameter opsional baru; (c) field
  respons `diskon` yang selama ini selalu angka kini bisa `null`.
- **Pertanyaan varian:** Server baru menambah field request opsional `catatan` dan klien baru mulai
  mengirimnya. Tim juga menyalakan penolakan field tak dikenal. Besok server harus di-rollback ke
  versi lama yang punya setelan penolakan itu. Apa yang terjadi?
- **Kriteria tuntas:** (c) mematahkan: klien mengandaikan angka. (a) berisiko: klien yang hanya
  mengenal nilai lama bisa gagal; jawaban "tergantung klien" diterima kalau alasannya itu.
  (b) aman. Varian: request klien baru yang memuat `catatan` ditolak `400` oleh server lama;
  longgarkan penolakannya atau tahan pengiriman field itu sebelum rollback.
- **Jawaban keliru yang lazim:** "Semua aman karena tidak ada yang dihapus."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Request memuat field `voucher` yang tidak dikenal server:
  ditolak atau diterima?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/V2Controller.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.math.BigDecimal;
  import lab.idp.toko.service.OrderService;
  import org.springframework.web.bind.annotation.*;

  @RestController
  class V2Controller {

      record Uang(BigDecimal amount, String currency) {}

      record OrderV2(Long id, Uang total) {}

      private final OrderService service;

      V2Controller(OrderService service) { this.service = service; }

      @GetMapping("/api/v2/orders/{id}")
      OrderV2 detail(@PathVariable Long id) {
          return new OrderV2(id, new Uang(service.detail(id).totalAmount(), "IDR"));
      }
  }
  EOF
  klien() { curl -s localhost:$APP_PORT/api/$1/orders/1 | python3 -c 'import json,sys; print(json.load(sys.stdin)["totalAmount"])' 2>&1 | tail -1; }
  EKSTRA='{"customerId":1,"voucher":"HEMAT-20","items":[{"productName":"Kopi Susu","quantity":1,"unitPrice":18000}]}'
  nyala; klien v1; klien v2
  api /api/v1/orders -o /dev/null -H "$J" -d "$EKSTRA"
  nyala --spring.jackson.deserialization.fail-on-unknown-properties=true
  api /api/v1/orders -o /dev/null -H "$J" -d "$EKSTRA"
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `klien v1` mencetak angka; `klien v2` mencetak `KeyError: 'totalAmount'`.
  Field `voucher` diterima (`201`), lalu ditolak (`400`) saat properti Jackson dinyalakan.
- **Gerbang 2:** Kalau mentee ingin selalu menolak field asing: apa yang terjadi saat klien versi
  lebih baru memanggil server yang belum di-upgrade?
