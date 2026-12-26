# K1. Consumer lag: apa yang diukur dan cara membacanya [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Consumer lag adalah jumlah record di sebuah partisi yang sudah ditulis broker tetapi belum
  di-commit oleh sebuah consumer group. Rumusnya `LAG = LOG-END-OFFSET - CURRENT-OFFSET`, dihitung per
  partisi per group. Lag adalah satu-satunya angka yang menjawab "consumer ini tertinggal atau tidak",
  dan broker sudah memilikinya tanpa kode tambahan di aplikasi.
- **Mekanisme:** `LOG-END-OFFSET` adalah offset record berikutnya yang akan ditulis di partisi (naik
  saat producer menulis). `CURRENT-OFFSET` adalah offset **yang sudah di-commit** group itu di topik
  internal `__consumer_offsets` (naik saat consumer commit, bukan saat consumer membaca). Karena lag
  memakai commit, angkanya bergerak per commit, bukan per record. Dengan `max.poll.records=20` dan commit
  per batch, lag turun kurang lebih per 20 record. Dengan batch 500 dan pemrosesan lambat, lag bisa
  tampak diam puluhan detik padahal consumer bekerja. Dua cara membaca dari luar aplikasi:
  `kafka-consumer-groups.sh --describe --group G` (per partisi, tampilan sesaat) dan Kafka UI (menu
  Consumer Groups, buka group, kolom lag per partisi). `--state` menampilkan keadaan group (`Stable`,
  `Empty`, `PreparingRebalance`) dan jumlah member. Group `Empty` berarti tidak ada consumer hidup, tetapi
  offset commit-nya tetap tersimpan, jadi lag tetap bisa dihitung.
- **Analogi:** Antrean di loket: nomor terakhir yang dicetak mesin adalah `LOG-END`, nomor terakhir yang
  dipanggil petugas adalah `CURRENT`, selisihnya panjang antrean. Analogi ini berhenti di satu titik:
  petugas Kafka bisa sedang melayani nomor 40 tetapi baru "mencatat" nomor 20 di papan, dan papan itulah
  yang dibaca CLI.
- **Contoh konkret:** Hands-on mengirim 600 event ke topik 3 partisi untuk consumer yang butuh 50 ms per
  event. Lag total mulai kurang lebih 600, turun kurang lebih 20 per detik, dan menjadi `0` setelah
  consumer dipercepat. Group yang baru bergabung dan belum commit apa pun menampilkan `-`, bukan `0`.
- **Fakta percobaan (studi kasus halaman):** 600 event, consumer 50 ms per event, satu snapshot dua detik
  kemudian: partisi 0 `CURRENT` 59 (`LAG` 129), partisi 1 `CURRENT` 1 (`LAG` 200), partisi 2 `-` (`LOG-END`
  211). Penjumlah naif `awk '{s+=$6}'` mencetak 329 (`-` dianggap 0), jumlah benar 540 (`-` memakai `LOG-END`).
  Pada snapshot yang lebih awal semua partisi bisa `-` (total naif 0). Consumer menghabiskan satu partisi
  dulu: 15 detik kemudian partisi 0 sudah `0`, partisi 1 dan 2 masih lag.
- **Salah kaprah umum:** (1) "Lag 0 berarti consumer sehat." Lag 0 juga muncul saat tidak ada trafik
  atau saat group tidak pernah membaca topik yang benar (K4, Break-it 1). (2) "Lag besar berarti
  consumer rusak." Burst trafik membuat lag naik lalu turun sendiri. Yang penting arah dan lamanya.
  (3) "`-` sama dengan 0." `-` berarti belum ada commit pada partisi itu. Lag sebenarnya bisa besar.
  (4) "Lag diukur dari yang sudah dibaca consumer." Yang diukur adalah yang sudah di-commit.
  (5) "Lag mengukur kecepatan." Lag adalah jumlah record, bukan waktu. Seribu record bisa berarti satu
  detik atau satu jam, tergantung kecepatan consumer.
- **Pendalaman:** [S] Lag dalam satuan waktu (umur record tertua yang belum diproses) lebih dekat ke
  yang dirasakan pengguna, tetapi tidak disediakan langsung oleh `kafka-consumer-groups`. Dibuat dengan
  membaca timestamp record di offset `CURRENT`. [B] Alat khusus (mis. Burrow) mengevaluasi tren lag
  per partisi di luar aplikasi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `kafka-consumer-groups --describe` untuk group `pemroses` menampilkan `LOG-END-OFFSET`
  1000 dan `LAG` 400 di partisi 0. Satu menit kemudian `LOG-END-OFFSET` 1200 dan `LAG` 400. Apa yang
  terjadi pada consumer dan producer selama satu menit itu, dan apakah consumer sehat?
- **Pertanyaan varian:** Consumer sedang memproses dengan cepat, tetapi lag di CLI turun hanya setiap
  beberapa detik sekali dan melompat besar. Apa yang menjelaskan itu, dan setting mana yang
  mengubahnya?
- **Kriteria tuntas:** Producer menulis 200 record baru dan consumer memproses persis 200 record yang
  sama, jadi lag tetap 400. Consumer berjalan, tetapi tidak mengejar: lag tidak membesar, tidak mengecil.
  Sehat atau tidak bergantung pada target (400 record itu berapa detik pekerjaan?). Varian: lag memakai
  offset commit, dan commit terjadi per batch hasil poll (`max.poll.records`), jadi angkanya melompat
  per batch.
- **Jawaban keliru yang lazim:** "Lag tetap berarti consumer mati" atau "lag tetap berarti sehat".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Consumer butuh 50 ms per event, 600 event masuk sekaligus.
  Kurang lebih berapa lag total setelah 5 detik? Berapa setelah consumer dipercepat? Apa isi kolom
  `LAG` untuk group yang belum pernah commit?
- **Perintah:** (Kafka lab hidup, fungsi bantu dari Persiapan terdefinisi)
  ```
  cd ~/labs/spring/7-08
  kc kafka-topics.sh --create --topic lab-lag --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  nyalaC --lab.topik=lab-lag --lab.group=pemroses
  lag pemroses
  apiC "/lab/jeda?ms=50" -X POST
  api "/kirim?topik=lab-lag&jumlah=600" -X POST | head -1
  sleep 5; lag pemroses | awk 'NR>1 && NF {print $3, $4, $5, $6}'
  sleep 10; lag pemroses | awk 'NR>1 && NF {print $3, $4, $5, $6}'
  apiC "/lab/jeda?ms=0" -X POST
  sleep 20; lag pemroses | awk 'NR>1 && NF {print $3, $4, $5, $6}'
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group pemroses --state
  ```
  Lalu buka `http://localhost:58085`, menu Consumer Groups, group `pemroses`. `TODO(verify)`: nama menu.
- **Hasil diharapkan:** `lag` pertama (sebelum ada event): `CURRENT-OFFSET` dan `LAG` berisi `-`,
  `LOG-END-OFFSET` 0. Sesudah 5 detik: `LOG-END-OFFSET` kurang lebih 200 per partisi (total 600), dan
  lag per partisi kurang lebih 125 sampai 210 (partisi yang belum di-commit bisa masih `-`, consumer
  membaca partisi bergantian, K2). Sesudah 15 detik lag total kurang lebih 300 dan turun, dengan satu
  partisi sudah kecil (kurang lebih 25). Sesudah dipercepat dan 20 detik: semua `LAG` `0`.
  `--state` menampilkan `Stable` dan 1 member. Kafka UI menampilkan group, jumlah member, dan lag per
  partisi yang sama dengan CLI (angka bisa berbeda satu atau dua batch karena waktu baca berbeda).
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia mengambil satu snapshot saat consumer lambat
  (partisi campuran), menghitung total lag dengan tangan dari `kafka-get-offsets.sh` dan offset commit,
  lalu memperkirakan berapa detik sampai total itu habis dari dua snapshot berselang 10 detik.
