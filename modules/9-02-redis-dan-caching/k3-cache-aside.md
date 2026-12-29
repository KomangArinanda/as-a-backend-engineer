# K3. Cache-aside dan write-through [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Cache adalah salinan yang lebih cepat dibaca; database tetap sumber
  kebenaran. Pada cache-aside, aplikasi membaca cache, dan bila kosong (miss)
  membaca database lalu mengisi cache. Pada write-through, setiap penulisan
  lewat lapisan cache yang menulis cache dan database sebelum menjawab.
- **Mekanisme:** Cache-aside hanya menyimpan data yang benar-benar diminta.
  Request pertama membayar harga penuh (cold cache). Bila cache mati, aplikasi
  masih bisa membaca database, asalkan error cache ditangkap, timeout pendek,
  dan database sanggup menahan bebannya. Write-through menjaga cache terisi,
  tetapi menambah latency tulis dan bisa menyimpan data yang tidak pernah
  dibaca; ia juga tidak membuat dua penulisan menjadi satu transaksi.
  Write-behind (tulis cache dulu, database belakangan) cepat tetapi bisa
  kehilangan data.
- **Analogi:** Catatan tempel di meja berisi nomor yang sering dicari di buku
  telepon. Analogi berhenti di sini: catatan tempel dipakai satu orang,
  sedangkan cache dipakai banyak server dan banyak penulis.
- **Contoh konkret:** Detail produk yang menghitung total terjual dibaca jauh
  lebih sering daripada diubah, sehingga cocok untuk cache-aside dengan key
  `produk:v1:<id>`. Versi di key memudahkan perubahan bentuk JSON.
- **Salah kaprah umum:** (1) "Semua query harus di-cache." Data yang jarang
  dibaca ulang atau harus selalu tepat tidak cocok. (2) "Cache memperbaiki
  query yang buruk." Saat miss, query itu tetap dijalankan. (3) "Kalau Redis
  mati, wajar aplikasi mati."
- **Pendalaman:** [S] Cache null dengan TTL pendek untuk menahan permintaan id
  yang tidak ada (cache penetration). Spring juga menyediakan `@Cacheable`;
  pahami dulu alurnya secara manual.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Endpoint pencarian menerima teks bebas, beberapa filter,
  urutan, dan nomor halaman. Rekan mengusulkan cache-aside dengan seluruh query
  string sebagai key. Apa yang Anda perkirakan, dan apa usul Anda?
- **Pertanyaan varian:** Dua instance aplikasi menyimpan cache di memori proses
  masing-masing, bukan di Redis. Harga diubah lewat instance A, yang membuang
  salinannya. Apa yang dilihat pembeli?
- **Kriteria tuntas:** Kombinasi key sangat banyak sehingga sebagian besar hanya
  dibaca sekali; ukur sebaran query, cache hanya kombinasi populer atau detail
  per item, dan samakan bentuk parameter. Varian: instance B tetap menyajikan
  harga lama sampai salinannya habis; pakai cache bersama atau siarkan
  invalidasi.
- **Jawaban keliru yang lazim:** "Cache semuanya, TTL lima menit."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Harga diubah langsung di database setelah
  cache terisi. Apa yang dibaca fungsi `baca` berikutnya?
- **Perintah:**
  ```
  baca() { local v; v=$(rc GET latihan:harga:7); if [ -n "$v" ]; then echo "hit  $v"; else v=$(pm -At -c "SELECT harga FROM produk WHERE id = 7"); rc SET latihan:harga:7 "$v" EX 60 >/dev/null; echo "miss $v"; fi; }
  rc FLUSHDB
  baca
  baca
  pm -c "UPDATE produk SET harga = 11000 WHERE id = 7"
  baca
  rc DEL latihan:harga:7
  baca
  pm -q -c "UPDATE produk SET harga = 10700 WHERE id = 7"
  rc DEL latihan:harga:7
  ```
- **Hasil diharapkan:** `miss 10700.00`, `hit  10700.00`, `UPDATE 1`,
  `hit  10700.00` (basi), lalu setelah `DEL`: `miss 11000.00`.
- **Gerbang 2:** Cache-aside berarti aplikasi yang bertanggung jawab atas isi
  dan pembuangan salinan. Database tidak tahu cache itu ada.
