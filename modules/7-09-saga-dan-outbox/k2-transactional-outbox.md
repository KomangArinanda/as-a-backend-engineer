# K2. Transactional outbox: event ditulis dalam transaksi yang sama [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Transactional outbox menghapus dual-write dengan menulis event sebagai baris di tabel `outbox` pada
  database yang sama dengan data bisnis, dalam satu transaksi. Commit menyimpan order dan event bersama, rollback
  membuang keduanya. Pengiriman ke Kafka dipisah ke proses lain yang membaca tabel itu (K3). Kafka tidak lagi
  berada di dalam transaksi bisnis, jadi tidak ada lagi event hantu dan tidak ada lagi event yang hilang di
  jendela commit.
- **Mekanisme:** Tabel `outbox` punya `id` berurutan (`bigserial`), `aggregate_id` (misalnya `orderId`), `topic`,
  `event_type`, `payload` (envelope JSON dari 7-03, `eventId` sudah di dalamnya), `created_at`, dan `sent_at` yang
  `NULL` sampai terkirim. Di lab, `Outbox.tulis` hanya `INSERT` dan **tidak membuka transaksi sendiri**: ia
  memakai transaksi pemanggil. Itu intinya. Kalau method ini dipanggil di luar transaksi, baris outbox commit
  sendiri dan jaminannya hilang. `eventId` dibuat saat menulis, bukan saat mengirim, supaya salinan hasil kirim
  ulang tetap punya identitas sama (K3). Indeks parsial `WHERE sent_at IS NULL` menjaga pembacaan tetap murah
  walau tabel membesar. Tabel yang tumbuh terus perlu dibersihkan (hapus baris lama yang terkirim). `TODO(verify)`:
  strategi retensi yang disarankan.
- **Analogi:** Menulis surat dan memasukkannya ke kotak "keluar" di meja yang sama dengan buku kas, dalam satu gerakan.
  Kurir mengambil dari kotak itu nanti. Analogi ini berhenti di satu titik: kurir bisa mengambil surat yang sama
  dua kali kalau ia lupa mencatat, sedangkan di kantor surat itu hanya satu.
- **Contoh konkret:** Mode `outbox` di `OrderService.pesan`: `simpan(...)` lalu `outbox.tulis(topik, id,
  "OrderCreated", isi)` di dalam `tx.executeWithoutResult`. `gagal=true` melempar sebelum commit: tidak ada order dan
  tidak ada baris outbox. `crash=true` mematikan JVM sesudah commit: order dan baris outbox sudah ada, `sent_at` masih `NULL`.
- **Salah kaprah umum:** (1) "Outbox mengirim event." Ia hanya menyimpannya, pengiriman tugas poller. (2) "Tulis
  outbox di transaksi terpisah, tetap aman." Itu dual-write ke dua transaksi. (3) "Outbox menjamin exactly-once."
  Ia menjamin event tidak hilang dan tidak bohong, tetapi bisa terbit lebih dari sekali (K3). (4) "Outbox butuh
  Kafka hidup saat checkout." Tidak: checkout tetap sukses kalau Kafka mati, event menunggu di tabel.
- **Pendalaman:** [S] Sama dengan after-commit di 4-08 K6 yang diberi memori durable. [B] Outbox di MongoDB atau
  NoSQL perlu transaksi dokumen yang sama, `TODO(verify)`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Seorang rekan membuat `eventId` di dalam poller, tepat sebelum `send`, bukan saat baris outbox
  ditulis. Apa yang berubah ketika satu baris terbit dua kali, dan siapa yang menanggung akibatnya?
- **Pertanyaan varian:** Kafka mati selama satu jam. Apa yang dialami pelanggan saat checkout, dan apa yang
  terjadi pada baris outbox?
- **Kriteria tuntas:** Salinan hasil kirim ulang mendapat `eventId` berbeda, jadi consumer tidak bisa mengenalinya sebagai
  event yang sama: `processed_event` tidak menahan, efek bisnis jalan dua kali (dua pembayaran). Identitas harus
  dibuat sekali, saat menulis, dan ikut baris itu selamanya. Varian: checkout tetap sukses, baris menumpuk dengan `sent_at NULL`,
  dan terbit setelah Kafka pulih (event terlambat, tidak hilang). Perlu alarm untuk umur baris tertua yang belum terkirim.
- **Jawaban keliru yang lazim:** "Outbox membuat event langsung masuk Kafka."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan `gagal=true` dan mode `outbox`, berapa baris di `orders` dan
  `outbox`? Dengan `crash=true`, apa yang ada di kedua tabel dan apa isi `sent_at`?
- **Perintah:**
  ```
  cd ~/labs/spring/7-09
  sed -i.bak 's|// TODO(lab): tulis event OrderCreated.*|outbox.tulis(topik, id, "OrderCreated", isi);|' $S/OrderService.java
  grep -n 'outbox.tulis' $S/OrderService.java
  ulang; nyala
  api "/pesan?id=b-1&mode=outbox&gagal=true" -X POST; api /ringkas
  api "/pesan?id=b-2&mode=outbox" -X POST; api /ringkas
  pm -c "SELECT id, aggregate_id, topic, event_type, sent_at FROM outbox"
  echo "event di topik: $(jumlah lab-saga-order)"
  api "/pesan?id=b-3&mode=outbox&crash=true" -X POST; sleep 1
  pm -c "SELECT order_id FROM orders ORDER BY 1" -c "SELECT aggregate_id, sent_at IS NULL AS belum FROM outbox ORDER BY id"
  mati
  ```
- **Hasil diharapkan:** `sed` mengganti satu baris (boleh juga kamu ketik sendiri di editor, lalu hapus `.bak`).
  Setelah `b-1`: `orders=0 outbox=0 belum_terkirim=0 processed=0`. Setelah `b-2`: `orders=1 outbox=1 belum_terkirim=1`, baris
  `2|b-2|lab-saga-order|OrderCreated|` dengan `sent_at` kosong (`id` mulai dari `2`: sequence tidak ikut rollback, jadi `b-1`
  menghabiskan `1`), event di topik `0` (belum ada poller). Setelah `b-3`
  (JVM mati): order `b-2` dan `b-3`, dan outbox `b-2|t`, `b-3|t` (kedua `sent_at` masih `NULL`). Event tidak hilang walau JVM mati.
- **Fakta tambahan (diverifikasi, slot uji):** Baris outbox berisi envelope penuh, misalnya `{"eventId":"...","type":
  "OrderCreated","version":1,"occurredAt":"...","payload":{"customerId":"c-1","orderId":"b-9","totalAmount":50000}}`.
  Kalau `outbox.tulis` dipanggil SEBELUM transaksi order dibuka (autocommit, mode `luar` buatan penguji), `gagal=true`
  meninggalkan baris outbox tanpa order: poller menerbitkannya, saga menulis `b-5|PAID` untuk order yang tidak ada.
  Pemeriksaan: `SELECT o.aggregate_id FROM outbox o LEFT JOIN orders r ON r.order_id = o.aggregate_id WHERE
  o.event_type='OrderCreated' AND r.order_id IS NULL` menemukannya. Mode `outbox` yang benar dengan `gagal=true` tidak
  menambah baris outbox maupun pembayaran.
- **Gerbang 2:** Kalau mentee memprediksi event sudah di topik: minta ia menunjuk kode yang mengirim ke Kafka
  di mode `outbox`. Tidak ada, itu pekerjaan poller (K3).
