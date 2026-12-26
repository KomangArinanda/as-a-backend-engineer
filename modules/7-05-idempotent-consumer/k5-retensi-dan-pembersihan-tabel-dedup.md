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
- **Salah kaprah umum:** (1) "Dedup cukup 1 jam, duplikat datang cepat." Crash dan restart cepat, tetapi redrive dan
  reset offset datang lama sesudahnya. (2) "`TRUNCATE` tiap malam supaya tabel kecil." Replay berikutnya melipatgandakan
  efek. (3) "Retensi dedup boleh lebih pendek dari retensi topik." Event yang masih bisa dibaca bisa diproses ulang.
  (4) "Hapus satu `DELETE` raksasa." Transaksi panjang, lock, dan bloat. (5) "Tabel dedup tidak butuh indeks pada waktu."
- **Pendalaman:** [S] Ukuran: 1000 event per detik menjadi sekitar 86 juta baris per hari, jadi hitung sebelum memilih
  14 hari. [B] `pg_partman` untuk partisi otomatis. Kalau topiknya `compact`, retensi dedup bisa tak terbatas:
  pertimbangkan kunci bisnis sebagai gantinya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik `order-events` menyimpan 7 hari. Tim menghapus baris dedup yang lebih tua dari 24 jam "karena
  duplikat datang dalam hitungan detik". Dua minggu kemudian operator me-reset offset untuk memperbaiki bug laporan
  dan pelanggan ditagih ulang. Apa yang salah, dan berapa retensi dedup yang kamu pilih?
- **Pertanyaan varian:** Tabel dedup 800 juta baris dan `DELETE` malam hari menahan database selama dua jam. Apa
  yang kamu ubah?
- **Kriteria tuntas:** Event 2 hari masih ada di topik, dedupnya sudah dihapus, jadi diproses lagi. Retensi dedup
  harus lebih dari retensi topik ditambah masa redrive dan replay yang mungkin, di sini minimal 7 hari ditambah margin,
  atau reset offset hanya boleh dilakukan dengan prosedur yang menyertakan dedup. Varian: hapus per batch dengan
  indeks `processed_at`, atau partisi tabel per hari dan `DROP` partisi tua.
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
