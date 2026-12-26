# Tugas mandiri (Lab 6.3, 6.15, 6.19, dan kontrak event)

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/7-03` (dari Persiapan di `index.md`). Kafka lab dari 7-01 harus hidup. `A`, `kc`, `nyala`,
`mati`, `api`, `isi`, `baca` harus terdefinisi. Jangan buka `aset/solusi/`: itu acuan mentor. Jangan
mengubah `order-events`: semua latihan memakai topik berawalan `lab-`. Variasi konfigurasi producer
diberikan lewat argumen `nyala` (mis. `--spring.kafka.producer.acks=0`), bukan dengan mengedit
`application.properties`.

## Hasil akhir
Producer yang mengirim amplop v1, v2, dan v3 dengan `EventEnvelope.orderCreated`; konfigurasi
consumer di `application.properties` yang tahan poison pill dan hanya mempercayai paket sendiri;
tiga tabel bukti (delivery, benchmark, kontrak) di `HASIL.md`. Topik `lab-*` sudah dihapus,
`order-events` tetap 3 partisi dan kosong, dan `app.log` kecil.

## Aturan yang harus berlaku
| Hal | Aturan |
|---|---|
| Amplop | `eventId` stabil per order, `type` `OrderCreated`, `version` mengikuti parameter, `occurredAt` ISO |
| Versi 2 | menambah `currency` (`IDR`) di payload, `totalAmount` tetap angka |
| Versi 3 | `totalAmount` menjadi objek `{amount, currency}` (perubahan yang merusak, sengaja) |
| Producer akhir | `acks=all` dan idempotence aktif (bawaan, jangan diubah di berkas) |
| Consumer akhir | `ErrorHandlingDeserializer`, tipe default tetap, header tipe diabaikan, trusted packages hanya `lab.idp.checkout`, bukan `*` |

## Langkah
1. **Keadaan awal.** `nyala && sh $A/uji.sh`. Catat baris yang `GAGAL` dan kenapa (log
   `app.log` dan `uji-consumer.log` kalau ada).
2. **Lab 6.3, amplop.** Kirim 12 order ke `lab-order` (3 partisi). Dari `baca` buktikan: key `orderId`,
   satu order satu partisi, `eventId` sama saat kirim kedua kali (dua kali kirim memberi 24 record dan 12
   `eventId`), `occurredAt` dalam UTC. Lengkapi `EventEnvelope` untuk versi 2 dan 3 (ada `TODO(lab)`).
3. **Lab 6.15, delivery semantics.** Untuk tiap baris di bawah, jalankan dan isi tabel di
   `HASIL.md` (`## Delivery`): konfigurasi, `ok`, `gagal`, `di_broker` (`isi`), selisih, dan jenis
   semantics (at-most, at-least, exactly-once per partisi).
   - `acks=0`, `acks=1`, `acks=all` pada topik `max.message.bytes=200` (K1).
   - Broker mati 15 detik: konfigurasi bawaan, lalu `acks=all` dan `acks=0` dengan
     `max.block.ms=5000`, `delivery.timeout.ms=8000`, `request.timeout.ms=3000` (`broker-mati.sh`).
   - Idempotence `false` dan `true` dengan `request.timeout.ms=3` (K2).
   - `min.insync.replicas=2` pada node tunggal, dan satu kalimat kenapa ini tidak membuktikan apa-apa.
4. **Lab 6.19, benchmark.** Ulangi untuk `linger.ms` 0, 5, 50 dan `batch.size` 1024, 16384, 65536
   pada kecepatan kurang lebih 1000 event per detik (`jeda=1`) dan pada burst tanpa jeda
   (20.000 event). Tambah kompresi `none`, `lz4`, `zstd` dengan `padding=500`. Tabel di `## Benchmark`:
   konfigurasi, `records_per_request_avg`, p50, p95, `total_ms`. Ulangi tiap konfigurasi dua kali dan
   pakai run kedua. Pilih konfigurasi untuk checkout yang kurang lebih 20 event per detik dengan alasan.
5. **Consumer.** Tulis blok konfigurasi consumer (K5) di `application.properties` kalau belum.
   Kirim tiga event v1, satu teks `bukan-json{`, tiga event v2 ke `lab-pp` dan buktikan `perVersi={1=3,
   2=3}` dan satu baris `ERROR`. Coba mengganti trusted packages menjadi paket lain dan catat
   pesannya.
6. **Skema.** Kirim v1, v2, v3 masing-masing 3 event ke `lab-skema`. Catat v3: consumer gagal dan
   berapa lama kurang lebih sampai selesai. Tulis di `## Kontrak`: (a) field amplop dan fungsi tiap
   field, (b) aturan evolusi tim (maksimal enam butir), (c) urutan deploy dan langkah aman untuk mengubah
   `totalAmount` menjadi objek, termasuk apa yang terjadi pada event v3 yang sudah di topik.
7. **`HASIL.md`** (kata sendiri), tiga bagian: `## Delivery`, `## Benchmark`, `## Kontrak`. Tambahkan
   satu paragraf: sampai mana jaminan producer yang kamu bangun (satu kalimat tentang apa yang masih
   bisa ganda, satu kalimat tentang apa yang masih bisa hilang), dan apa yang diserahkan ke consumer.
8. **Bersihkan.**
   ```
   mati; rm -f app.log uji-consumer.log
   kc kafka-topics.sh --delete --topic '(latihan|lab)-.*' --bootstrap-server kafka:9092
   for g in g-pp g-percaya g-skema; do kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group $g; done
   sleep 5; kc kafka-topics.sh --list --bootstrap-server kafka:9092
   ```
   Hapus juga grup consumer lain yang kamu buat di lab ini. Penghapusan topik berjalan di latar belakang.
9. **Periksa.** `nyala && sh $A/uji.sh` harus mencetak tujuh baris `ok`.

## Petunjuk khusus modul
- `/kirim` gagal `UnsupportedOperationException` atau 500: "Baca `app.log`. Apa yang dikembalikan
  `EventEnvelope.orderCreated`, dan siapa yang memanggilnya?"
- `ClassCastException` saat kirim: "Siapa yang mengubah `EventEnvelope` menjadi byte, dan di mana
  serializer-nya diatur?"
- `ok` sama dengan jumlah kirim tetapi `di_broker` lebih kecil: "Setting mana yang membuat producer
  tidak menunggu jawaban? Di mana kamu bisa lihat nilainya?"
- `di_broker` lebih besar dari 1000 padahal `ok=1000`: "Kalau request kehabisan waktu tetapi broker
  sudah menulis, apa yang dilakukan producer?"
- `perVersi` kosong: "Pasang `--lab.consumer=true` dan cek `app.log`: apakah ada `not in the trusted
  packages` atau `Error deserializing`?"
- `uji.sh` gagal di consumer: "Cek `uji-consumer.log`. Properti consumer mana yang tidak terbaca dan
  apakah ia di `application.properties` (bukan argumen)?"
- Benchmark naik-turun: "Berapa run yang kamu ulang, dan apakah run pertama setelah `nyala` ikut
  dihitung?"
