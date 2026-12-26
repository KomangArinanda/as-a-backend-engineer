# K2. ExponentialBackOff dan klasifikasi exception [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Dua keputusan menentukan harga retry: **berapa lama** menunggu antar percobaan (`BackOff`) dan **apakah**
  layak mencoba lagi (klasifikasi exception). `ExponentialBackOff(1000, 2.0)` menunggu 1, 2, 4 detik dan seterusnya.
  Kegagalan sementara (database sibuk, layanan lain timeout) layak diulang. Kegagalan permanen (data salah, field
  hilang, `ClassCastException`) tidak: mengulanginya menahan partisi tanpa harapan berhasil. Handler menyerahkan
  yang tidak layak langsung ke recoverer, tanpa menunggu.
- **Mekanisme:** `new ExponentialBackOff(awal, faktor)` dengan `setMaxElapsedTime(7000)` menghasilkan jeda 1000, 2000,
  4000 ms lalu berhenti: empat percobaan (satu awal, tiga ulang), terukur di lab pada detik 0, 1, 3, dan 7. **Tanpa
  `setMaxElapsedTime` batasnya tidak ada** (`Long.MAX_VALUE`, bawaan 2000 ms, faktor 1,5, jeda maksimum 30 detik):
  record yang buruk diulang selamanya tiap 30 detik dan partisi tidak pernah maju. `setMaxAttempts(3)` memberi deret
  yang sama dan lebih jelas dibaca. Klasifikasi: `DefaultErrorHandler` punya daftar **not-retryable** bawaan:
  `DeserializationException`, `MessageConversionException`, `MethodArgumentResolutionException`,
  `NoSuchMethodException`, dan `ClassCastException`. Exception lain (`IllegalStateException`, `SQLException`)
  dianggap retryable. Tambahkan yang punyamu dengan `handler.addNotRetryableExceptions(DataTidakValidException.class)`.
  Exception dari listener dibungkus `ListenerExecutionFailedException`, dan handler memeriksa `cause`-nya. Satu jeda
  harus lebih kecil dari `max.poll.interval.ms`: saat tidur di backoff consumer tidak memanggil `poll()`. Di lab,
  jeda 8 detik dengan `max.poll.interval.ms=6000` memunculkan `consumer poll timeout has expired` dan rebalance.
- **Fakta tambahan (studi kasus halaman):** Terukur: `max.poll.interval.ms=6000`, backoff awal 8000 dan total 20000: empat
  `poll timeout has expired` dalam 40 detik, `partitions lost` lalu `revoked`, `MASUK` untuk event gagal tiga kali (0, 8, 24
  detik), lalu `exhausted`, `fulfillment=7`. Dengan 1000 dan 7000 pada batas poll yang sama: nol timeout, `MASUK` pada 0, 1,
  3, 7 detik, `telat` kurang lebih 7800 ms. `DataTidakValidException` not-retryable: satu `MASUK`, `telat` 266 ms.
- **Analogi:** Menelepon pelanggan yang tidak mengangkat: jeda antar telepon makin panjang supaya tidak mengganggu,
  tetapi nomor yang salah tidak perlu ditelepon ulang. Analogi ini berhenti di satu titik: pelanggan tidak ikut
  menunggu di loket, sedangkan record lain menunggu selama jeda.
- **Contoh konkret:** `o-00003` dengan `IllegalStateException`: `MASUK` empat kali (kurang lebih 0, 1, 3, 7 detik),
  record sehat di belakangnya tertunda kurang lebih tujuh sampai delapan detik. Dengan `DataTidakValidException` yang
  didaftarkan not-retryable: `MASUK` satu kali dan record sehat tertunda hanya sebesar waktu proses.
- **Salah kaprah umum:** (1) "Semua exception layak diulang." Poison pill tidak akan sembuh sendiri. (2) "Backoff
  yang panjang lebih aman." Tiap jeda dibayar record sehat, dan jeda lebih dari `max.poll.interval.ms` mengeluarkan
  consumer dari group. (3) "`ExponentialBackOff` tanpa batas itu aman karena eksponensial." Tanpa batas ia mengulang
  selamanya. (4) "Not-retryable berarti dibuang." Ia berarti langsung ke recoverer (K3), tidak ada percobaan ulang.
- **Pendalaman:** [S] `setClassifications(Map, boolean)` membalik logika: hanya daftar yang diulang. [B] Jitter pada
  backoff mencegah ribuan consumer mencoba ulang pada detik yang sama ke layanan yang baru pulih.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Consumer memanggil layanan stok. Saat layanan itu deploy (30 detik mati), tiga ratus record gagal
  `ConnectException`. Di hari lain satu event berisi `customerId` kosong dan gagal `DataTidakValidException`. Untuk
  tiap kasus, retryable atau tidak, dan backoff seperti apa yang kamu pilih?
- **Pertanyaan varian:** Backoff diset 1 detik dikali 2 tanpa batas waktu. Satu event gagal terus. Apa yang kamu lihat
  di `app.log` dan di lag setelah satu jam, dan apa satu baris yang memperbaikinya?
- **Kriteria tuntas:** `ConnectException` sementara: retryable, backoff yang cukup untuk melewati gangguan, dan
  sadar bahwa 30 detik mati membuat setiap record menunggu (K4 lebih cocok untuk gangguan panjang). `customerId`
  kosong permanen: not-retryable, langsung ke recoverer. Varian: `MASUK` berulang untuk `eventId` yang sama dengan
  jeda mentok 30 detik, lag tetap, tidak ada `exhausted`. Perbaikan: `setMaxElapsedTime` atau `setMaxAttempts`.
- **Jawaban keliru yang lazim:** "Naikkan jumlah percobaan sampai berhasil."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Backoff 1, 2, 4 detik. Berapa `MASUK` untuk `o-00003` dan berapa lama `o-00004`
  tertunda? Lalu dengan `DataTidakValidException` yang not-retryable?
- **Perintah:** Isi `KonfigurasiError.errorHandler` (mode `blocking`): `ExponentialBackOff` dengan nilai dari `lab.backoff-awal-ms`
  (1000), `lab.backoff-faktor` (2.0), `lab.backoff-total-ms` (7000, lewat `setMaxElapsedTime`), dan
  `addNotRetryableExceptions(DataTidakValidException.class)`. Belum ada DLQ.
  ```
  cd ~/labs/spring/7-06
  kosong; buat lab-k2 1; nyala > /dev/null; kirim lab-k2 8; mati
  nyala --lab.konsumen=true --lab.topik=lab-k2 --lab.group=g-k2 --lab.gagal-order=o-00003 --lab.retry=blocking > /dev/null
  sleep 14; grep 'MASUK.*924eb89c' app.log | cut -c12-23; telat o-00002 o-00004; mati
  kosong; nyala --lab.konsumen=true --lab.topik=lab-k2 --lab.group=g-k2b --lab.gagal-order=o-00003 --lab.gagal-jenis=permanen --lab.retry=blocking > /dev/null
  sleep 6; grep -c 'MASUK.*924eb89c' app.log; telat o-00002 o-00004; mati
  nyala --lab.konsumen=true --lab.topik=lab-k2 --lab.group=g-k2c --lab.gagal-order=o-00003 --lab.retry=blocking --lab.backoff-awal-ms=8000 --lab.backoff-total-ms=20000 --spring.kafka.consumer.properties.max.poll.interval.ms=6000 --spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000 > /dev/null
  sleep 20; grep -c 'poll timeout has expired' app.log; mati
  ```
- **Hasil diharapkan:** Empat cap waktu `MASUK` berjarak kurang lebih 1, 2, dan 4 detik. `telat` kurang lebih `7500` sampai `8500`. Run kedua:
  `1` dan `telat` puluhan sampai ratusan ms. Run ketiga: `1` atau lebih (`poll timeout has expired`).
- **Gerbang 2:** Kalau empat cap waktu muncul padahal jenisnya `permanen`: mentee lupa `addNotRetryableExceptions`, atau
  daftarnya memakai kelas yang salah (periksa nama paket). Kalau `MASUK` lebih dari empat: `setMaxElapsedTime` belum
  dipanggil, jadi backoff tak terbatas.
