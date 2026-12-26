# K3. Poller outbox, tandai terkirim, dan at-least-once [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Poller adalah proses terjadwal yang membaca baris outbox yang belum terkirim, mem-publish ke Kafka, lalu
  menandainya terkirim. Karena publish ke Kafka dan menandai di database adalah dua langkah terpisah (dual-write
  lagi, tetapi sekarang aman), jendela kegagalan di antaranya menghasilkan event yang terbit lebih dari sekali.
  Jaminan outbox adalah **at-least-once di sisi publish**: tidak hilang, mungkin ganda. Consumer harus idempotent (7-05).
- **Mekanisme:** `OutboxPoller.kirimBatch` jalan tiap jeda tetap (`@Scheduled(fixedDelayString=...)`, bawaan 500 ms,
  `fixedDelay` menunggu eksekusi sebelumnya selesai). Dalam satu transaksi: `SELECT ... WHERE sent_at IS NULL ORDER BY id
  LIMIT n FOR UPDATE SKIP LOCKED` (K4), untuk tiap baris `kafka.send(...).join()` (menunggu ack broker), lalu `UPDATE
  outbox SET sent_at = now()`. Urutan yang penting: **kirim dulu, tandai sesudahnya**. Kalau dibalik (tandai lalu kirim),
  crash di antaranya menghilangkan event. Kalau proses mati atau commit gagal sesudah `send` sukses dan sebelum
  tanda tersimpan, baris tetap `NULL` dan putaran berikutnya mengirim lagi: event ganda dengan `eventId` yang sama.
  Karena itu `eventId` dibuat saat menulis outbox (K2): consumer mengenali salinan lewat `processed_event` (7-05).
  Poller memegang koneksi database selama menunggu broker, jadi `limit` kecil dan `max.block.ms` yang wajar penting.
  Producer poller memakai `acks=all` dan idempotent (7-03). `--lab.gagal-tandai=N` mensimulasikan N kali gagal commit.
- **Analogi:** Kurir yang mengantar paket lalu mencoret daftar. Kalau ia pingsan sebelum mencoret, kurir pengganti
  mengantar paket yang sama lagi. Analogi ini berhenti di satu titik: penerima paket tidak bisa melihat "ini paket
  kedua", sedangkan consumer bisa lewat `eventId`.
- **Contoh konkret:** Sebelum `TODO(lab)` diisi, poller tidak pernah menandai: baris yang sama terbit tiap 500 ms
  tanpa henti. Sesudahnya terbit sekali. Dengan `--lab.gagal-tandai=1`, transaksi poller gagal sekali sesudah `send`:
  dua salinan di topik.
- **Salah kaprah umum:** (1) "Poller yang benar tidak pernah menggandakan." Selama kirim dan tanda tidak atomik,
  ganda mungkin. (2) "Hapus baris sesudah kirim lebih aman daripada menandai." Sama saja, dan menghilangkan jejak
  untuk audit. (3) "Cukup pakai idempotent producer." Itu menahan ganda dari retry satu sesi producer (7-03), bukan
  ganda dari poller yang mengirim ulang. (4) "Poller lebih lambat dari `send` langsung, jadi tidak layak." Latensi
  naik sebesar jeda poller, harga untuk kebenaran. Percepat dengan jeda lebih kecil atau CDC (di bawah).
- **Pendalaman:** [S] `@Scheduled` di aplikasi satu instance cukup untuk lab. Multi-instance butuh lock atau
  penjadwal terkoordinasi: ShedLock di 6-05 K5, atau `SKIP LOCKED` (K4). [B] Change data capture:
  Debezium membaca WAL database dan mem-publish baris outbox ke Kafka, tanpa poller. Tetap at-least-once.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Poller mengirim lima baris, lalu aplikasi mati sebelum menandai kelimanya. Apa yang terjadi
  saat aplikasi hidup lagi, dan apa yang harus benar di consumer?
- **Pertanyaan varian:** Tim mengganti penandaan dengan `DELETE FROM outbox WHERE id = :id` sesudah `send`, "supaya
  tabel tidak membengkak". Apa yang tetap sama, apa yang hilang, dan apa yang kamu pasang sebagai gantinya?
- **Kriteria tuntas:** Kelima baris masih `NULL`, terbit lagi seluruhnya: lima event ganda dengan `eventId` sama. Consumer
  harus membuang ganda lewat `processed_event` dalam transaksi yang sama dengan efek (7-05). Varian: ganda tetap mungkin
  (crash sebelum commit membatalkan `DELETE`), tabel tidak membengkak, tetapi jejak audit hilang (tidak bisa menghitung
  umur kirim atau memeriksa apa yang pernah terbit). Gantinya: tandai dulu `sent_at`, lalu hapus baris tua oleh
  pekerjaan retensi terpisah.
- **Jawaban keliru yang lazim:** "Pakai `acks=all` supaya tidak ganda."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Poller sudah jalan tetapi baris tidak pernah ditandai. Berapa event di topik
  setelah 3 detik? Lalu dengan penandaan, dan dengan `--lab.gagal-tandai=1`?
- **Perintah:**
  ```
  cd ~/labs/spring/7-09
  ulang; nyala; api "/pesan?id=p-1" -X POST
  nyala --lab.poller=true; sleep 3
  echo "event di topik: $(jumlah lab-saga-order)"; pm -c "SELECT id, sent_at FROM outbox"
  mati
  sed -i.bak 's|// TODO(lab): tandai baris ini.*|jdbc.sql("UPDATE outbox SET sent_at = now() WHERE id = :id").param("id", b.id()).update();|' $S/OutboxPoller.java
  ulang; nyala; api "/pesan?id=p-2" -X POST
  nyala --lab.poller=true; sleep 3
  echo "event di topik: $(jumlah lab-saga-order)"; pm -c "SELECT id, sent_at IS NOT NULL AS terkirim FROM outbox"
  ulang; nyala; api "/pesan?id=p-3" -X POST
  nyala --lab.poller=true --lab.gagal-tandai=1; sleep 4
  echo "event di topik: $(jumlah lab-saga-order)"; grep -c 'gagal menandai' app.log
  pm -c "SELECT id, sent_at IS NOT NULL AS terkirim FROM outbox"
  mati
  ```
- **Hasil diharapkan:** Tanpa penandaan: kurang lebih 9 event di topik (naik tiap 500 ms selama poller hidup, jadi angkamu bisa berbeda), `sent_at`
  kosong. Dengan penandaan: `1` event, `1|t`. Dengan satu kegagalan menandai: `2` event, `gagal menandai` muncul
  sekali di `app.log` (baris `ERROR` dengan stack trace dari `@Scheduled`; poller tetap hidup), lalu `1|t`.
- **Fakta tambahan (diverifikasi, slot uji):** Tanpa penandaan, tiga detik poller menerbitkan 8 salinan (kurang lebih). Urutan
  terbalik (tandai di transaksi sendiri, `send` sesudahnya) dengan broker mati 8 detik dan `max.block.ms=3000`: `send`
  gagal `TimeoutException: Topic ... not present in metadata after 3000 ms`, baris sudah `sent_at`, dan sesudah broker
  hidup lagi topik tetap 0 event. Urutan benar pada keadaan yang sama: baris menunggu, topik berisi 1 event sesudah broker
  hidup lagi.
- **Gerbang 2:** Kalau mentee memprediksi `1` di percobaan ketiga: minta ia menunjuk di `kirimBatch` baris yang
  sudah berhasil sebelum exception, dan menjelaskan kenapa rollback tidak menarik pesan dari Kafka.
