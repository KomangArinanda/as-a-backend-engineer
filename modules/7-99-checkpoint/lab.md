# Tugas mandiri

Gerbang 4. Kamu mengerjakan sendiri. Mentor tidak menyebut masalahnya; ia hanya menjawab permintaan petunjuk lewat tangga di
bagian paling bawah. Folder kerja: `~/labs/spring/7-99` (persiapan di `index.md`; kalau belum, jalankan `siapkan.sh`).
**Jangan membuka `aset/awal/`, `aset/solusi/`, `aset/uji.sh`, dan `aset/breakit/`** di repo modul: itu kunci jawaban.
Kode di `~/labs/spring/7-99/src` boleh kamu baca dan ubah.

## Tiket INC-7099 (P1): checkout event-driven, Senin pagi

Layanan `checkout` menyimpan order ke tabel `orders`, menerbitkan `OrderCreated` ke topik `lab-cp-orders` (3 partisi), dan
consumer `g-cp` mengisi `fulfillment`. Topik dead letter bernama `lab-cp-orders.DLQ` (3 partisi, sudah dibuat), bukan `-dlt` bawaan Spring Kafka. Tabel lain: `outbox` dan `processed_event`. Pembayaran dan penagihan dianggap ada di
layanan lain. Tujuh laporan masuk dari tujuh tim:

1. **Finance:** beberapa order tercatat dua kali di `fulfillment` dan nominalnya terhitung ganda, sesudah SRE "mengulang
   pembacaan" topik dan sesudah dua kali restart. Tidak ada error.
2. **Support:** sejumlah order sebelum deploy Jumat tidak pernah dipenuhi. Order ada di database, pelanggan menunggu. Log
   bersih. Dashboard lag menunjukkan semua partisi `0`.
3. **Penagihan:** consumer penagihan menerima `OrderCreated` untuk order yang tidak ada di database. Terjadi saat database
   lambat dan commit dibatalkan.
4. **SRE:** satu partisi `lab-cp-orders` tidak maju sejak pagi, partisi lain normal. Tidak ada baris `ERROR` di log dan
   restart tidak membantu.
5. **Analitik:** event `OrderUpdated` untuk satu order tiba tidak berurutan, jadi status order di dashboard kadang mundur.
6. **Audit:** sesudah failover broker minggu lalu tidak jelas apakah ada event yang hilang. Producer dikonfigurasi apa, dan
   apa artinya untuk event yang sedang dikirim saat leader berganti?
7. **SRE:** tidak ada yang tahu lag consumer sampai pelanggan membuka tiket. Tidak ada metrik atau alert.

## Alat bantu aplikasi (bukan kode produksi)
| Perintah | Fungsi |
|---|---|
| `api "/pesan?id=X" -X POST` | satu order normal. `&gagal=true`: exception sesudah event dikirim atau ditulis, sebelum commit. `&crash=true`: JVM mati paksa sesudah commit |
| `api "/urut?topik=lab-cp-urut&agregat=3&per=5" -X POST` | 15 event `OrderUpdated` (3 order, `seq` 1 sampai 5, bergantian) ke topik `lab-cp-urut` |
| `api "/kirim-ganda?topik=lab-cp-orders&id=g-1&salinan=2" -X POST` | satu event dengan `eventId` sama dikirim dua kali, ke partisi berbeda |
| `api "/kirim-racun?topik=lab-cp-orders&sehat=3" -X POST` | satu `OrderCreated` bernilai `-1`, lalu tiga order sehat, semuanya di partisi 0 |
| `api /ringkas` | hitungan tabel: orders, outbox, fulfillment, dedup |
| `nyala --lab.mati-saat-proses=X --spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000` | consumer mati paksa tepat sebelum commit saat memproses order `X` (dua properti terakhir mempercepat pulihnya group) |
| `ulang` | kosongkan tabel, hapus topik `lab-cp-*` dan group `g-cp`, buat ulang |

## Aturan main
- Satu laporan satu diagnosis. **Sebelum mengubah kode**, tulis di `DIAGNOSA.md` untuk laporan itu: klasifikasi kerugian,
  hipotesis, dan **bukti** (perintah dan keluaran asli) dari sistem yang berjalan.
- **Prioritas:** kamu tidak wajib memperbaiki semuanya. Aturannya: perbaiki yang **menghilangkan data, menggandakan efek,
  atau menyumbat consumer**. Yang salah urut, konfigurasi producer, atau buta boleh ditunda, tetapi harus didiagnosis dengan
  bukti dan masuk daftar utang di ADR dengan alasan dan tenggat. Penilai memeriksa kedua hal itu.
- Urutan per bug: bukti sebelum, perbaiki akar, bukti sesudah (angka yang sama diukur ulang). Setelah mengubah kode,
  `nyala` mengompilasi ulang. Satu bug, satu perubahan.
- **Bukan perbaikan:** mematikan `ErrorHandlingDeserializer`, menghapus `UNIQUE` atau validasi `DataTidakValidException`,
  melewati record racun lewat `--reset-offsets` sebagai solusi, menaikkan timeout atau `Thread.sleep`, mengganti dedup
  dengan Redis, mengubah alat bantu di `PesanController` atau skema `fulfillment`. Perbaikan menghapus akar, bukan gejala.
- Hanya `kafka-consumer-groups`, Kafka UI, log, `psql`, dan `curl` sebagai alat bukti. Tidak ada `Thread.sleep` baru.
- Pilih urutanmu sendiri. Mentor tidak mengatur urutan atau memberi nama bug.

## Hasil akhir
Di `~/labs/spring/7-99`:
- `DIAGNOSA.md`: tabel prioritas di atas, lalu tujuh bagian `## L1` sampai `## L7`, tiap bagian berisi klasifikasi,
  hipotesis, bukti sebelum, akar masalah (berkas dan baris), modul dan konsep, perbaikan atau alasan ditunda, bukti sesudah.
- Kode `checkout` yang diperbaiki.
- `PETA.md`: peta keputusan satu tabel, kolom `Gejala`, `Kelas`, `Hipotesis`, `Bukti pembeda`, `Modul dan konsep`. Isi
  tujuh gejala tiket **dan** minimal dua gejala lain dari modul Track 7 yang tidak ada di tiket.
- `ADR-007-kesiapan.md`: bagian `## Status`, `## Konteks`, `## Dijamin`, `## Tidak dijamin`, `## Batas at-least-once`,
  `## Rencana rollback dan replay`, `## Observabilitas`, `## Risiko dan utang`, `## Alternatif ditolak`, `## Konsekuensi`
  (isinya lihat `k2-adr-kesiapan.md`). Tiap baris `Dijamin` menyebut bukti yang bisa dijalankan.
- `sh $A/uji.sh` berakhir `UJI LOLOS`.

## Langkah (kerangka, bukan petunjuk)
1. **Siapkan dan kenali.** `. $A/bantu.sh`, `ulang`, `nyala`, buat tiga order normal, baca `ringkas`, `lag`, dan Kafka UI.
   Semuanya tampak sehat. Baca tiket dua kali.
2. **Triase.** Tulis tabel prioritas di `DIAGNOSA.md`: urutan kerja dan alasan kerugian, sebelum satu bukti pun.
3. **Diagnosis.** Untuk tiap laporan, reproduksi gejala dengan alat bantu, kumpulkan satu bukti pembeda, simpan keluarannya.
4. **Perbaiki.** Satu bug, satu perubahan, ukur ulang. Perbaikan satu bug bisa membuka gejala bug lain: itu normal, catat.
5. **Penilai.** `mati; sh $A/uji.sh` (kurang lebih tiga menit). Baca baris `GAGAL` dan `BELUM`.
6. **Peta dan ADR.** Tulis `PETA.md` dan `ADR-007-kesiapan.md` memakai bukti dari langkah 3 dan 4.
7. **Bersihkan.** `mati; ulang`, lalu `kc kafka-topics.sh --delete --topic 'lab-cp-.*' --bootstrap-server kafka:9092`.
   Tidak ada proses `CheckoutApplication` tersisa (`pgrep -f CheckoutApplication`).

## Tangga petunjuk (hanya untuk mentor)
Naik satu level hanya setelah mentee mencoba sendiri dan macet di laporan yang sama dua kali. **Level 1 dan 2 boleh;
level 3 atau 4 berarti gerbang 4 belum lulus untuk laporan itu** (catat di `progress.md`). Jangan menyebut nama bug.

| Laporan | Level 1 (pertanyaan penuntun) | Level 2 (arah) | Level 3 (hampir jawaban) |
|---|---|---|---|
| 1 ganda | "Dua record dengan `eventId` sama: apa di sisi consumer yang membedakan yang kedua dari yang pertama?" | "Tabel dedup ada dan `UNIQUE`. Apakah ada yang menulis ke sana? Lihat `dedup=` di `ringkas`." | "`DedupRepo` punya metode siap pakai. Siapa yang memanggilnya, dan di transaksi yang mana?" |
| 2 hilang | "Bandingkan tiga angka: order di database, offset di topik, baris `fulfillment`. Di mana selisihnya?" | "Matikan consumer paksa di tengah satu order. Apa yang sudah dilakukan listener pada offset itu sebelum prosesnya selesai?" | "Urutan dua baris di `PemrosesPesanan.terima`." |
| 3 bohong | "Kalau commit gagal, di mana event itu sudah berada? Siapa yang bisa menariknya?" | "Hitung order di tabel dan offset topik sesudah `gagal=true`. Siapa menulis lebih dulu, database atau Kafka?" | "Tabel `outbox` dan `OutboxPoller` sudah ada. Dari mana `OrderService` menerbitkan?" |
| 4 menyumbat | "Pantau `CURRENT-OFFSET` partisi itu lima menit. Record apa yang ada di sekitar offset itu?" | "Baca record dengan `kafka-console-consumer --partition --offset`. Apa yang dilakukan error handler padanya tiap detik, dan apa yang tidak?" | "`FixedBackOff` dengan `UNLIMITED_ATTEMPTS` dan tanpa recoverer. Lihat 7-06 K3." |
| 5 urutan | "Untuk satu order, di partisi mana tiap eventnya? Apa yang menentukan partisi?" | "Tampilkan key tiap record (`print.key=true`). Apa isinya, dan seharusnya apa?" | "Argumen kedua `kafka.send` di `PenerbitEvent`." |
| 6 producer | "Di mana kamu melihat konfigurasi yang benar-benar dipakai producer tanpa membuka kode?" | "Blok `ProducerConfig` di log, sesudah event pertama terkirim. Apa nilai `acks` dan idempotence, dan artinya saat leader berganti?" | "`spring.kafka.producer.*` di `application.properties`: dua baris." |
| 7 buta | "Dari mana aplikasi sendiri bisa mengekspos lag, selain CLI?" | "Buka `/actuator/metrics`. Metrik Kafka apa yang tampil, dan properti apa mengatur isinya?" | "`management.endpoints.web.exposure.include`." |
