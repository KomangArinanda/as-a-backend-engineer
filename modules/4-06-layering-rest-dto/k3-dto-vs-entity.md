# K3. DTO vs entity: kenapa entity tidak keluar dari service [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Entity adalah bentuk **database**. DTO adalah bentuk **kontrak** dengan klien: request
  DTO (yang boleh dikirim klien) dan response DTO (yang boleh dilihat klien), biasanya `record`.
  Entity tidak keluar dari service.
- **Mekanisme:** Jackson membaca semua getter. Akibatnya pada entity: (1) relasi LAZY diakses di
  luar transaksi, gagal dimuat; (2) relasi dua arah berputar `order → items → order → ...`;
  (3) field internal ikut terkirim; (4) dengan `open-in-view` aktif (4-04 K6), relasi dimuat
  diam-diam dari controller, jadi N+1 tersembunyi. Request berupa entity juga berbahaya: klien
  bisa mengisi `id` atau `status`.
- **Arah masuk:** entity sebagai `@RequestBody` membiarkan klien mengisi field apa pun yang dikenal
  Jackson, termasuk `id`. `save` pada entity ber-`id` yang sudah ada menimpa baris itu.
- **Analogi:** Menyerahkan buku kas asli ke pelanggan dibanding mencetak struk. Analogi ini
  berhenti di satu titik: buku kas tidak bisa memuat halaman baru sendiri, proxy LAZY bisa.
- **Contoh konkret:** Hands-on: tiga endpoint yang mengembalikan entity.
- **Salah kaprah umum:** (1) "`@JsonIgnore` dan `EAGER` menyelesaikannya." Keduanya menambal satu
  gejala dan mengikat database ke kontrak. (2) "Status `200` berarti responsnya utuh." Lihat
  percobaan B. (3) "DTO cuma menduplikasi." Ia memisahkan dua hal yang berubah karena alasan beda.
- **Pendalaman:** [S] proyeksi (4-04 K5) mengisi DTO langsung dari query.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu mengganti nama field Java `fullName` menjadi `name` supaya ringkas; kolom
  database tetap (`@Column(name = "full_name")`). Apa yang dialami klien kalau API mengembalikan
  entity, dan kalau mengembalikan record response yang diisi mapper?
- **Pertanyaan varian:** Service mengembalikan entity `Karyawan`, lalu controller mengubahnya menjadi DTO berisi nama
  divisi (relasi LAZY), dengan `open-in-view` mati. Apa yang terjadi, dan apa yang kamu pindahkan?
- **Kriteria tuntas:** Entity: kunci JSON ikut jadi `name` dan klien rusak tanpa satu pun error build. DTO: kontrak
  tetap, yang berubah hanya sumber di mapper, dan mapper ketat menagihnya saat build. Varian: gagal
  memuat relasi karena transaksi sudah selesai; pemetaan dipindah ke dalam method service yang
  transaksional (atau relasinya diambil sekalian di query).
- **Jawaban keliru yang lazim:** "JSON ikut nama kolom, jadi tidak ada yang berubah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Status HTTP dan isi untuk A (entity biasa), B (order plus
  item yang sudah dimuat), C (pelanggan)?
- **Perintah:**
  ```
  mkdir -p src/main/java/lab/idp/toko/latihan
  cat > src/main/java/lab/idp/toko/latihan/BocorController.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.entity.Customer;
  import lab.idp.toko.entity.Order;
  import lab.idp.toko.repository.CustomerRepository;
  import lab.idp.toko.repository.OrderRepository;
  import org.springframework.web.bind.annotation.*;

  @RestController // sengaja salah: entity langsung jadi JSON
  class BocorController {

      private final OrderRepository orders;
      private final CustomerRepository customers;

      BocorController(OrderRepository orders, CustomerRepository customers) {
          this.orders = orders;
          this.customers = customers;
      }

      @GetMapping("/latihan/lazy/{id}")
      Order lazy(@PathVariable Long id) { return orders.findById(id).orElseThrow(); }

      @GetMapping("/latihan/penuh/{id}")
      Order penuh(@PathVariable Long id) { return orders.findDetail(id).orElseThrow(); }

      @GetMapping("/latihan/pelanggan/{id}")
      Customer pelanggan(@PathVariable Long id) { return customers.findById(id).orElseThrow(); }
  }
  EOF
  nyala
  api /latihan/lazy/1
  curl -s -o out.json -w 'status %{http_code} byte %{size_download}\n' localhost:$APP_PORT/latihan/penuh/1
  python3 -m json.tool out.json > /dev/null 2>&1 && echo "JSON valid, tapi isinya rekursi"
  api /latihan/pelanggan/1
  grep -oE '(Could not initialize proxy|Document nesting depth \([0-9]+\))' app.log | sort | uniq -c
  nyala --spring.jpa.open-in-view=true
  curl -s -o out.json -w 'status %{http_code}\n' localhost:$APP_PORT/latihan/lazy/1
  echo "sql: $(grep -c 'org.hibernate.SQL' app.log)"
  mati; rm -r src/main/java/lab/idp/toko/latihan out.json
  ```
- **Hasil diharapkan:** A: `status 500`. B: `status 200`, puluhan ribu byte, lalu `JSON valid, tapi isinya rekursi`
  (Jackson memotong di kedalaman 500 dan menutup kurung, jadi JSON-nya tetap valid). C: `200` dan `internalNote` berisi
  `RAHASIA: ...` terlihat. Log menyebut `Could not initialize proxy` dan `Document nesting depth
  (501)`. Dengan `open-in-view=true`: A menjadi `200` (lalu rusak karena rekursi) dan `sql: 3`:
  dua query tambahan lahir dari serialisasi.
- **Gerbang 2:** Kalau mentee mengusulkan `EAGER`: tanya apa yang terjadi pada endpoint daftar dan
  pada `internalNote`.
