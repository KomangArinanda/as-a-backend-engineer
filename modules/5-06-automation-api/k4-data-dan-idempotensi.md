# K4. Data dan idempotensi tes: data sendiri, tanpa urutan, bisa diulang [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tes automation berjalan di lingkungan yang **tidak dibersihkan** di antara tes, dan
  sering dijalankan ulang di lingkungan yang sama. Maka tiap tes harus membuat datanya sendiri
  dengan id unik, tidak mengandalkan data tes lain, dan tidak peduli urutan. Tes yang
  hijau di run pertama dan merah di run kedua adalah tes yang rusak.
- **Mekanisme:** (1) **Data unik**: email pelanggan berisi bagian acak (`unik()`), jadi
  `UNIQUE(email)` tidak pernah bertabrakan, dan hasil tes tidak bergantung baris lama. (2) **Tanpa
  id tetap**: jangan menulis `/orders/1`. Ambil id dari respons pembuatan. (3) **Stub milik
  tes**: WireMock dipakai bersama semua tes. Stub global "semua pembayaran gagal" merusak tes
  lain. Solusinya mencocokkan stub pada nilai unik milik tes (di sini jumlah tagihan, lewat
  `matchesJsonPath`), memberinya prioritas lebih tinggi dari stub bawaan, dan menghapusnya di
  `finally`. (4) **Tidak ada pembersihan massal**: `TRUNCATE` di lingkungan bersama menghapus
  data tim lain, dan black-box tidak punya akses itu. Lingkungan dibuang utuh dengan
  `down -v` hanya bila ia milikmu (Compose lokal atau pipeline). (5) **Penjaga lingkungan**: sebelum
  tes mengirim apa pun, kelas dasar memeriksa host dari `BASE_URL` dan `WM_URL`. Hanya
  `localhost` dan `127.0.0.1`, kecuali host itu **ditulis eksplisit** di `HOST_DIIZINKAN`
  (mis. staging). Salah ketik satu variabel di pipeline tidak boleh membuat tes menulis ke
  produksi. (6) **Idempotent**: menjalankan suite dua kali berturut-turut pada lingkungan yang
  sama harus hijau dua kali.
- **Analogi:** Dokter gigi yang memakai alat steril baru untuk tiap pasien dan tidak pernah
  mengandalkan sisa kerja pasien sebelumnya. Analogi ini berhenti di satu titik: alat bisa
  dibuang, sedangkan data tes menumpuk di database bersama, jadi unik saja belum cukup bila
  lingkungannya tidak pernah dibuang.
- **Contoh konkret:** `K4Test` punya tiga tes. `pelangganEmailTetap` memakai email yang sama tiap
  run. `pelangganEmailUnik` memakai `unik()`. `stubMilikSendiri_...` menstub gateway hanya untuk
  jumlah uniknya. Run pertama pada lingkungan baru hijau semua. Run kedua: `pelangganEmailTetap` merah
  (`expected: 201`, `but was: 500`, email sudah ada), dua lainnya tetap hijau.
- **Jurnal gateway:** WireMock mengingat semua request. Hitungan yang disaring dengan jumlah tetap
  bernilai 1 di run pertama dan 2 di run kedua; saring dengan nilai unik milik tes.
- **Salah kaprah umum:** (1) "Hijau sekali berarti benar." Hijau dua kali berturut-turut dan hijau
  bila dijalankan sendirian adalah syarat minimum. (2) "Bersihkan data di `@AfterEach`." Kalau tes
  mati di tengah, pembersihan tidak jalan, dan di staging bersama kamu menghapus data orang lain.
  Data unik lebih aman. (3) "`TRUNCATE` sebelum tiap tes seperti di integrasi." Itu di JVM tes dengan
  database milik tes (5-05). Di sini kamu tidak punya akses itu.
- **Pendalaman:** [S] Menandai data tes (akhiran email `@tes.local`) supaya mudah dibersihkan
  berkala. [B] Urutan acak (`junit.jupiter.testmethod.order.default`) untuk mengungkap
  ketergantungan urutan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Misalkan ada endpoint `GET /orders?status=BARU`. Tesmu membuat satu order, lalu
  menegaskan daftar itu berisi tepat satu elemen. Kenapa rapuh, dan asersi apa penggantinya?
- **Pertanyaan varian:** Tes memakai kode voucher `HEMAT10` yang hanya bisa dipakai sekali dan
  di-seed di lingkungan. Run pertama hijau, berikutnya merah. Bagaimana membuatnya bisa diulang
  tanpa mengosongkan database?
- **Kriteria tuntas:** Order dari tes lain dan run lama ikut terdaftar. Tegaskan daftar **memuat**
  id milik tes (dan elemen yang dimuat berstatus `BARU`), bukan jumlah totalnya. Varian: tes membuat
  voucher unik sendiri lewat API (atau API khusus data tes), atau berjalan di lingkungan efemeral
  miliknya yang di-seed ulang. Bukan `TRUNCATE` di lingkungan bersama.
- **Jawaban keliru yang lazim:** "Atur urutan tes" atau "hapus semua data sebelum tes".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** `K4Test` dijalankan dua kali pada lingkungan yang sama.
  Tes mana yang merah di run kedua, dan dengan pesan apa? Berapa kali gateway dipanggil di tes
  ketiga (ingat `PAYMENT_MAX_PERCOBAAN`)?
- **Perintah:** Mulai dari lingkungan baru supaya run pertama bersih, lalu tulis tesnya.
  ```
  cd ~/labs/spring/5-06/toko
  docker compose -p idp-lab-5-06 down -v > /dev/null 2>&1
  docker compose -p idp-lab-5-06 up -d --wait > /dev/null 2>&1; echo "naik: $?"
  cd ~/labs/spring/5-06/tes-api
  cat > src/test/java/lab/idp/api/K4Test.java <<'EOF'
  package lab.idp.api;

  import static org.assertj.core.api.Assertions.assertThat;

  import java.math.BigDecimal;
  import org.junit.jupiter.api.Test;

  class K4Test extends ApiTestBase {

      @Test
      void pelangganEmailTetap() {
          Respons r = post("/customers", "{\"email\":\"tetap@tes.local\",\"nama\":\"Budi\"}");
          assertThat(r.status()).isEqualTo(201);
      }

      @Test
      void pelangganEmailUnik() {
          Respons r = post("/customers", "{\"email\":\"" + unik() + "@tes.local\",\"nama\":\"Budi\"}");
          assertThat(r.status()).isEqualTo(201);
      }

      @Test
      void stubMilikSendiri_gatewayError_dijawab502() {
          long pelanggan = buatPelanggan();
          BigDecimal harga = hargaUnik();
          String stub = stubGateway(harga, "{\"status\":500}");
          try {
              long id = post("/orders", bodyOrder(pelanggan, harga)).body().path("id").asLong();

              Respons r = post("/orders/" + id + "/bayar", null);

              assertThat(r.status()).isEqualTo(502);
              System.out.println(">> panggilan ke gateway: " + jumlahPanggilanGateway(harga));
          } finally {
              hapusStub(stub);
          }
      }
  }
  EOF
  export BASE_URL=http://127.0.0.1:58560 WM_URL=http://127.0.0.1:56457
  for i in 1 2; do ./mvnw test -Dtest=K4Test > k4-$i.log 2>&1; echo "run $i: $?"; grep -E ">> |expected|but was" k4-$i.log | head -3; done
  ./mvnw test -Dtest='K4Test#pelangganEmailUnik' 2>&1 | grep -E "Tests run:.*[0-9]$"
  BASE_URL=http://prod.example.invalid:58560 ./mvnw test -Dtest='K4Test#pelangganEmailUnik' 2>&1 | grep -o "menolak menembak host non-lokal: [a-z.]*" | head -1
  ```
- **Hasil diharapkan:** `naik: 0`. `run 1: 0` dan `>> panggilan ke gateway: 2`. `run 2: 1`, dengan
  `expected: 201` dan `but was: 500`, plus baris `>>` yang sama. Satu tes jalan sendirian:
  `Tests run: 1, Failures: 0`. Baris terakhir: `menolak menembak host non-lokal: prod.example.invalid`,
  tanpa satu request pun keluar. Lalu perbaiki `pelangganEmailTetap` supaya memakai `unik()`,
  dan jalankan dua kali lagi: hijau dua-duanya.
- **Gerbang 2:** Kalau run 1 sudah merah, lingkungan belum baru (email tetap sudah ada), ulangi
  `down -v` lalu `up`. Itu bukan salah mentee: ia baru saja melihat sendiri kenapa tes itu rapuh.
