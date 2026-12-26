# K6. Shutdown rapi: `SIGTERM`, `immediate-stop`, dan `SIGKILL` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Berhenti dengan rapi berarti menyelesaikan record yang sedang berjalan, meng-commit, dan keluar
  dari group (`LeaveGroup`) supaya partisi segera dipindahkan. Itu terjadi kalau proses menerima `SIGTERM`.
  `SIGKILL` (`kill -9`, OOM killer, `docker stop` yang melewati batas waktu) tidak memberi kesempatan:
  tidak ada commit, tidak ada `LeaveGroup`, dan partisinya baru dipindahkan setelah `session.timeout.ms`
  (K5). Jadi shutdown yang buruk berarti record ganda dan jeda di seluruh group.
- **Mekanisme:** Pada `SIGTERM`, hook shutdown JVM Spring Boot menghentikan listener container. Bawaannya
  container **menyelesaikan seluruh batch yang sudah di-`poll()`** sebelum berhenti. Di lab, 80 record x 250
  ms: proses baru berhenti kurang lebih 18 detik setelah `SIGTERM`, semua 80 diproses, `CURRENT-OFFSET 80`, tidak
  ada ganda. Aman untuk data, tetapi lama: kalau orkestrator hanya memberi waktu beberapa detik, `SIGKILL`
  menyusul di tengah batch. `spring.kafka.listener.immediate-stop=true` mengubahnya: container berhenti setelah
  **record yang sedang berjalan** selesai. Di lab, berhenti dalam kurang lebih 0,1 detik di mesin sepi (kurang lebih 2 detik saat mesin sibuk), 12 record selesai dan
  ter-commit (`CURRENT-OFFSET 12`), restart tidak ada ganda. Di lab ack mode-nya bawaan (`BATCH`) dan commit tetap mencakup 12 record itu. Perilaku pada
  mode manual yang belum memanggil `acknowledge()` tidak diuji (`TODO(verify)`). `SIGKILL`
  pada kondisi yang sama: tidak ada commit, jumlah ganda kurang lebih sama dengan record yang sudah selesai (11
  di lab), dan restart menunggu partisi dilepas sampai `session.timeout.ms` (di lab dipendekkan jadi 6 detik,
  bawaannya 45 detik). Praktik: pasang batas waktu stop yang lebih panjang dari satu record terlama dan lebih
  pendek dari jeda orkestrator, `immediate-stop` bila batch bisa lama, dan jangan menghentikan consumer
  dengan `kill -9` sebagai kebiasaan. Batas Boot: `spring.lifecycle.timeout-per-shutdown-phase` (`TODO(verify)`
  nilai bawaan dan interaksinya dengan `shutdown-timeout` container).
- **Analogi:** Kasir yang tutup toko. Menyelesaikan pelanggan di depannya lalu mencatat setoran, itu
  `SIGTERM` dengan `immediate-stop`. Menyelesaikan seluruh antrean sampai habis lebih lama. Listrik padam
  mendadak (`SIGKILL`) meninggalkan struk tanpa setoran, jadi besok sebagian transaksi dihitung dua kali. Analogi
  ini berhenti di satu titik: toko lain di jaringan baru tahu kasir ini hilang setelah menunggu jam sesi.
- **Contoh konkret:** 80 record, `SIGTERM` pada detik ke-3. Bawaan: berhenti setelah 80, ganda 0. `immediate-stop`: berhenti
  di record ke-12, ganda 0. `SIGKILL`: ganda kurang lebih 12 dan jeda dulu sebelum partisi dipindah.
- **Percobaan tambahan (angka halaman):** 60 record x 200 ms (batch 12 detik), `SIGTERM` pada detik ke-3, `SIGKILL` bila
  belum berhenti dalam 5 detik, `session.timeout.ms=6000`: bawaan: `SIGKILL`, selesai 43, `committed: -`, `total=103
  unik=60 ganda=43`. `immediate-stop`: berhenti sendiri dalam 2,3 detik (mesin uji sibuk; sebelumnya diukur kurang lebih 0,1
  detik), selesai 14, `committed: 14`, `ganda=0`. Satu record 10 detik, `immediate-stop`, grace 3 detik: `SIGKILL`, tidak ada
  record selesai, tidak ada commit.
- **Salah kaprah umum:** (1) "Berhenti rapi berarti langsung berhenti." Bawaannya menunggu batch. (2) "`SIGKILL` sama
  saja karena offset tersimpan di broker." Yang tersimpan hanya yang sudah di-commit. (3) "Cukup `try/catch`
  di listener." Shutdown bukan exception di listener. (4) "`immediate-stop` langsung berhenti." Satu record yang sedang berjalan tetap
  diselesaikan, jadi record yang sangat lambat tetap menahan berhenti. (5) "Kubernetes atau Docker
  akan menunggu selamanya." Ada batas, lalu `SIGKILL`.
- **Pendalaman:** [S] Menghentikan consumer sebelum menutup koneksi database (urutan shutdown bean).
  [B] `ContainerProperties.shutdownTimeout`. `TODO(verify)`: perilaku `SIGTERM` pada container Docker dengan
  proses bukan PID 1.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Satu record `pembayaran` memanggil gateway dengan timeout 60 detik. `immediate-stop=true`, dan
  orkestrator memberi grace period 30 detik. `SIGTERM` datang di tengah record itu. Apa yang terjadi pada record itu
  dan pada group, dan dua hal apa yang kamu atur?
- **Pertanyaan varian:** Instance dimatikan dengan `docker kill` dan restart menunggu hampir satu menit. Kenapa,
  dan setting mana yang menentukan lamanya?
- **Kriteria tuntas:** `immediate-stop` tetap menunggu record yang sedang berjalan (sampai 60 detik), tetapi grace period
  30 detik habis lebih dulu: `SIGKILL`, tidak ada commit untuk record itu dan tidak ada `LeaveGroup`, jadi record
  diproses ulang dan partisi baru pindah setelah `session.timeout.ms`. Atur: timeout gateway lebih pendek dari grace
  period, dan grace period lebih panjang dari record terlama (dan idempotency untuk sisa ganda, 7-05). Varian:
  `SIGKILL` tidak mengirim `LeaveGroup`, partisi baru dipindahkan setelah `session.timeout.ms` (bawaan 45 detik).
- **Jawaban keliru yang lazim:** "Naikkan `terminationGracePeriod` ke satu jam." Atau: "`immediate-stop` sudah cukup."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** 80 record x 250 ms, `SIGTERM` pada detik ke-3. Berapa detik sampai
  proses berhenti, berapa record selesai, dan berapa ganda setelah restart: bawaan, dengan `immediate-stop`, dan
  dengan `SIGKILL`?
- **Perintah:** (kurang lebih 2,5 menit)
  ```
  cd ~/labs/spring/7-04
  S="--spring.kafka.consumer.properties.session.timeout.ms=6000 --spring.kafka.consumer.properties.heartbeat.interval.ms=2000"
  buat lab-sd 1; nyala > /dev/null && kirim lab-sd 80
  for modus in biasa langsung kill; do
    Y=""; [ $modus = langsung ] && Y="--spring.kafka.listener.immediate-stop=true"
    SIG=TERM; [ $modus = kill ] && SIG=KILL
    rm -f diproses.txt
    nyala --lab.konsumen=true --lab.topik=lab-sd --lab.group=g-sd-$modus --lab.proses-ms=250 $S $Y > /dev/null
    sleep 3; date +%T; kill -$SIG $APP; wait $APP 2>/dev/null; APP=; date +%T
    echo "== $modus: selesai sebelum berhenti=$(wc -l < diproses.txt | tr -d ' ')"
    grup g-sd-$modus | awk '$1 ~ /^g-/ {print "committed:", $4, "dari", $5}'
    nyala --lab.konsumen=true --lab.topik=lab-sd --lab.group=g-sd-$modus --lab.proses-ms=250 $S > /dev/null
    sleep 32; hitung; mati
  done
  ```
- **Hasil diharapkan:** `biasa`: dua jam `date` berjarak kurang lebih 17 detik, `selesai sebelum berhenti=80`,
  `committed: 80 dari 80`, `ganda=0`. `langsung`: jarak kurang lebih 0 detik, `selesai` kurang lebih 12, `committed` sama dengan
  itu, `total=80 unik=80 ganda=0`. `kill`: `selesai` kurang lebih 12, `committed: - dari 80`, dan `ganda` kurang lebih sama dengan
  `selesai` (restart menunggu sesi 6 detik). Angka kurang lebih 12 bisa 11 sampai 13.
- **Gerbang 2:** Kalau mentee menyebut `immediate-stop` "menghentikan seketika": tanya apa yang masih ditunggu
  container (record yang sedang berjalan) dan apa yang terjadi kalau satu record butuh 60 detik.
