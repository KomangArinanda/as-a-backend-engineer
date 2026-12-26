# Break-it

Hanya di lab. Prasyarat umum: tugas mandiri lolos review hasil (`uji.sh` sepuluh `ok`), `A`, `kc`, `nyala`,
`nyalaC`, `mati`, `matiC`, `api`, `apiC`, `lag`, `baca` terdefinisi, `alert-lag.sh` dan `Jejak.java` buatanmu
berfungsi, dan `application.properties` sudah memuat pola log lab. Mentor menjalankan sabotase tanpa
menjelaskan efeknya.

## Skenario 1: alert yang tidak pernah bunyi
- **Prasyarat:** `alert-lag.sh` lolos empat keadaan di lab langkah 4.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/7-08
  cp alert-lag.sh alert-lag.sh.asli && cp $A/breakit/alert-lag-naif.sh alert-lag.sh
  kc kafka-topics.sh --create --topic lab-bi --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  nyalaC --lab.topik=lab-bi --lab.group=bi
  apiC "/lab/jeda?ms=100" -X POST
  api "/kirim?topik=lab-bi&jumlah=600&kunci=satu" -X POST | head -1
  sleep 6; matiC
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group bi
  sh alert-lag.sh bi 100
  ```
- **Gejala:** `alert-lag.sh` mencetak `OK lag=0`. Padahal topik `lab-bi` berisi 600 record dan tidak ada consumer
  yang membacanya. Support mengatakan order tidak diproses, dan alert belum pernah bunyi.
- **Petunjuk 1 (penuntun):** "Jalankan `lag bi` sendiri. Apa yang dicetak, dan ke mana keluaran itu pergi di
  dalam skripmu?"
- **Petunjuk 2 (arah):** "Apa nilai `total` ketika perintahnya gagal? Apakah `0` bisa berarti dua keadaan yang
  berbeda?"
- **Akar masalah:** Skrip membuang galat (`2>/dev/null`) dan menjumlahkan kolom `LAG` dengan nilai awal
  nol. Grup yang tidak ada (diganti nama, dihapus, atau offset kedaluwarsa) menghasilkan keluaran kosong,
  yaitu `0`, yaitu `OK`. Skrip juga menjumlahkan `-` sebagai 0. Ketiadaan data dibaca sebagai kesehatan.
- **Perbaikan benar:** Keluaran kosong atau kode keluar non-nol menjadi keadaan sendiri (`TIDAK TAHU`, kode `3`)
  yang tidak boleh diam. Partisi `-` memakai `LOG-END-OFFSET`. Pasang kembali `alert-lag.sh.asli`, dan
  tambahkan pengecekan bahwa grup yang diperiksa memang ada di daftar `--list`.
- **Pemulihan lab:**
  ```
  mv alert-lag.sh.asli alert-lag.sh
  mati; matiC
  kc kafka-topics.sh --delete --topic lab-bi --bootstrap-server kafka:9092
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group bi
  ```
  Baris terakhir mencetak `GroupIdNotFoundException` karena group sudah dihapus di sabotase. Itu wajar.
- **Pertanyaan pencegahan:** "Alert apa yang akan membuat kamu tahu skrip ini sendiri berhenti bekerja?
  (Skrip yang mati dan alert yang diam itu sama dari luar.)"

## Skenario 2: id yang bocor ke record lain
- **Prasyarat:** `Jejak.java` dan `JejakInterceptor.java` berfungsi, pola log lab terpasang.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/7-08
  S=src/main/java/lab/idp/checkout
  cp $S/JejakInterceptor.java JejakInterceptor.java.asli && cp $A/breakit/JejakInterceptor.java $S/
  bangun
  kc kafka-topics.sh --create --topic lab-bi2 --partitions 1 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  nyalaC --lab.topik=lab-bi2 --lab.group=bi2
  curl -s -X POST -H 'X-Correlation-Id: req-AAA' "localhost:$APP_PORT/kirim?topik=lab-bi2&jumlah=1"
  echo '{"eventId":"manual-1","type":"OrderCreated","version":1,"occurredAt":"2026-12-26T00:00:00Z","payload":{"orderId":"o-manual","customerId":"c-001","totalAmount":1000}}' | kc kafka-console-producer.sh --bootstrap-server kafka:9092 --topic lab-bi2
  sleep 3; grep 'Penerima' consumer.log | grep -o 'cid=[^ ]*\|eventId=[^ ]*' | paste - -
  ```
- **Gejala:** Dua baris log consumer memuat `cid=req-AAA`. Record kedua dikirim lewat console, tidak
  punya request HTTP, dan tidak boleh punya id itu. Kamu bisa menyalahkan request AAA untuk event yang
  tidak pernah ia buat.
- **Petunjuk 1 (penuntun):** "Jalankan `baca lab-bi2 2 | cut -f3`. Header mana yang dimiliki record kedua?"
- **Petunjuk 2 (arah):** "Thread yang memproses record kedua, apa yang ia bawa dari record pertama? Siapa yang
  membersihkannya?"
- **Akar masalah:** Interceptor memasang MDC di `intercept` tetapi tidak pernah menghapusnya (`afterRecord`
  hilang). Thread consumer yang sama memproses record berikutnya dan mewarisi id lama. Record tanpa header tidak
  menimpa karena `pasangMdc` hanya mengisi bila header ada.
- **Perbaikan benar:** Hapus kunci MDC di `afterRecord` (sukses atau gagal), dan jangan mengandalkan
  header berikutnya untuk menimpa.
- **Pemulihan lab:**
  ```
  mv JejakInterceptor.java.asli $S/JejakInterceptor.java
  bangun
  mati; matiC
  kc kafka-topics.sh --delete --topic lab-bi2 --bootstrap-server kafka:9092
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --delete --group bi2
  ```
- **Pertanyaan pencegahan:** "Test atau pemeriksaan otomatis apa yang akan menangkap ini sebelum production?
  (Petunjuk: kirim dua record berurutan, yang kedua tanpa header.)"
