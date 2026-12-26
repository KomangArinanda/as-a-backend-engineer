# K5. Urutan event per agregat: `key = aggregateId` [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kafka hanya menjamin urutan di dalam satu partisi (7-02). Untuk event dari satu order (dibuat, dibayar,
  dibatalkan), urutannya harus sama dengan urutan terjadinya. Jadi semua event satu agregat harus masuk partisi
  yang sama, artinya `key = aggregateId`. Outbox menyediakan kolom `aggregate_id` persis untuk ini. Urutan akhir
  ditentukan tiga hal: urutan baris di outbox, kunci pesan, dan cara poller mengirim.
- **Mekanisme:** (1) Urutan tulis: `id bigserial` naik, dan event satu transaksi ditulis berurutan, jadi `ORDER BY id`
  mengembalikan urutan kejadian. Hati-hati: `bigserial` menjamin id naik, bukan bahwa transaksi yang commit lebih
  dulu punya id lebih kecil. Dua transaksi paralel untuk agregat yang sama bisa mengambil id berlawanan dengan
  urutan commit. `TODO(verify)`: celah ini di beban tinggi. Di praktik satu agregat jarang diubah paralel, dan
  kunci baris `orders` menyerialkannya. (2) Kunci: `kafka.send(topik, aggregateId, payload)` memetakan
  agregat ke satu partisi lewat hash. (3) Pengiriman: poller menunggu ack (`join()`) per record dan memakai
  idempotent producer (7-03), sehingga retry tidak menukar urutan. Poller ganda tanpa koordinasi (K4) dan
  `SKIP LOCKED` bisa menukar urutan **antar batch**: tahan dengan satu poller, atau perlakukan event lama
  yang datang terlambat di consumer (versi atau nomor urut di payload). Kunci `null` atau kunci acak (misalnya `id`
  baris) menyebar event satu agregat ke banyak partisi: urutan hilang tanpa error apa pun.
- **Analogi:** Satu lajur kasir per pelanggan: semua barang satu pelanggan lewat lajur yang sama, jadi berurutan. Kalau
  barangnya disebar ke lajur acak, struk bisa tercetak terbalik. Analogi ini berhenti di satu titik: lajur
  dipilih lewat hash, dan menambah partisi mengubah pemetaan (7-02).
- **Contoh konkret:** `/urut` menulis 5 event `OrderUpdated` (`seq` 1 sampai 5) untuk tiap dari 3 order, bergantian.
  Dengan `key = aggregateId` tiap order ada di satu partisi dengan `seq` naik. Dengan `--lab.kunci=id`, event satu order tersebar.
- **Salah kaprah umum:** (1) "Urutan terjamin karena outbox berurutan." Ia terjamin di tabel, bukan di topik tanpa
  kunci yang tepat. (2) "Kunci `null` tetap berurutan, buktinya di dev." Pada traffic kecil pengirim melekat ke satu
  partisi, di produksi tidak. (3) "Urutan per agregat berarti urutan global." Antar order tidak ada urutan.
  (4) "Cukup satu partisi supaya aman." Menghapus paralelisme (7-02, 7-04).
- **Pendalaman:** [S] Pilih agregat yang tepat: `orderId`, bukan `customerId`, kalau order adalah unit konsistensi.
  [B] Nomor versi agregat di payload supaya consumer menolak event yang lebih tua dari yang sudah ia lihat.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik `order-events` punya 6 partisi dan poller memakai `customerId` sebagai kunci pesan. Satu pelanggan
  membuat dua order hampir bersamaan. Apakah urutan event di dalam satu order terjamin? Apakah urutan antar dua order
  pelanggan itu terjamin? Apa harga memilih `customerId` dan bukan `orderId`?
- **Pertanyaan varian:** Tim menambah partisi topik dari 3 ke 6 di tengah hari. Apa yang terjadi pada urutan event
  order yang sedang berjalan, walau kuncinya benar?
- **Kriteria tuntas:** (1) Semua event satu pelanggan masuk satu partisi, jadi urutan event satu order terjamin (dengan syarat
  poller tunggal atau urutan terjaga, K4). (2) Urutan dua order milik pelanggan yang sama juga terjaga, urutan antar
  pelanggan berbeda tidak ada. (3) Harga: pelanggan besar menjadi partisi panas, dan urutan antar order yang sebenarnya
  tidak perlu ikut dipaksa. Varian: pemetaan kunci ke partisi berubah, event lama dan baru satu order bisa ada di partisi
  berbeda, urutan antar keduanya tidak terjamin (jalan keluar: topik baru, atau versi agregat di consumer).
- **Jawaban keliru yang lazim:** "Tambah `ORDER BY created_at`." (waktu tidak menjamin dan tidak mengubah partisi)

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga order, lima event bergantian. Berapa partisi untuk tiap order dengan
  `key = aggregateId`, dan dengan kunci `id` baris? Apakah `seq` tiap order tetap naik?
- **Perintah:**
  ```
  cd ~/labs/spring/7-09
  ulang; buat lab-urut > /dev/null; buat lab-urut-id > /dev/null
  nyala; api "/urut?topik=lab-urut&agregat=3&per=5" -X POST
  nyala --lab.poller=true --lab.poller-batch=100; sleep 3
  nyala; api "/urut?topik=lab-urut-id&agregat=3&per=5" -X POST
  nyala --lab.poller=true --lab.poller-batch=100 --lab.kunci=id; sleep 3; mati
  urutan lab-urut
  echo "partisi per order (kunci agregat):"; urutan lab-urut | awk '{print $1, $2}' | sort -u | cut -d' ' -f1 | uniq -c
  echo "partisi per order (kunci id baris):"; urutan lab-urut-id | awk '{print $1, $2}' | sort -u | cut -d' ' -f1 | uniq -c
  ```
- **Hasil diharapkan:** `urutan lab-urut` mencetak 15 baris, tiap order satu partisi dengan `seq1` sampai `seq5` berurutan
  (misalnya `o-1 p0 seq1` ... `o-3 p1 seq5`; nomor partisi bisa berbeda). Hitungan partisi per order: `1` untuk ketiganya.
  Dengan kunci `id`: lebih dari `1` untuk sebagian besar order, di referensi `3`, `3`, `2` (event satu order tersebar). Perintah ini butuh
  `TODO(lab)` penandaan (K3) sudah terisi.
- **Fakta tambahan (diverifikasi, slot uji):** Kunci `null` (`--lab.kunci=null`), 3 order: dengan 5 event tiap order (15 event) semua event
  masuk satu partisi (offset akhir `0 0 15`), jadi tiap order "satu partisi" dan urut: kelihatan aman di dev. Dengan 1000 event tiap order
  (3000 event), tiap order tersebar di 3 partisi (offset akhir kurang lebih `1120 701 1179`), tanpa error. Kunci agregat, 3000
  event: tiap order 1 partisi, `seq` naik semua (offset `2000 1000 0`). Alasan: producer memilih satu partisi dan menggantinya
  saat batch berpindah (sticky partitioning), jadi pada beban kecil semua event menempel ke satu partisi. TODO(verify): perilaku
  persis partitioner bawaan pada versi referensi.
- **Gerbang 2:** Kalau mentee menjawab "tetap berurutan karena poller berurutan": minta ia membaca `urutan lab-urut-id`
  dan menunjuk dua event satu order di partisi berbeda, lalu menjelaskan siapa yang menentukan urutan antar partisi
  saat consumer membaca.
