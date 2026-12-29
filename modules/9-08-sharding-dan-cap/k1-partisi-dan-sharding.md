# K1. Partisi tabel dan sharding [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** satu buku catatan tebal lambat dibolak-balik.
- **Inti:** *partisi tabel* memecah satu tabel menjadi beberapa bagian di **satu**
  server. *Sharding* memecah data ke **beberapa** server.
- **Istilah:** *partisi*, *partition key* (kolom penentu bagian), *pruning*
  (server melewati bagian yang tidak perlu), *shard*, *scale up* dan *scale out*.
- **Analogi:** map per bulan dalam satu lemari dibanding lemari di gedung lain.
  Analogi berhenti di sini: server bisa gagal sendiri-sendiri dan jaringan lambat.
- **Mekanisme:**
  1. Tabel induk dideklarasikan `PARTITION BY RANGE (bulan)`.
  2. Tiap baris masuk ke partisi yang rentangnya cocok.
  3. Query yang menyaring partition key hanya membaca partisi terkait.
  4. Sharding memindahkan bagian ke server lain; aplikasi harus tahu alamatnya.
- **Salah kaprah umum:** "Partisi sama dengan sharding." "Partisi selalu
  mempercepat semua query." (Query tanpa partition key membaca semua partisi.)
- **Rangkuman:** partisi di satu server; sharding di banyak server; sharding
  adalah langkah terakhir sesudah index, partisi, cache, dan replica.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sekolah menyimpan absensi lima tahun di satu server. Hampir semua query hanya membaca bulan berjalan, dan server masih longgar dalam hal CPU serta disk. Pilih partisi tabel atau sharding, dan mengapa?
- **Pertanyaan varian:** Kapan jawaban Anda berubah menjadi sharding?
- **Kriteria tuntas:** Partisi per bulan: query bulan berjalan hanya membaca satu bagian, dan satu server masih cukup, sehingga biaya sharding tidak perlu. Varian: saat tulisan atau ukuran data melampaui kemampuan satu server.
- **Jawaban keliru yang lazim:** "Sharding, karena datanya banyak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila tabel dibagi per bulan, berapa bagian yang dibaca query untuk satu tanggal di Februari?
- **Perintah:**
  ```
  q0 -q -c "create table log_order (id int, bulan date) partition by range (bulan)" -c "create table log_order_jan partition of log_order for values from ('2026-01-01') to ('2026-02-01')" -c "create table log_order_feb partition of log_order for values from ('2026-02-01') to ('2026-03-01')"
  q0 -q -c "insert into log_order select i, date '2026-01-01' + (i % 59) from generate_series(1,1000) i"
  q0 -c "select tableoid::regclass as partisi, count(*) from log_order group by 1 order by 1"
  q0 -c "explain (costs off) select count(*) from log_order where bulan = '2026-02-10'"
  q0 -c "explain (costs off) select count(*) from log_order where id = 7"
  ```
- **Hasil diharapkan:** `log_order_jan` 526 baris dan `log_order_feb` 474 baris. Rencana pertama hanya menyebut `log_order_feb`; rencana kedua membaca kedua partisi.
- **Gerbang 2:** `tableoid` menunjukkan bahwa tabel induk hanya pintu; datanya ada di partisi.
