# Petunjuk berjenjang 7-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Mentee tidak membukanya sebelum selesai; mentor membuka satu tingkat
saja, hanya setelah mentee mencoba sendiri dan macet.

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
