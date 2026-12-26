# K2. Lag per partisi: skew, consumer mati, dan angka yang menipu [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Lag dihitung per partisi, dan masalahnya hampir selalu ada di satu partisi, bukan di semua.
  Total lag yang kecil bisa menyembunyikan satu partisi yang tertinggal jauh, padahal di partisi itu
  event dengan key tertentu tidak diproses. Membaca lag berarti membaca tiga hal: besar per partisi,
  arah (naik, turun, diam), dan keadaan group (ada member atau tidak).
- **Mekanisme:** Urutan hanya dijamin dalam satu partisi (7-02), jadi consumer tidak bisa
  melompati event di partisi yang macet. Penyebab lag yang timpang: (1) **hot partition**, key yang
  dominan (7-02 K4) menumpuk event di satu partisi, sementara consumer yang memegangnya sama cepatnya
  dengan yang lain. (2) **Event lambat atau beracun** di satu partisi: consumer menunggu atau mengulang di
  situ. (3) **Consumer lambat**: semua partisi tertinggal, dan yang dibaca consumer duluan terlihat lebih
  rendah. Satu thread listener membaca beberapa partisi secara bergantian, jadi lag antarpartisi berbeda
  walau trafik rata. Arah: lag yang **naik terus** berarti consumer lebih lambat dari producer. Lag yang
  **diam di angka tidak nol** berarti consumer mati, berhenti, atau tidak commit (producer berhenti juga
  menghasilkan pola yang sama, jadi bandingkan dengan `LOG-END-OFFSET`). Lag yang **turun** berarti
  consumer sedang mengejar. Keadaan group: `Empty` berarti tidak ada member. Offset commit tetap ada, jadi
  `--describe` tetap menampilkan lag, tetapi hanya untuk partisi yang pernah di-commit.
- **Analogi:** Tiga kasir dengan satu antrean masing-masing. Rata-rata antrean pendek, tetapi satu
  kasir punya pelanggan yang belanjanya sangat banyak. Rata-rata tidak memberi tahu siapa yang
  menunggu. Analogi ini berhenti di satu titik: pelanggan Kafka tidak bisa pindah ke kasir lain, karena
  urutan per key harus dijaga.
- **Contoh konkret:** Hands-on mengirim 300 event dengan key yang sama (semua masuk satu partisi) dan 60
  event tersebar. Satu partisi memegang ratusan lag, dua partisi lain hampir kosong. Lalu consumer
  dimatikan dan 100 event dikirim: group `Empty`, lag di partisi itu diam, `LOG-END-OFFSET` terus naik.
  Partisi yang belum pernah di-commit tidak tampil sama sekali di `--describe`.
- **Fakta percobaan (studi kasus halaman):** `lab-hot`, 300 event berkey `satu` dan 60 tersebar, jeda 50 ms,
  empat detik kemudian: partisi 0 `CURRENT` 104, `LOG-END` 313, `LAG` 209, partisi 1 dan 2 `-`. Consumer
  dimatikan dan 100 event dikirim: `--describe` hanya mencetak partisi 0 (`CURRENT` 144, `LOG-END` 345, `LAG`
  201), dan angkanya diam. `kafka-get-offsets` memberi 345, 56, 59. Lag sebenarnya 201 + 56 + 59 = 316.
- **Salah kaprah umum:** (1) "Lihat total lag saja." Total menyembunyikan skew. (2) "Menambah consumer
  menyelesaikan lag di satu partisi." Satu partisi hanya dibaca satu consumer dalam satu group (7-04),
  jadi consumer tambahan tidak membantu hot partition. (3) "Group `Empty` berarti group sudah dihapus."
  Group dan offsetnya ada sampai retensi offset habis, lalu hilang (Break-it 1). (4) "Partisi yang tidak
  tampil di `--describe` artinya lag 0." Partisi tanpa commit tidak ditampilkan saat group `Empty`.
  (5) "Lag diam berarti tidak ada masalah." Lag diam di atas nol dengan producer yang masih menulis adalah
  consumer yang tidak bekerja.
- **Pendalaman:** [S] Jumlah record tertinggal dibagi kecepatan consumer (record per detik) memberi
  perkiraan waktu pulih. Itu lebih berguna daripada angka lag sendiri. [B] `kafka-consumer-groups
  --reset-offsets` melompati lag, tetapi mengabaikan event (7-06).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Topik 3 partisi, lag per partisi 0, 0, dan 9000, dan total 9000 menurut dashboard yang
  hanya menampilkan total. Consumer group punya 3 member. Apa dugaan pertamamu, dan apa yang kamu cek
  untuk membedakan "key dominan" dari "event macet di partisi itu"?
- **Pertanyaan varian:** Dua snapshot berselang satu menit untuk topik 3 partisi. Partisi 0: `CURRENT`
  400 lalu 400, `LOG-END` 500 lalu 500. Partisi 1: `CURRENT` 400 lalu 700, `LOG-END` 500 lalu 800. Lag
  keduanya 100 di kedua snapshot. Partisi mana yang consumernya tidak bekerja, dan bagaimana kamu tahu?
- **Kriteria tuntas:** Satu partisi tertinggal: hot partition (satu key dominan, cek distribusi
  `LOG-END-OFFSET` per partisi dan key dari `baca`) atau event macet (cek arah lag: naik terus berarti
  lambat, diam berarti macet atau berhenti, dan `app.log` consumer untuk event yang diulang). Menambah
  consumer tidak membantu. Varian: partisi 0. Lag yang sama di dua snapshot tidak cukup: yang menentukan
  adalah `CURRENT` bergerak atau tidak. Partisi 0 punya lag tetapi `CURRENT` diam, jadi consumer tidak
  memprosesnya. Partisi 1 punya lag yang sama, tetapi `CURRENT` ikut naik: ia mengikuti producer.
- **Jawaban keliru yang lazim:** "Tambah partisi" atau "tambah consumer" untuk satu partisi yang timpang.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 300 event berkey sama dan 60 event tersebar masuk ke topik 3
  partisi. Berapa partisi yang lag-nya besar? Setelah consumer mati dan 100 event dikirim, apa yang
  dilaporkan `--describe` dan `--state`? Apa yang terjadi pada lag begitu consumer hidup lagi?
- **Perintah:** (Persiapan selesai, consumer dan producer dari K1 boleh dimatikan lebih dulu)
  ```
  cd ~/labs/spring/7-08
  kc kafka-topics.sh --create --topic lab-hot --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  nyalaC --lab.topik=lab-hot --lab.group=hot
  apiC "/lab/jeda?ms=50" -X POST
  api "/kirim?topik=lab-hot&jumlah=300&kunci=satu" -X POST | head -1
  api "/kirim?topik=lab-hot&jumlah=60" -X POST | head -1
  sleep 4; lag hot | awk 'NR>1 && NF {print $3, $4, $5, $6}'
  matiC
  api "/kirim?topik=lab-hot&jumlah=100" -X POST | head -1
  lag hot | awk 'NR>1 && NF {print $3, $4, $5, $6}'
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group hot --state
  kc kafka-get-offsets.sh --bootstrap-server kafka:9092 --topic lab-hot
  nyalaC --lab.topik=lab-hot --lab.group=hot
  sleep 10; lag hot | awk 'NR>1 && NF {print $3, $4, $5, $6}'
  ```
- **Hasil diharapkan:** Setelah 4 detik: satu partisi (yang dipilih hash key `satu`, di percobaan
  saya partisi 0) memegang lag kurang lebih 200 sampai 300. Dua partisi lain bisa `-` (belum commit) atau
  kecil. Setelah consumer mati: `--describe` mencetak `Consumer group 'hot' has no active members.` dan
  hanya baris partisi yang sudah pernah commit (satu sampai tiga baris, tergantung waktu: partisi yang
  belum commit tidak tampil). Lag yang tampil diam, di partisi timpang kurang lebih 240 sampai 290. `--state` menampilkan
  `Empty` dan 0 member. `kafka-get-offsets` menampilkan `LOG-END-OFFSET` ketiga partisi, total 460. Kalau ada
  partisi yang tidak tampil, totalnya lebih besar dari lag yang tampil. Setelah consumer hidup lagi (jeda bawaan 0): semua `LAG` `0`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menghitung lag sebenarnya group `Empty` dari
  `kafka-get-offsets` dan offset commit, dan menjelaskan kenapa partisi 1 dan 2 tidak tampil.
