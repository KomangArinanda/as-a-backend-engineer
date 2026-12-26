# K2. Layering: tanggung jawab tiap layer dan arah dependensi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tiga layer, satu arah: **controller → service → repository**. Controller menerjemahkan
  HTTP, service memegang aturan bisnis dan batas transaksi, repository berbicara dengan database.
  Layer bawah tidak tahu siapa pemanggilnya.
- **Mekanisme:** Tiap layer adalah bean yang disuntik lewat constructor. Yang tidak boleh:
  controller menulis aturan, membuka transaksi, atau memanggil repository; service menerima
  `HttpServletRequest` atau mengembalikan `ResponseEntity`; repository memutuskan aturan.
  Uji cepat: kalau pintu masuk kedua (job, consumer pesan, endpoint impor) datang, apakah aturan
  ikut berlaku tanpa disalin?
- **Batas transaksi:** tanpa transaksi, tiap perintah tulis langsung commit sendiri. Kalau satu
  kasus bisnis menulis dua kali dan yang kedua gagal, yang pertama tetap tersimpan. Karena itu
  `@Transactional` dipasang di method service yang mewakili kasus bisnisnya.
- **Analogi:** Restoran: pelayan mencatat pesanan, koki memutuskan cara memasak, gudang menyimpan
  bahan. Analogi ini berhenti di satu titik: layer adalah pembagian tanggung jawab kode, bukan
  orang atau server yang terpisah.
- **Contoh konkret:** Hands-on: baca controller "semua ada di sini" dan lihat dependensinya.
- **Salah kaprah umum:** (1) "Service yang hanya meneruskan ke repository itu wajib salah." Kadang
  tipis, tetapi ia tempat transaksi dan aturan berikutnya. (2) "Layering = tiga folder." Tanpa arah
  dependensi yang dijaga, folder hanya hiasan. (3) "`@Transactional` di controller aman."
  Transaksi jadi mengikuti HTTP, bukan kasus bisnis.
- **Pendalaman:** [B] package per fitur dibanding per layer, dan arsitektur hexagonal.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aturan perpustakaan: maksimal tiga buku per anggota. Controller memanggil
  `service.jumlahPinjaman(id)`, dan kalau hasilnya di bawah tiga memanggil `service.pinjam(id, buku)`.
  Kedua method service `@Transactional`, controller tidak menyentuh repository, dan tes arsitektur hijau.
  Apa yang masih salah, dan apa yang kamu pindahkan?
- **Pertanyaan varian:** Rekanmu memberi `@Transactional` pada dua method repository terpisah, lalu memanggil keduanya
  berurutan dari method service tanpa anotasi. "Sudah aman, dua-duanya transaksional." Benar?
- **Kriteria tuntas:** Aturannya tetap tinggal di web: pintu lain yang memanggil `pinjam` melewatinya. Cek
  dan simpan juga berada di dua transaksi terpisah. Pindahkan cek ke dalam `pinjam` yang
  `@Transactional`, controller hanya menerjemahkan hasilnya (bonus: transaksi saja belum menahan dua
  permintaan bersamaan).
Varian: tidak; itu dua
  transaksi, yang pertama sudah commit saat yang kedua gagal. Pasang `@Transactional` di method
  service yang memanggil keduanya.
- **Jawaban keliru yang lazim:** "Controller tidak memanggil repository, jadi layering-nya sudah benar."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sebelum membuka berkasnya: berapa jenis tanggung jawab yang
  akan kamu temukan di `OrderController`? Ke package mana saja controller bergantung?
- **Perintah:**
  ```
  cat src/main/java/lab/idp/toko/controller/OrderController.java
  ./mvnw -q -DskipTests clean compile
  jdeps -verbose:package -e 'lab\.idp\..*' target/classes
  nyala
  J='Content-Type: application/json'
  api /api/v1/orders -H "$J" -d '{"customerId":1,"items":[{"productName":"Kopi Susu","quantity":100,"unitPrice":18000}]}'
  api /api/v1/orders -H "$J" -d '{"customerId":999,"items":[{"productName":"Kopi Susu","quantity":1,"unitPrice":18000}]}'
  api /api/v1/orders -H "$J" -d '{"customerId":1,"items":[]}'
  mati
  ```
- **Hasil diharapkan:** `jdeps` menampilkan `controller -> entity`, `controller -> repository`, dan
  `repository -> entity`. Ketiga permintaan menjawab `422`, `404`, `400`. Di berkasnya ada HTTP,
  transaksi, aturan batas, akses data, dan penyusunan JSON, semuanya dalam satu class.
- **Gerbang 2:** Kalau mentee bilang "jalan, kenapa diubah": minta ia menambahkan (di kepala)
  endpoint impor dan menyebut baris mana yang harus disalin.
