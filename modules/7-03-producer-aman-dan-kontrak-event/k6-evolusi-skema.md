# K6. Evolusi skema: apa yang aman diubah dan bagaimana mengubahnya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Event disimpan di topik dan dibaca oleh consumer yang belum tentu di-deploy bersamaan
  dengan producer. Producer dan consumer berubah dengan jadwal sendiri, dan event lama tetap ada di
  topik. Jadi bentuk event harus bisa berubah tanpa menjatuhkan salah satu pihak. Aturannya:
  **menambah field aman** kalau consumer mengabaikan field yang tidak dikenal. **Menghapus field,
  mengganti nama, dan mengubah tipe tidak aman**: consumer lama gagal atau salah baca.
- **Mekanisme:** Producer menaruh `version` di envelope. Consumer membaca `version` dan `type` lebih
  dulu, lalu memetakan payload sesuai versi yang ia kenal. Di lab payload dibaca ke `Map` dulu, lalu
  `convertValue` ke kelas versi 1. Hasil uji pada versi referensi: field tambahan (`currency`)
  diabaikan, aman. Field yang hilang pada tipe primitif (`totalAmount` tidak ada) gagal dengan
  `Cannot map null into type long`. Tipe berubah menjadi objek gagal `Cannot deserialize value of
  type long from Object value`. Tipe berubah menjadi string `"30000"` **diterima diam-diam** karena
  Jackson mengonversi: aman hanya karena kebetulan, bukan kontrak. Aturan main: (1) tambah field
  opsional, naikkan `version`, jangan ubah arti field lama. (2) Consumer dideploy lebih dulu dari
  producer ("terima dulu, kirim kemudian"). (3) Perubahan yang merusak diperkenalkan sebagai `type`
  baru atau topik baru, dengan masa dual-publish. (4) Field yang dihapus lewat tahap deprecate: berhenti
  dipakai consumer, baru dihapus producer. Mengganti nama field (mis. `customerId` menjadi `buyerId`) **tidak gagal**: pada tipe
  referensi (`String`) field lama menjadi `null` tanpa error (diamati: `customer=null`, 0 baris `ERROR`). Satu hal lagi: record yang gagal dibaca consumer diulang
  (bawaan sembilan kali, tanpa jeda backoff) sebelum dilewati; tiap percobaan menunggu kurang lebih 500 ms, jadi kurang lebih lima detik per record di lab (penyebab: 7-06 K1). Satu versi
  rusak yang membanjir menahan seluruh partisi (7-06 memperbaikinya).
- **Analogi:** Formulir cetak yang ditambah kolom opsional baru: petugas lama tetap bisa
  memprosesnya dengan mengabaikan kolom baru. Kalau kolom "jumlah" diganti menjadi dua kolom,
  petugas lama tidak tahu harus mengisi apa. Analogi ini berhenti di satu titik: formulir lama sudah
  dicetak (event lama di topik), jadi aturan baru harus tetap bisa membaca yang lama.
- **Contoh konkret:** Hands-on menyuntik lima JSON ke satu topik lewat console producer: versi 1,
  versi 2 dengan `currency`, versi 3 dengan `totalAmount` berupa objek, versi 4 tanpa `totalAmount`,
  versi 5 dengan `totalAmount` string. Consumer versi-1 membaca versi 1, 2, dan 5, dan menolak 3 dan 4.
- **Salah kaprah umum:** (1) "Menambah field selalu aman." Aman bagi consumer yang mengabaikan field
  asing. Consumer yang ketat terhadap field tidak dikenal gagal. (2) "Ubah tipe dari angka ke string
  itu kecil." Ia lolos hari ini dan merusak aritmetika besok. (3) "Versi cukup di nama kelas." Versi
  adalah bagian data. (4) "Kita deploy producer dulu karena consumer belum siap." Urutan terbalik.
  (5) "Rename field itu aman kalau consumer tidak error." Tidak error bukan berarti benar: nilainya `null`.
  (6) "Event lama bisa diubah di topik." Topik append-only: event lama tetap bentuk lama, selama masih
  dalam retensi.
- **Pendalaman:** [S] Consumer yang baik mengisi nilai bawaan untuk field baru yang tidak ada di
  event lama. [B] Schema Registry memeriksa kompatibilitas (backward, forward, full) saat producer
  mendaftarkan skema. Tidak dipakai di Track ini.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim pembayaran mengubah `totalAmount` dari angka menjadi objek
  `{"amount":..,"currency":..}` dan deploy producer sore hari. Consumer stok mulai gagal, lag naik.
  Apa yang salah, dan bagaimana rencana yang aman?
- **Pertanyaan varian:** Tim lain menambahkan field `couponCode` dan semua consumer tetap hidup. Kenapa
  aman, dan kondisi apa yang bisa membuat tambahan itu tetap merusak?
- **Kriteria tuntas:** Perubahan tipe merusak: bukan sekadar field baru. Rencana: field atau `type`
  baru (mis. `totalMoney`), tahap dual-publish, consumer diperbarui lebih dulu, baru field lama
  dihentikan. Event lama tetap ada di topik. Varian: consumer mengabaikan field asing. Merusak kalau
  consumer ketat terhadap field tidak dikenal atau payload dipetakan ke skema tertutup.
- **Jawaban keliru yang lazim:** "Tinggal deploy semua layanan bersamaan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Lima event versi berbeda ada di satu topik: tambah `currency`,
  `totalAmount` objek, `totalAmount` tidak ada, `totalAmount` string. Mana yang dibaca consumer
  versi 1? Berapa lama kurang lebih sampai semuanya selesai?
- **Perintah:** (konfigurasi consumer dari K5 sudah ada di `application.properties`)
  ```
  cd ~/labs/spring/7-03
  kc kafka-topics.sh --create --topic latihan-skema --partitions 1 --replication-factor 1 --bootstrap-server kafka:9092
  E='"type":"OrderCreated","occurredAt":"2026-01-01T00:00:00Z"'
  printf '%s\n' \
   "o-1:{\"eventId\":\"e1\",$E,\"version\":1,\"payload\":{\"orderId\":\"o-1\",\"customerId\":\"c-1\",\"totalAmount\":10000}}" \
   "o-2:{\"eventId\":\"e2\",$E,\"version\":2,\"payload\":{\"orderId\":\"o-2\",\"customerId\":\"c-1\",\"totalAmount\":20000,\"currency\":\"IDR\"}}" \
   "o-3:{\"eventId\":\"e3\",$E,\"version\":4,\"payload\":{\"orderId\":\"o-3\",\"customerId\":\"c-1\"}}" \
   "o-4:{\"eventId\":\"e4\",$E,\"version\":3,\"payload\":{\"orderId\":\"o-4\",\"customerId\":\"c-1\",\"totalAmount\":{\"amount\":30000,\"currency\":\"IDR\"}}}" \
   "o-5:{\"eventId\":\"e5\",$E,\"version\":5,\"payload\":{\"orderId\":\"o-5\",\"customerId\":\"c-1\",\"totalAmount\":\"30000\"}}" \
   | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic latihan-skema --reader-property parse.key=true --reader-property key.separator=:
  nyala --lab.consumer=true --lab.topik=latihan-skema --lab.group=g-skema
  sleep 26; api /terima | head -1
  grep 'terima eventId' app.log | cut -c100-220
  grep 'exhausted for' app.log | cut -c1-30,100-230
  grep -E 'Caused by: tools' app.log | cut -c1-170; mati
  ```
- **Hasil diharapkan:** `perVersi={1=1, 2=1, 5=1}`. Tiga baris `terima` (`total=10000`, `20000`, `30000`).
  Dua baris `exhausted for latihan-skema-0@2` dan `@3` berjarak kurang lebih lima detik. Dua
  `Caused by`: `Cannot map null into type long` (field hilang) dan `Cannot deserialize value of type
  long from Object value`. Yang diterima (versi 5) lolos karena konversi otomatis, bukan karena kontrak.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menyusun urutan deploy aman untuk mengubah
  `totalAmount` menjadi objek, dan menyebut apa yang terjadi pada event versi 3 yang sudah ada di topik.
- **Studi kasus (halaman):** `PenerimaLab` uji mencatat `customerId` (kode uji di luar `aset/`). Producer mengganti
  `customerId` menjadi `buyerId` pada versi 2. `perVersi={1=1, 2=1}`, log `v=1 customer=c-7` dan `v=2 customer=null`,
  nol baris `ERROR`. Perbaikan: pertahankan field lama selama transisi (tulis kedua nama), consumer membaca field baru
  dengan cadangan ke field lama, lalu hapus field lama setelah semua consumer pindah.
