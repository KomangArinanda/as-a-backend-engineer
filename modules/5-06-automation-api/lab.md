# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/5-06` (dari Persiapan di `index.md`): `toko` (service, Dockerfile, Compose) dan
`tes-api` (proyek tes). `PG_TAG`, `JAVA_VERSION`, `WIREMOCK_TAG`, `REPO`, `BASE_URL`, dan
`WM_URL` harus terdefinisi di terminal ini (ketik ulang di terminal baru). Docker harus hidup.
`SmokeTest` dari K3 dan kelas dasar `ApiTestBase` dipakai ulang. Berkas `K4Test`
dan `KontrakTest` boleh dihapus: tidak dinilai.

## Hasil akhir
Lingkungan Compose yang naik dengan satu perintah, dan proyek `tes-api` dengan **tiga skenario
alur** di `AlurOrderTest`, `SmokeTest`, serta satu **`smoke.sh`**. Semuanya memanggil service lewat HTTP,
tiap tes membuat datanya sendiri, dan suite hijau dua kali berturut-turut pada lingkungan yang
sama. Suite cukup tajam untuk **gagal** saat konfigurasi atau kode diubah sedikit (mutasi manual).
Plus `CATATAN.md` yang merangkum seluruh tabel level Track 5.

## Aturan aplikasi yang diuji
Kamu tidak boleh membaca database dan tidak perlu membaca kode service. Kontraknya:
- `POST /customers` `{"email","nama"}` menjawab `201` dengan `id`. Email unik.
- `POST /orders` `{"customerId":N,"items":[{"produk","jumlah","harga"}]}` membuat order `BARU`, `201`.
- `POST /orders/{id}/bayar` menagih gateway: sukses `200` dan `DIBAYAR` dengan `paymentRef`. Gateway
  gagal (5xx atau timeout): dicoba ulang sampai `PAYMENT_MAX_PERCOBAAN`, lalu `502` dan status
  tetap `BARU`. Order yang bukan `BARU`: `409`.
- `GET /orders/{id}`: `200`, atau `404` bila tidak ada.
- `POST /orders/{id}/batal`: `200` dan `DIBATALKAN` (dari `BARU` atau `DIBAYAR`). Sudah dibatalkan: `409`.
- Gateway bawaan (`wiremock/mappings`) menjawab sukses untuk semua tagihan. Stub tesmu harus
  memakai jumlah tagihan unik (`hargaUnik()`) supaya tidak mengenai tes lain (K4).

## Langkah
1. **Mulai bersih.** Hapus `K4Test` dan `KontrakTest` beserta `k4-*.log`.
   Buang dan naikkan lagi lingkungan (`down -v`, lalu `up -d --build --wait`, kode keluar `0`).
2. **Skenario 1, alur penuh (`AlurOrderTest`).** Buat pelanggan, buat order, bayar, ambil, batalkan,
   ambil lagi. Tegaskan status HTTP dan `status` di tiap langkah, dan `paymentRef` terisi setelah
   bayar. Tandai `@Tag("smoke")`.
3. **Skenario 2, bayar gagal.** Stub gateway `503` hanya untuk jumlah tagihan tesmu. Bayar: tegaskan
   `502`, status order tetap `BARU` (lewat `GET`), dan gateway dipanggil **tepat dua kali**.
   Stub dihapus di `finally`.
4. **Skenario 3, konflik.** Bayar dua kali: yang kedua `409`. Batalkan dua kali: yang kedua `409`.
   Tambah satu asersi: `GET` ke id yang tidak ada menjawab `404` (id besar yang pasti kosong,
   bukan id tetap kecil).
5. **`smoke.sh`.** Skrip bash di `tes-api` yang membaca `BASE_URL`, memeriksa health, lalu
   satu alur: buat pelanggan unik, buat order, bayar, tegaskan `DIBAYAR`. Kode keluar `0`
   bila lolos, bukan nol bila gagal, dengan satu baris `SMOKE LOLOS` atau `SMOKE GAGAL: <sebab>`.
   Tolak host non-lokal tanpa mengirim request (K4).
6. **Bisa diulang.** Tanpa `Thread.sleep`, tanpa id atau email tetap, tanpa membaca database,
   tanpa mengimpor kelas service. Jalankan `./mvnw test` **dua kali berturut-turut**, lalu tiap
   tes sendirian (`-Dtest='AlurOrderTest#namaTes'`). Semua hijau.
7. **Smoke dan regresi.** `-Dgroups=smoke` menjalankan hanya yang bertanda. Catat waktu smoke dan
   waktu seluruh suite (kurang lebih, bergantung mesinmu). Hentikan app (`stop app`), lihat
   `smoke.sh` dan `-Dgroups=smoke` gagal dengan kode bukan nol, lalu naikkan lagi.
8. **Uji tesmu dengan mutasi.** Salin dulu `cp .env env.asli` dan `cp compose.yaml compose.asli`
   di `toko`, dan `cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli`.
   Terapkan **satu** mutasi, jalankan suite, catat tertangkap atau lolos, lalu kembalikan. Ulangi:
   ```
   sed -i.bak 's/^PAYMENT_MAX_PERCOBAAN=2/PAYMENT_MAX_PERCOBAAN=1/' .env
   sed -i.bak 's#PAYMENT_URL: http://gateway:8080#PAYMENT_URL: http://gateway:8081#' compose.yaml
   sed -i.bak 's/o.getStatus() == Order.Status.DIBATALKAN/false/' src/main/java/lab/idp/toko/OrderService.java
   ```
   Mutasi pertama dan kedua: `docker compose -p idp-lab-5-06 up -d --wait` (Compose membuat ulang
   container yang berubah). Mutasi ketiga mengubah kode: `./mvnw -q -DskipTests package` lalu
   `up -d --build --wait`. Kalau ada yang **lolos**, tambahkan tes yang menangkapnya.
   Kembalikan semuanya di akhir: `cp env.asli .env`, `cp compose.asli compose.yaml`,
   `cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java`, bangun ulang jar dan image,
   `up -d --build --wait`, hapus `*.asli` dan `*.bak`, dan suite hijau lagi.
9. **`CATATAN.md`** di `tes-api`. Tabel lima level dengan kata sendiri (kolom: level, yang nyata,
   yang di-mock, kapan dipakai):
   ```
   | Level | Yang nyata | Yang di-mock | Kapan dipakai |
   |---|---|---|---|
   | Unit service | ... | ... | ... |
   | Unit controller (slice web) | ... | ... | ... |
   | Unit repository (slice data) | ... | ... | ... |
   | Integration | ... | ... | ... |
   | Automation API | ... | ... | ... |
   ```
   Lalu tiga bagian: (a) **Aturan memilih level**: satu kalimat per jenis bug (logika bisnis, kontrak
   HTTP, SQL, sambungan antar layer, rilisan). (b) hasil tiap mutasi (tertangkap atau lolos, dan
   tes mana yang menangkapnya), dan kenapa satu pun dari ketiganya tidak terlihat oleh tes
   integrasi 5-05 (hanya yang ada hubungannya dengan konfigurasi dan image). (c) waktu smoke dan
   suite, kapan masing-masing jalan di pipeline, dan satu kalimat: apa yang **tidak** dibuktikan
   automation API (mis. tiap kombinasi validasi, rumus diskon) dan di level mana itu dibuktikan.
10. **Bersihkan.** `docker compose -p idp-lab-5-06 down -v`, kode produksi dan berkas lingkungan
    sama dengan aslinya, tidak ada `*.bak` dan `*.asli`, dan tidak ada container atau volume
    `idp-lab-5-06` tersisa (lihat `review.md`).

## Petunjuk khusus modul
- Langkah 1, `up --wait` gagal: "Service mana yang `unhealthy`, dan apa kata `logs` service itu?" (K2.)
- Langkah 2, `NullPointerException` atau `0` untuk id: "Apakah responsnya `201` dan field `id` ada
  di level atas? Apa yang dicetak `r.body()`?" (K3.)
- Langkah 3, hitungan panggilan `0`: "Apakah jumlah di stub dan di request sama persis, dan
  apakah stubmu sudah dibuat sebelum bayar?" (K4.)
- Langkah 3, hitungan `1`, bukan `2`: "Berapa `PAYMENT_MAX_PERCOBAAN` di `.env`, dan apakah
  container app sudah memakai nilai itu (`exec app printenv`)?" (K2.)
- Langkah 3, status `200` bukan `502`: "Stub mana yang menang, stubmu atau yang bawaan, dan
  apa yang menentukan?" (K4: prioritas.)
- Langkah 4, tes merah di run kedua: "Data mana yang sama dengan run pertama?" (K4.)
- Langkah 5, `smoke.sh` tidak mengambil `id`: "Apa isi respons `POST /customers`, dan alat apa yang
  bisa mengambil satu angka darinya tanpa library tambahan?" (K3, `sed` atau `grep -o`.)
- Langkah 8, mutasi lolos: "Asersi mana yang akan berbeda hasilnya, dan apakah tesmu menegaskan
  jumlah panggilan gateway, bukan hanya status HTTP?" (K4.)
