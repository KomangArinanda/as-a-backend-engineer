# K6. Kapan idempotensi alami cukup [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Tabel dedup bukan satu-satunya cara. Kalau efeknya sendiri tidak berubah ketika diulang, dedup tidak
  perlu. Efek **absolut** idempotent: `UPSERT` status `DITERIMA` untuk order tertentu, `DELETE` baris tertentu, `SET`
  nilai tetap. Efek **relatif** tidak: `saldo = saldo + x`, `INSERT` baris baru tanpa kunci alami, kirim email,
  tagih kartu. Pilih idempotensi alami kalau efeknya absolut dan terikat satu kunci alami. Pilih tabel dedup kalau
  tidak.
- **Mekanisme:** Syaratnya tiga. (1) Efek ditentukan oleh isi event, bukan oleh keadaan sebelumnya. (2) Ada kunci
  alami (`order_id`) yang dipakai `ON CONFLICT (order_id) DO UPDATE`. (3) Event yang datang terlambat tidak
  menimpa keadaan yang lebih baru. Syarat ketiga gagal diam-diam: status `DIBAYAR` bisa kembali ke `DITERIMA`
  kalau event lama diputar ulang. Perbaikannya predikat versi (`WHERE status_pesanan.versi < EXCLUDED.versi`) atau
  tabel status yang hanya boleh maju. Untuk efek eksternal yang tidak bisa dibatalkan (gateway pembayaran), transaksi
  database tidak membantu: kirim `Idempotency-Key` berisi `eventId` dan biarkan gateway yang menolak duplikat.
  Alternatif ketiga: `INSERT` efek dengan `UNIQUE (order_id)` dan `ON CONFLICT DO NOTHING`, yang menjadikan dedup
  bagian dari tabel efek sendiri tanpa tabel tambahan.
- **Analogi:** Menyalakan lampu dengan saklar "hidup" versus saklar tekan. Menekan "hidup" sepuluh kali sama dengan
  sekali. Menekan saklar tekan sepuluh kali menghasilkan kondisi berbeda. Analogi ini berhenti di satu titik: saklar
  "hidup" tidak bisa tahu bahwa seseorang sudah mematikannya lagi di antara dua tekanan.
- **Contoh konkret:** 20 order, mati paksa pada order ke-7, mode `alami`: `status_pesanan` berisi 20 baris `DITERIMA`
  dan `fulfillment` kosong karena mode ini tidak menulisnya. Lalu satu order diubah ke `DIBAYAR` secara manual, event
  diputar ulang, dan order itu kembali ke `DITERIMA`.
- **Studi kasus (halaman):** mode `alami`, 5 order di `lab-k6b`: `DITERIMA 5`. `UPDATE ... SET status='DIBAYAR'` untuk `o-00002`:
  `DIBAYAR 1`, `DITERIMA 4`. Reset offset dan jalan lagi: `DITERIMA 5` (status mundur, baris tetap 5, tanpa `ERROR`).
  Perbaikan dengan predikat urutan (`array_position` pada urutan DITERIMA, DIBAYAR, DIKIRIM): event `DITERIMA` untuk order yang
  `DIBAYAR` mencetak `INSERT 0 0` dan status tetap, event `DIKIRIM` mencetak `INSERT 0 1`. Kolom versi belum ada di
  `status_pesanan`. `crash.sh` dengan `alami`: `ganda=1`, `fulfillment=0`, `DITERIMA | 20`.
- **Salah kaprah umum:** (1) "`UPSERT` selalu idempotent." Hanya kalau isinya tidak bergantung pada urutan.
  (2) "`UPDATE ... SET jumlah = jumlah + 1` aman karena atomik." Atomik bukan idempotent. (3) "Idempotensi alami
  membuat dedup tidak pernah perlu." Efek campuran (hitung dan kirim) tetap butuh dedup. (4) "Email dobel tidak
  apa-apa." Ya untuk newsletter, tidak untuk tagihan.
- **Pendalaman:** [S] Pilih per efek, bukan per layanan: satu event boleh punya satu efek alami dan satu efek yang
  butuh dedup. [B] Versi event (`version` di amplop, 7-03) dan `occurredAt` sebagai predikat urutan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Consumer `inventaris` menjalankan `UPDATE stok SET jumlah = jumlah - :qty` per event `OrderCreated`.
  Tim menyarankan `UPSERT` supaya idempotent. Apakah itu menyelesaikan masalah, dan apa yang kamu sarankan?
- **Pertanyaan varian:** Consumer menulis efek dengan `INSERT INTO fulfillment ... ` pada tabel yang `UNIQUE (order_id)`
  (`ON CONFLICT DO NOTHING`), lalu di method yang sama mengirim email konfirmasi. Apakah `UNIQUE` itu cukup untuk
  seluruh efek event ini, dan apa yang kamu tambahkan?
- **Kriteria tuntas:** Pengurangan stok itu relatif: `UPSERT` tidak mengubah sifatnya. Pakai tabel dedup dalam transaksi
  yang sama, atau simpan stok sebagai hasil penjumlahan dari baris event yang unik per `eventId`. Varian: `UNIQUE`
  (order_id) hanya melindungi baris di tabel itu. Email tidak ikut transaksi, jadi salinan event yang masuk lagi
  (mis. sesudah rollback di langkah lain) bisa mengirim email dua kali. Tambahkan tabel dedup di transaksi yang
  sama dan kirim email lewat outbox (7-09), atau beri kunci idempotensi ke penyedia email.
- **Jawaban keliru yang lazim:** "Pakai `UPSERT` untuk semua efek, jadi tidak perlu tabel dedup sama sekali."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Mode `alami` dengan mati paksa pada record ke-7: berapa baris `status_pesanan` dan
  `fulfillment`? Lalu satu order diubah ke `DIBAYAR`, offset direset, consumer dijalankan lagi: apa statusnya?
- **Perintah:**
  ```
  cd ~/labs/spring/7-05
  nyala > /dev/null; mati
  sh $A/crash.sh k6 --lab.dedup=alami
  pe -c "SELECT status, count(*) FROM status_pesanan GROUP BY 1"
  buat lab-k6b 1; nyala > /dev/null; kosong; kirim lab-k6b 5; mati
  jalan() { nyala --lab.konsumen=true --lab.topik=lab-k6b --lab.group=g-k6b --lab.dedup=alami > /dev/null; sleep 8; mati; }
  jalan
  pe -c "UPDATE status_pesanan SET status = 'DIBAYAR' WHERE order_id = 'o-00002'" -c "SELECT status, count(*) FROM status_pesanan GROUP BY 1 ORDER BY 1"
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group g-k6b --topic lab-k6b --reset-offsets --to-earliest --execute | tail -1
  jalan; pe -c "SELECT status, count(*) FROM status_pesanan GROUP BY 1 ORDER BY 1"
  ```
- **Hasil diharapkan:** `crash.sh`: `ganda=1`, `fulfillment=0`, dan `SELECT` memberi `DITERIMA | 20`. Sesudah `UPDATE`:
  `DIBAYAR 1` dan `DITERIMA 4`. Sesudah replay: `DITERIMA 5`: order yang sudah dibayar mundur.
- **Gerbang 2:** Kalau mentee puas dengan `DITERIMA | 20`: minta ia menjelaskan kenapa hasil replay tetap salah
  walau tidak ada baris ganda, dan syarat mana yang dilanggar.
