# Break-it

Hanya di lab (`~/labs/spring/7-09`, Kafka `~/labs/kafka`, PostgreSQL `~/labs/db`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil (`uji.sh` sepuluh `ok`), dan `A`, `kc`, `pm`, dan
fungsi dari Persiapan terdefinisi. Jangan beri tahu mentee isi sabotase sebelum ia mendiagnosis. Tiap skenario berjalan
kurang lebih 40 detik.

## Skenario 1: "Semua order baru menggantung di PENDING"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** satu baris outbox bertopik tidak valid disisipkan di depan antrean (migrasi data semalam yang salah).
  ```
  cd ~/labs/spring/7-09
  ulang; nyala > /dev/null; mati
  pm -c "INSERT INTO outbox (aggregate_id, topic, event_type, payload) VALUES ('o-x', 'lab saga!', 'OrderCreated', 'bukan json')"
  nyala --lab.poller=true --lab.saga=true > /dev/null
  api "/pesan?id=bo-1&pelanggan=c-1" -X POST; api "/pesan?id=bo-2&pelanggan=c-1" -X POST
  sleep 10
  api /ringkas; echo "bo-1: $(api /order/bo-1)"; echo "ERROR di log: $(grep -c ' ERROR ' app.log)"
  mati
  ```
  Beri tahu mentee: "Sejak tadi pagi semua order baru tidak pernah dibayar. Checkout menjawab 201, aplikasi sehat,
  Kafka sehat, dan tidak ada yang berubah di kode. Satu-satunya perubahan: migrasi data semalam."
- **Gejala:** `orders=2 outbox=3 belum_terkirim=3 processed=0`, `bo-1: PENDING`, dan kurang lebih 40 baris `ERROR` di `app.log` dalam
  10 detik (angkanya berubah). Tidak ada event baru di topik mana pun.
- **Petunjuk 1 (penuntun):** Baris outbox mana yang paling tua dan belum terkirim, dan apa yang berbeda dari baris lain?
- **Petunjuk 2 (arah):** Cari `InvalidTopicException` di `app.log` dan bandingkan nama topik baris terdepan dengan nama
  topik yang valid. Apa yang terjadi pada transaksi poller tiap kali `send` gagal untuk baris pertama?
- **Akar masalah:** Baris racun (poison row) ada di depan `ORDER BY id`. `send` untuk baris itu selalu gagal, melempar exception,
  dan transaksi poller rollback termasuk tanda baris lain. Poller mengulang baris yang sama tiap putaran dan tidak pernah
  sampai ke baris di belakangnya: satu baris buruk menghentikan seluruh outbox (head-of-line blocking). Tidak ada
  yang rusak di Kafka atau checkout, jadi tidak ada alarm biasa yang bunyi.
- **Perbaikan benar:** tangani kegagalan per baris: tangkap exception di tiap baris, catat jumlah percobaan dan alasan di
  kolom baru, pindahkan baris yang gagal berulang ke tabel dead-letter atau tandai `gagal`, lalu lanjut ke baris berikutnya.
  Pasang alarm untuk umur baris tertua yang belum terkirim dan jumlah baris belum terkirim. Pembersihan darurat di lab:
  `pm -c "UPDATE outbox SET sent_at = now() WHERE aggregate_id = 'o-x'"` (di produksi, simpan dulu barisnya). **Bukan perbaikan:**
  me-restart aplikasi, menambah instance, menaikkan `lab.poller-batch`, atau menghapus topik. Bukti: sesudah baris racun
  disingkirkan, `orders=2 outbox=7 belum_terkirim=0` dan `bo-1: CONFIRMED` dalam kurang lebih 6 detik.
- **Pemulihan lab:**
  ```
  mati; rm -f app.log; ulang
  ```
- **Pertanyaan pencegahan:** "Metrik apa yang menangkap ini lebih awal (umur baris outbox tertua yang belum terkirim, jumlah
  `ERROR` per menit dari poller), dan di mana kamu memutuskan berapa kali satu baris boleh gagal sebelum dipindahkan?"

## Skenario 2: "Pembayaran tercatat dua kali"
- **Prasyarat:** tugas mandiri lolos review hasil.
- **Sabotase (perintah):** seseorang mematikan pemeriksaan `processed_event` "supaya consumer lebih cepat", dan poller kebetulan
  gagal menandai sekali saat deploy. Lab mereproduksinya lewat `--lab.dedup=false` dan `--lab.gagal-tandai=1`.
  ```
  cd ~/labs/spring/7-09
  ulang
  nyala --lab.poller=true --lab.saga=true --lab.dedup=false --lab.gagal-tandai=1 > /dev/null
  api "/pesan?id=bo-3&pelanggan=c-1" -X POST; sleep 9
  echo "order: $(api /order/bo-3)"; pm -c "SELECT order_id, status FROM pembayaran" -c "SELECT count(*) FROM processed_event"
  echo "event di topik order: $(jumlah lab-saga-order)"
  mati
  ```
  Beri tahu mentee: "Finance menemukan satu order ditagih dua kali. Order statusnya normal, tidak ada error. Tadi malam ada
  restart saat deploy."
- **Gejala:** `order: CONFIRMED`, dua baris `bo-3|PAID`, `processed_event` `0`, dan `event di topik order: 2`.
- **Petunjuk 1 (penuntun):** Berapa event `OrderCreated` untuk `bo-3` di topik, dan apa yang sama di antara keduanya?
- **Petunjuk 2 (arah):**
  `kc kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic lab-saga-order --from-beginning --max-messages 2 --timeout-ms 5000 2>/dev/null | grep -o '"eventId":"[^"]*"'`
  lalu baca `SagaService.baru` dan tabel `processed_event`. Kenapa tabel itu kosong?
- **Akar masalah:** Poller outbox at-least-once: transaksi gagal sesudah `send` dan sebelum tanda tersimpan, jadi baris terbit
  lagi dengan `eventId` yang sama. Pemeriksaan `processed_event` adalah satu-satunya yang membuang salinan itu. Tanpanya
  consumer menjalankan efek dua kali. Outbox tidak pernah menjanjikan sekali saja.
- **Perbaikan benar:** nyalakan lagi pemeriksaan `processed_event` dalam transaksi yang sama dengan efek (7-05), dan bersihkan
  baris pembayaran ganda secara terukur (bukan `DELETE` buta). Pertimbangkan kunci unik pada efek yang alami unik
  (`pembayaran.order_id`) sebagai lapisan kedua. **Bukan perbaikan:** menghapus retry poller (itu membawa kembali event
  hilang), menaikkan `acks`, atau mengandalkan idempotent producer (ganda berasal dari poller, bukan dari retry producer).
  Bukti: ulangi tanpa `--lab.dedup=false`, hasilnya satu baris `bo-3|PAID`.
- **Pemulihan lab:**
  ```
  mati; rm -f app.log; ulang
  nyala > /dev/null; mati; sh $A/uji.sh | grep -c '^ok'
  ```
  Harus mencetak `10`.
- **Pertanyaan pencegahan:** "Bagaimana kamu mendeteksi ini sebelum finance (hitung efek per `eventId`, uji yang sengaja
  mengirim event dua kali), dan lapisan apa yang kamu pasang selain `processed_event`?"
