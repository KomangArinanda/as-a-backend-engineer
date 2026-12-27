# K4. Listener dan advertised listeners [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Broker punya dua daftar alamat. `listeners` adalah socket yang **dibuka** broker.
  `advertised.listeners` adalah alamat yang broker **kirim ke klien** di dalam metadata. Klien
  memakai alamat bootstrap hanya untuk pertanyaan pertama ("broker mana saja dan siapa leader
  partisinya?"). Sesudah itu semua koneksi produce dan consume memakai alamat **advertised**.
  Kalau alamat itu tidak terjangkau dari tempat klien berada, koneksi gagal, walaupun bootstrap
  tadi berhasil.
- **Mekanisme:** Satu alamat tidak cocok untuk semua klien. Container lain menjangkau broker lewat
  nama service (`kafka:9092`). Aplikasi di host menjangkaunya lewat port yang dipublish
  (`localhost:59092`). Karena itu kita pakai dua listener bernama, dipetakan ke protokol lewat
  `listener.security.protocol.map` (semuanya `PLAINTEXT` di lab):

  | Listener | Dibuka di | Diiklankan sebagai | Dipakai oleh |
  |---|---|---|---|
  | `INTERNAL` | `:9092` | `kafka:9092` | Kafka UI, container lain, antar-broker (`inter.broker.listener.name`) |
  | `EXTERNAL` | `:59092` | `localhost:59092` | aplikasi Spring dan CLI di host |
  | `CONTROLLER` | `:9093` | tidak diiklankan ke klien | komunikasi controller |

  Port di `EXTERNAL` sengaja sama dengan port yang dipublish ke host (`59092:59092`). Kalau
  berbeda, alamat advertised harus memakai port sisi host, dan itu sumber kebingungan.
- **Analogi:** Alamat bootstrap itu nomor telepon resepsionis. Resepsionis menjawab "orang yang
  kamu cari ada di ruang `kafka:9092`". Kalau ruang itu hanya ada di gedung lain, kamu tersesat
  walau telepon tadi tersambung. Analogi ini berhenti di dua pintu: broker bisa punya dua alamat
  untuk dua jaringan, dan klien melihat satu sesuai pintu yang ia ketuk.
- **Contoh konkret:** Hands-on: broker mengiklankan `kafka:9092`, container lain mencapainya,
  host tidak (port tidak dipublish di latihan). Break-it 1 memutarbalikkannya.
- **Salah kaprah umum:** (1) "Bootstrap berhasil, jadi koneksi pasti beres." Kegagalan baru
  muncul pada alamat advertised. (2) "Isi `advertised.listeners` dengan `localhost`, semua klien
  jalan." `localhost` selalu berarti mesin klien sendiri: dari container lain itu container
  itu sendiri. Itu sebabnya `ADVERTISED_LISTENERS=localhost` di tutorial lama tidak terjangkau dari Kafka
  UI. (3) "Ini masalah firewall atau port." Port terbuka (`nc` sukses), alamat yang diiklankan yang
  salah. (4) "`listeners` dan `advertised.listeners` itu sama." Beda arti, beda audiens.
- **Pendalaman:** [S] Di production listener memakai TLS atau SASL. Di luar scope Track 7
  (keamanan broker). [B] Klien di jaringan ketiga (mis. VPN) butuh listener ketiga.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi di container `app` memakai `bootstrap.servers=kafka:9092`. Broker
  mengiklankan `localhost:9092`. Aplikasi bisa connect, tetapi `send()` timeout. Jelaskan urutan
  kejadiannya dan di mana kamu melihat buktinya.
- **Pertanyaan varian:** Kamu menambah listener `EXTERNAL` di `listeners` tetapi lupa
  menambahkannya di `advertised.listeners`. Apa yang kamu lihat, dan siapa yang terdampak?
- **Kriteria tuntas:** Koneksi bootstrap ke `kafka:9092` berhasil dan klien menerima metadata
  berisi alamat broker `localhost:9092`. Klien lalu mencoba `localhost:9092` di dalam container
  `app` sendiri, tidak ada yang mendengarkan, sehingga `send()` timeout saat mengambil metadata
  atau mengirim. Bukti: log klien `Connection to node 1 (localhost/127.0.0.1:9092) could not be
  established`, dan `advertised.listeners` dari broker. Varian: broker tetap start dan `healthy`, Kafka UI
  normal, tetapi klien di host gagal dengan `Timed out waiting for a node assignment`, karena
  metadata tidak memuat alamat untuk listener `EXTERNAL`. Listener harus ada di kedua daftar.
- **Jawaban keliru yang lazim:** "Port 9092 ditutup firewall."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di Compose latihan, alamat broker apa yang dikembalikan
  broker ke klien? Apakah klien di container lain bisa memakainya? Bagaimana dengan host?
- **Perintah:**
  ```
  cd ~/labs/kafka-latihan
  kc kafka-broker-api-versions.sh --bootstrap-server kafka:9092 2>/dev/null | head -1
  kc kafka-configs.sh --bootstrap-server kafka:9092 --describe --entity-type brokers --entity-name 1 --all | grep -E '^  (advertised.)?listeners=' | cut -c1-80
  docker run --rm --network idpkafkalat_default apache/kafka:$KAFKA_TAG /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list
  nc -z -w2 127.0.0.1 9092; echo "nc dari host: $?"
  ```
- **Hasil diharapkan:** Baris pertama `kafka:9092 (id: 1 rack: null isFenced: false) -> (`: alamat
  advertised yang dilaporkan broker. `advertised.listeners=PLAINTEXT://kafka:9092` dan
  `listeners=PLAINTEXT://:9092,CONTROLLER://:9093`. Container `docker run` pada jaringan Compose yang
  sama mencetak daftar topik tanpa pesan `WARN` (daftarnya kosong kalau kamu sudah menjalankan
  `down` di K3, itu wajar). `nc` dari host: `nc dari host: 1` (port tidak dipublish di latihan,
  jadi `kafka:9092` tidak ada artinya bagi host). Di Linux `docker run` memakai nama jaringan yang
  sama, jalankan `docker network ls` bila namanya berbeda.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia memprediksi apa yang terjadi bila
  `advertised.listeners` menjadi `PLAINTEXT://localhost:9092` untuk klien di `docker run` itu,
  tanpa menjalankannya (hasilnya ada di Break-it 1).
- **Studi kasus (halaman):** `EXTERNAL://kafka:59092` (nama service disalin dari INTERNAL), port 59092 dipublish.
  Dari host: `nc` sukses, broker `healthy`, klien container lewat `kafka:9092` normal. `kafka-broker-api-versions
  --bootstrap-server localhost:59092` mencetak `kafka:59092 (id: 1 ...) -> ERROR ... DisconnectException`. Log klien:
  `Error connecting to node kafka:59092` dengan `UnknownHostException: kafka` berulang, lalu `TimeoutException:
  Expiring 1 record(s) ... 120015 ms has passed since batch creation` (delivery timeout bawaan dua menit). Diperbaiki
  dengan `EXTERNAL://localhost:59092`: produce dan consume dari host berhasil. Klien host dijalankan dari
  distribusi Kafka yang disalin dari image (`docker cp`), bukan dari Spring. TODO(verify): log Spring persis.
- **Diagnosis:** alamat yang dilaporkan broker ke klien terlihat di awal baris `kafka-broker-api-versions`.
