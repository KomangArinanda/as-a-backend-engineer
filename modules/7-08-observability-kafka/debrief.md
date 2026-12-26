# Debrief

## Jelaskan balik
1. Dengan kata sendiri: bagaimana lag dihitung, dari angka apa di broker, dan kenapa angka itu bergerak
   per batch commit, bukan per record.
2. Apa yang dilihat CLI atau Kafka UI yang tidak dilihat metrik aplikasi, dan sebaliknya? Sebutkan satu
   keadaan nyata untuk masing-masing.
3. Ceritakan perjalanan satu `correlationId` dari request HTTP sampai baris log consumer, sebutkan di
   thread mana id itu disimpan di tiap langkah dan siapa yang membersihkannya.

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Layanan notifikasi baru membaca `order-events` dengan group `notif`. Setelah deploy hari Selasa,
  dashboard lag menunjukkan 0 sepanjang hari, tetapi pelanggan tidak menerima notifikasi. Di CLI, group
  `notif` tidak ada, sedangkan group `notif-v2` ada dengan lag 18.000 di satu dari tiga partisi. Di log
  consumer id request tidak pernah muncul untuk event yang dibuat batch job malam hari, padahal event dari API
  punya id. Jelaskan (1) apa yang terjadi, secara berurutan, (2) sinyal apa yang kamu pasang supaya kejadian
  ini tertangkap dalam kurang dari sepuluh menit, dan (3) bagaimana kamu melacak satu order dari batch job malam
  sampai baris log yang memprosesnya.
- **Kriteria tuntas:** (1) Deploy mengganti `group.id` menjadi `notif-v2`. Dashboard dan alert masih menunjuk
  `notif`, jadi membaca "tidak ada data" sebagai 0. Group baru membaca dari awal (atau dari akhir), dan satu partisi
  tertinggal jauh karena key dominan atau event macet. (2) Alert memeriksa semua group yang ada (daftar
  group, bukan satu nama tetap), memperlakukan group hilang atau data kosong sebagai "tidak tahu" yang berbunyi,
  mengevaluasi lag **per partisi** bertahan N cek dan tidak turun, dan memeriksa metrik aplikasi bersama
  data broker. (3) Batch job tidak punya request HTTP, jadi MDC kosong dan header tidak dikirim. Job harus
  membuat correlation id sendiri (satu per eksekusi atau per order) dan memasangnya di MDC sebelum
  `send()`, lalu consumer memasangnya dari header seperti biasa.
