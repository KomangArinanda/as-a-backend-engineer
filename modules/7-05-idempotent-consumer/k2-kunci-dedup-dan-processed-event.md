# K2. Kunci dedup `eventId` dan tabel `processed_event` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Consumer idempotent mengingat event mana yang sudah ia proses, lalu melewati yang sudah pernah.
  Ingatannya satu tabel: `processed_event` dengan `PRIMARY KEY (consumer_group, event_id)`. Sebelum efek bisnis,
  consumer menyisipkan pasangan itu dengan `INSERT ... ON CONFLICT DO NOTHING`. Hasilnya `1` baris (baru, lanjut
  proses) atau `0` baris (sudah pernah, lewati). `UNIQUE` di database yang memutuskan, bukan `if` di Java.
- **Mekanisme:** Kunci dedup harus **identitas peristiwa** yang dibuat satu kali di sumbernya dan terbawa ke tiap
  salinan: `eventId` di amplop (7-03). Bukan `offset` (salinan duplikat dari producer punya offset berbeda, dan
  topik yang dibuat ulang mengulang offset). Bukan hash payload (dua event berbeda boleh punya isi sama, dan satu
  field berubah menghasilkan hash lain). `orderId` hanya cocok kalau satu order tepat satu event dengan tipe itu.
  `consumer_group` ikut dalam kunci: group `pembayaran` dan group `notifikasi` membaca event yang sama dan masing-masing
  harus memprosesnya satu kali, jadi tiap group punya catatan sendiri. Di lab `eventId` diturunkan dari `orderId`
  (`UUID.nameUUIDFromBytes`) supaya salinan dari `/kirim-ganda` otomatis punya `eventId` sama. Di produksi
  `eventId` dibuat sekali saat event dibentuk dan ikut tiap retry. Kolom `uuid` menolak string yang bukan UUID.
  `ON CONFLICT (consumer_group, event_id) DO NOTHING` mengembalikan jumlah baris tersisip lewat `update()` di
  `JdbcClient`: itu yang dicek. `SELECT` dulu baru `INSERT` punya celah (K4), jadi jangan dipakai sebagai penjaga.
- **Analogi:** Resepsionis dengan buku tamu yang tiap barisnya wajib unik per nomor tiket. Tamu yang kembali dengan
  tiket sama tidak bisa menulis baris kedua. Analogi ini berhenti di satu titik: buku tamu tidak peduli apakah
  kunjungan pertama berhasil. Karena itu catatan dan efek wajib commit bersama (K3).
- **Contoh konkret:** Dua kali `INSERT INTO processed_event ... ON CONFLICT DO NOTHING` dengan pasangan yang sama
  mencetak `INSERT 0 1` lalu `INSERT 0 0`. Di lab: 20 order dengan crash pada order ke-7 menghasilkan
  `fulfillment=20`, `dedup=20`, dan satu baris log `DEDUP duplikat dilewati` untuk order ketujuh.
- **Studi kasus (halaman):** topic `lab-k2` berisi 3 order, tiap order dikirim dua kali selang dua detik (offset 0 sampai 5,
  `eventId` sama di offset 0 dan 3; `occurredAt` ikut berbeda tiap pengiriman). Kunci `topic-partisi@offset`
  (kode sementara, bukan `aset/`): enam kunci berbeda, `fulfillment=6 total_amount=72000`, nol `DEDUP`, nol
  `ERROR`. Kunci `unique`: `fulfillment=3 dedup=3`, tiga `DEDUP`. Dua group (`g-k2a`, `g-k2b`) pada topic yang sama:
  `dedup=3` per group, `fulfillment=6` total. `INSERT` dengan teks bukan UUID: `ERROR: invalid input syntax for type uuid`.
- **Salah kaprah umum:** (1) "Pakai `offset` sebagai kunci, sudah unik." Unik per partisi per salinan, bukan per
  peristiwa. (2) "Kunci tanpa `consumer_group` cukup." Dua layanan yang membaca topik sama saling menolak. (3) "Tangkap
  `DuplicateKeyException` saja." Dalam transaksi PostgreSQL, error membuat transaksi `aborted` dan seluruh efek
  ikut batal (K4). `ON CONFLICT DO NOTHING` tidak menimbulkan error. (4) "`eventId` bisa dibuat consumer
  saat pesan diterima." Id yang dibuat saat konsumsi berbeda tiap salinan dan tidak mendeteksi apa pun.
- **Pendalaman:** [S] Tipe kolom: `uuid` (16 byte) lebih kecil dan lebih cepat dari `text` (36 karakter). [B]
  Schema Registry dan Avro memberi struktur amplop, tetapi tidak mengubah kebutuhan kunci dedup.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Layanan `notifikasi` memakai `orderId` sebagai kunci dedup (`UNIQUE (consumer_group, order_id)`).
  Bulan lalu tim menambah event `OrderPaid` untuk order yang sama. Sejak itu pelanggan tidak pernah menerima
  notifikasi "pembayaran diterima", dan log bersih. Kenapa, dan apa kunci yang benar?
- **Pertanyaan varian:** Di producer, `eventId = UUID.randomUUID()` dipanggil di dalam blok yang di-retry saat
  kirim gagal. Apa dampaknya pada dedup di consumer, dan di mana `eventId` seharusnya dibuat?
- **Kriteria tuntas:** `orderId` menamai order, bukan peristiwa. `OrderPaid` untuk order yang sama bertabrakan dengan
  catatan `OrderCreated`, jadi dianggap sudah diproses dan dilewati diam-diam: event hilang untuk layanan itu.
  Kunci yang benar adalah `eventId` (dan group), atau paling tidak pasangan `(orderId, type)` kalau tiap order
  tepat satu event per tipe. Varian: tiap retry menghasilkan `eventId` baru, jadi salinan tidak pernah bertabrakan
  dan dedup tidak mendeteksi apa pun. `eventId` dibuat sekali saat event dibentuk, di luar blok retry, dan
  disimpan bersama event.
- **Jawaban keliru yang lazim:** "Pakai `orderId` saja, pasti unik per order." Atau: "Hash seluruh payload, pasti unik."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kamu menulis `catatJikaBaru` dan cabang `unique`. Apa yang dikembalikan
  pemanggilan kedua dengan pasangan yang sama? Berapa baris `fulfillment` dan `processed_event` setelah crash
  pada record ke-7 dari 20?
- **Perintah:** Di `DedupRepo` ganti `TODO(lab)` dengan method `catatJikaBaru` (satu `INSERT ... ON CONFLICT
  (consumer_group, event_id) DO NOTHING`, kembalikan jumlah baris). Di `PemrosesEvent` isi `case "unique"`: kalau
  `catatJikaBaru` mengembalikan `0`, catat log `DEDUP duplikat dilewati` dan `return`, kalau tidak panggil `efek(e)`.
  ```
  cd ~/labs/spring/7-05
  pe -c "INSERT INTO processed_event VALUES ('g-x', '11111111-1111-1111-1111-111111111111') ON CONFLICT DO NOTHING" \
     -c "INSERT INTO processed_event VALUES ('g-x', '11111111-1111-1111-1111-111111111111') ON CONFLICT DO NOTHING"
  kosong
  nyala > /dev/null; mati    # kompilasi cabang unique
  sh $A/crash.sh k2 --lab.dedup=unique
  grep -c 'DEDUP duplikat' app.log
  ```
- **Hasil diharapkan:** Dua `INSERT` dengan pasangan sama: `INSERT 0 1` lalu `INSERT 0 0`. `crash.sh`: `ganda=1` (pengiriman), `fulfillment=20 order_unik=20 total_amount=410000 dedup=20`.
  `grep -c` memberi `1`. Baris pengiriman ganda ada di log, efeknya tidak ada di database.
- **Gerbang 2:** Kalau `fulfillment` masih 21: minta mentee memeriksa `lab.dedup` di `app.log` (baris `MASUK mode=`)
  dan apakah `case "unique"` benar-benar dijalankan. Kalau `dedup=0`: ia lupa memanggil `catatJikaBaru`.
