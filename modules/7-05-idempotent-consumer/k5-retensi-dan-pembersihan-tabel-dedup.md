# K5. Retensi dan pembersihan tabel dedup [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tabel `processed_event` tumbuh satu baris per event per group, selamanya, kalau tidak dibersihkan. Menghapus
  baris lama itu wajib, tetapi baris yang dihapus berhenti melindungi. Aturannya: usia baris dedup yang dipertahankan
  harus **lebih panjang** dari usia terpanjang sebuah salinan event masih bisa tiba. Salinan lebih tua dari batas itu
  akan diproses lagi sebagai event baru.
- **Mekanisme:** Salinan bisa tiba selama event masih ada di topik (`retention.ms` topik, bawaan kurang lebih tujuh
  hari di lab), selama event masih mungkin di-redrive dari DLQ (7-06, bisa berhari-hari sesudah gagal), dan selama
  operator masih mungkin mereset offset group ke awal. Pegangan: retensi dedup = retensi topik + masa redrive +
  margin. Kalau topik menyimpan 7 hari dan redrive paling lama 3 hari, simpan 14 hari. Untuk event yang tidak
  pernah di-replay dan topiknya `retention.ms` pendek, jendelanya bisa pendek. Pembersihan:
  `DELETE FROM processed_event WHERE processed_at < now() - interval '14 days'`, dijalankan berkala (scheduler, 6-05).
  Indeks di `processed_at` (ada di `schema.sql`) mencegah `seq scan` penuh. Hapus per batch (mis. 10.000 baris,
  diulang) supaya transaksi pendek dan tidak menahan autovacuum. Tabel besar: partisi berdasarkan `processed_at`
  dan `DROP` partisi tua. `DELETE` tidak langsung mengecilkan berkas: ruangnya dipakai ulang oleh `INSERT` berikutnya
  setelah vacuum.
- **Analogi:** Buku tamu hotel yang halamannya dirobek setelah setahun. Tamu lama yang datang di tahun kedua dicatat
  sebagai tamu baru. Analogi ini berhenti di satu titik: tamu yang mengaku "sudah pernah" tidak bisa dicek di sumber
  lain, sedangkan event masih bisa dicari di topik selama retensinya belum lewat.
- **Contoh konkret:** 5 order diproses, dedup mencatat 5. Offset direset ke awal: `fulfillment` tetap 5 (lima log
  `DEDUP duplikat dilewati`). Baris dedup dihapus, offset direset lagi: `fulfillment=10`, `total_amount` dua kali lipat.
- **Studi kasus (halaman):** `lab-k5c` 5 order: `fulfillment=5 dedup=5`, baris diberi umur 2 hari, `DELETE ... < now() - interval '24 hours'`
  mencetak `DELETE 5`, `kafka-get-offsets` tertua `0` dan ujung `5`, dedup 0, reset offset: `fulfillment=10 total_amount=130000`,
  `DEDUP duplikat` 0. Dengan `DELETE ... '14 days'`: `DELETE 0`, reset offset: `DEDUP=5`, `fulfillment=5`. Tabel 500.000 baris
  (kurang lebih 73 MB, `ANALYZE`): `EXPLAIN ... LIMIT 10000` memakai `Index Scan using ..._processed_at_idx`. Pada 12 baris
  planner memilih `Seq Scan`. Partisi tabel dan `DROP` partisi belum dijalankan: `TODO(verify)`.
- **Salah kaprah umum:** (1) "Dedup cukup 1 jam, duplikat datang cepat." Crash dan restart cepat, tetapi redrive dan
  reset offset datang lama sesudahnya. (2) "`TRUNCATE` tiap malam supaya tabel kecil." Replay berikutnya melipatgandakan
  efek. (3) "Retensi dedup boleh lebih pendek dari retensi topik." Event yang masih bisa dibaca bisa diproses ulang.
  (4) "Hapus satu `DELETE` raksasa." Transaksi panjang, lock, dan bloat. (5) "Tabel dedup tidak butuh indeks pada waktu."
- **Pendalaman:** [S] Ukuran: 1000 event per detik menjadi sekitar 86 juta baris per hari, jadi hitung sebelum memilih
  14 hari. [B] `pg_partman` untuk partisi otomatis. Kalau topiknya `compact`, retensi dedup bisa tak terbatas:
  pertimbangkan kunci bisnis sebagai gantinya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu group memproses 2000 event per detik. Topik menyimpan 3 hari, dan operator bisa me-reset offset
  sampai 4 hari ke belakang. (a) Berapa retensi dedup yang kamu pilih dan kira-kira berapa baris di tabel dalam
  keadaan stabil? (b) Tabel itu sudah 2 miliar baris dan `DELETE` malam hari berjalan dua jam sambil menahan
  database. Apa yang kamu ubah?
- **Pertanyaan varian:** Topiknya `cleanup.policy=compact`, jadi event lama tidak pernah terbuang. Tim ingin menyimpan
  baris dedup selamanya. Apa pertimbangannya dan apa alternatifnya?
- **Kriteria tuntas:** (a) Lebih dari 3 + 4 = 7 hari ditambah margin, misalnya 10 hari. 2000 x 86400 x 10 kurang lebih
  1,7 miliar baris. (b) `DELETE` per batch (mis. 10.000 baris, diulang sampai 0) dengan indeks `processed_at`, dijalankan
  berkala dari scheduler supaya tidak pernah menumpuk. Untuk tabel sebesar itu, partisi per hari dan `DROP` partisi tua.
  Varian: topik compact bisa dibaca ulang selamanya, jadi baris dedup tidak boleh dihapus tanpa risiko, dan tabel
  tumbuh tanpa batas. Pertimbangkan kunci bisnis dengan efek yang idempotent alami (K6) atau arsip, bukan tabel dedup
  tanpa batas.
- **Jawaban keliru yang lazim:** "Simpan semuanya selamanya, storage murah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Consumer `unique` memproses 5 order. Kamu me-reset offset group ke awal dan
  menjalankannya lagi, lalu menghapus semua baris dedup dan mengulang. Berapa `fulfillment` di tiap tahap?
- **Perintah:**
  ```
  cd ~/labs/spring/7-05
  buat lab-k5 1; nyala > /dev/null; kosong; kirim lab-k5 5; mati
  kc kafka-configs.sh --bootstrap-server kafka:9092 --describe --entity-type topics --entity-name lab-k5 --all | grep ' retention.ms'
  jalan() { nyala --lab.konsumen=true --lab.topik=lab-k5 --lab.group=g-k5 --lab.dedup=unique > /dev/null; sleep 8; mati; }
  ulang() { kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group g-k5 --topic lab-k5 --reset-offsets --to-earliest --execute | tail -1; }
  jalan; hasil
  ulang; jalan; hasil; grep -c 'DEDUP duplikat' app.log
  pe -c "DELETE FROM processed_event"; ulang; jalan; hasil
  pe -c "INSERT INTO processed_event (consumer_group, event_id, processed_at) SELECT 'g-uji', gen_random_uuid(), now() - make_interval(days => n) FROM generate_series(1, 12) n"
  pe -c "SELECT count(*) FILTER (WHERE processed_at < now() - interval '7 days') AS tua, count(*) AS semua FROM processed_event WHERE consumer_group = 'g-uji'"
  pe -c "WITH tua AS (SELECT ctid FROM processed_event WHERE consumer_group = 'g-uji' AND processed_at < now() - interval '7 days' LIMIT 3) DELETE FROM processed_event WHERE ctid IN (SELECT ctid FROM tua)"
  ```
- **Hasil diharapkan:** `retention.ms` kurang lebih `604800000` (7 hari). Tahap 1: `fulfillment=5 dedup=5`. Sesudah reset:
  `fulfillment=5`, `grep -c` memberi `5`. Sesudah dedup dihapus dan reset: `fulfillment=10 order_unik=5 total_amount=130000`.
  Baris sintetis: `tua=6 semua=12`, dan batch pertama mencetak `DELETE 3`. Ulangi batch yang sama: `DELETE 3`, lalu `DELETE 0`.
- **Gerbang 2:** Kalau mentee memprediksi `fulfillment=5` di tahap terakhir: minta ia menunjuk di tabel mana
  Kafka menyimpan "sudah diproses" untuk group ini, dan apa yang tersisa setelah `DELETE`.
