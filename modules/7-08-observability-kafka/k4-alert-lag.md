# K4. Alert sederhana atas lag [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Alert lag yang berguna menjawab tiga pertanyaan: seberapa tinggi (ambang), apakah
  berlangsung terus (bertahan beberapa cek, dan tidak turun), dan apakah datanya masih bisa dipercaya
  (grup terbaca atau tidak). Skrip shell 20 baris yang dijalankan cron sudah cukup untuk belajar, dan
  aturannya sama dengan yang nanti ditulis di Prometheus atau Grafana.
- **Mekanisme:** (1) **Ambang** berasal dari kebutuhan bisnis, bukan angka bulat. Kalau consumer memproses
  kurang lebih 20 record per detik dan pelanggan menoleransi dua menit keterlambatan, ambangnya kurang
  lebih 2400 record. (2) **Bertahan N cek berturut-turut** menyaring burst: lag naik saat trafik puncak lalu turun
  sendiri, itu bukan insiden. (3) **Arah**: di atas ambang dan turun berarti "sedang mengejar"
  (peringatan), di atas ambang dan tidak turun berarti "macet atau kalah cepat" (alert). (4) **Tidak
  tahu**: kalau grup tidak terbaca (tidak ada, broker tidak menjawab, jaringan putus), skrip tidak boleh
  menyimpulkan 0. Itu keadaan sendiri dengan kode keluar sendiri, karena ketiadaan data bukan tanda sehat.
  Cara menghitung dari `--describe`: jumlahkan kolom `LAG` semua baris partisi, dan untuk partisi yang
  `LAG`-nya `-` pakai `LOG-END-OFFSET` (asumsi `auto.offset.reset=earliest`). Batas yang harus kamu
  catat: pada group `Empty`, partisi yang tidak pernah di-commit tidak tampil (K2), jadi jumlahnya bisa
  kurang. Kode keluar: `0` sehat, `1` alert, `2` peringatan, `3` tidak tahu. Cron atau pemanggil lain
  memutuskan apa yang dilakukan (kirim pesan, buka tiket). Prometheus mengekspresikan hal yang sama sebagai
  aturan: lag di atas ambang selama sekian menit, dan `absent(...)` untuk data yang hilang.
- **Analogi:** Alarm asap di rumah. Satu kali bunyi karena roti gosong (burst sesaat) tidak perlu
  memanggil pemadam. Asap yang terus naik selama lima menit perlu. Dan alarm yang baterainya habis harus
  berbunyi pendek tiap menit, karena diam tidak sama dengan aman. Analogi ini berhenti di satu titik:
  alarm asap tidak tahu seberapa cepat asap naik, sedangkan skrip kamu membandingkan angka antar cek.
- **Contoh konkret:** Hands-on menjalankan fungsi `total` di empat keadaan: consumer mengejar (turun),
  consumer mati (diam), consumer pulih (0), dan grup yang tidak ada. Dua keadaan terakhir sama-sama
  mencetak `0`. Keadaan terakhir adalah consumer yang tidak ada sama sekali, dan itulah yang harus menjadi
  "tidak tahu", bukan "sehat".
- **Fakta percobaan (studi kasus halaman):** `alert-lag.sh <g> 300 3 4`, 900 event. Consumer mengejar (100 ms
  per event): `860 -> 800 -> 720`, `PERINGATAN`, kode 2. Consumer hidup tetapi macet (satu record tidur
  600 detik, belum ada commit, semua `-`): `900 -> 900 -> 900`, `ALERT`, kode 1. Batas yang sama dengan K2:
  consumer dimatikan dengan sisa backlog kurang lebih 720, `--describe` hanya menampilkan satu partisi, dan skrip
  mencetak `OK lag=81`, kode 0.
- **Salah kaprah umum:** (1) "Alert kalau lag lebih dari X sekali ukur." Itu alarm palsu tiap burst.
  (2) "Skrip yang tidak mencetak ALERT berarti sehat." Skrip bisa gagal diam-diam (Break-it 1). (3)
  "Satu ambang untuk semua grup." Kecepatan dan toleransi tiap consumer berbeda. (4) "Alert pada metrik
  aplikasi cukup." Consumer mati tidak mengirim metrik (K3). (5) "Lag besar selalu alert."
  Group baru yang membaca ulang topik (reset offset, replay) punya lag besar yang disengaja.
- **Pendalaman:** [S] Alert pada **laju** lag (naik berapa per menit) lebih cepat mendeteksi
  consumer macet daripada ambang absolut. [B] Prometheus: nama metrik group (mis. dari exporter Kafka)
  tergantung exporter. `TODO(verify)`: nama dan label metrik exporter yang dipilih tim.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Skrip alert mencetak `OK lag=0` selama tiga hari. Pada hari keempat support
  melaporkan 8.000 order belum diproses sejak hari pertama. Beri dua penyebab pada skrip, dan
  satu perubahan pada skrip yang mencegahnya.
- **Pertanyaan varian:** Lag 5.000 turun hanya 2 record per menit, dan skrip kamu mencetak `PERINGATAN`
  (kode `2`, turun). Apakah kode itu benar? Hitung kurang lebih kapan lag habis, dan apa yang kamu ubah
  pada aturan supaya keadaan ini tidak lolos sebagai "sedang mengejar".
- **Kriteria tuntas:** Grup tidak terbaca (dihapus, diganti nama, atau offset kadaluarsa) dan skrip
  menyamakan keluaran kosong atau error dengan 0. Atau consumer berjalan di grup lain dari yang
  diperiksa. Atau partisi `-` dihitung 0. Perbaikan: keluaran kosong atau kode keluar non-nol menjadi
  `TIDAK TAHU`, dengan kode keluar sendiri, dan itu juga dikirim ke pemanggil. Penyebab lain: group `Empty`
  tidak menampilkan partisi tanpa commit, jadi jumlahnya terlalu kecil (K2). Varian: aturan memang benar
  (turun), tetapi 5.000 / 2 per menit kurang lebih 42 jam. Tambahkan perkiraan waktu pulih (lag dibagi laju
  turun) dan beri alert bila melebihi toleransi.
- **Jawaban keliru yang lazim:** "Naikkan ambang" atau "cek lebih sering" tanpa menyentuh keadaan
  data yang hilang.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Consumer lambat dengan 900 event. Apa hasil `total` saat
  mengejar, saat consumer mati, dan setelah pulih? Apa hasil `total` untuk grup yang tidak ada?
- **Perintah:** (Persiapan selesai, `lag` terdefinisi)
  ```
  cd ~/labs/spring/7-08
  total() { lag "$1" 2>/dev/null | awk -v g="$1" '$1==g && $3 ~ /^[0-9]+$/ {s += ($6 ~ /^[0-9]+$/ ? $6 : $5)} END {print s+0}'; }
  kc kafka-topics.sh --create --topic lab-al --partitions 3 --replication-factor 1 --bootstrap-server kafka:9092
  nyala
  nyalaC --lab.topik=lab-al --lab.group=al
  apiC "/lab/jeda?ms=100" -X POST
  api "/kirim?topik=lab-al&jumlah=900" -X POST | head -1
  for i in 1 2 3; do sleep 4; echo "mengejar: $(total al)"; done
  matiC
  for i in 1 2 3; do sleep 3; echo "mati: $(total al)"; done
  nyalaC --lab.topik=lab-al --lab.group=al
  sleep 12; echo "pulih: $(total al)"
  echo "grup tidak ada: $(total grup-yang-tidak-ada)"
  lag grup-yang-tidak-ada 2>&1 | head -2
  ```
- **Hasil diharapkan:** `mengejar:` tiga angka yang turun, mulai kurang lebih 860 (turun sekitar 40 per
  4 detik). `mati:` tiga angka sama persis (diam, kurang lebih 750). `pulih:` `0`. `grup tidak ada:`
  `0`, dan `lag` mencetak `Error: Executing consumer group command failed due to ...GroupIdNotFoundException`.
  `0` yang sama datang dari dua keadaan yang sangat berbeda.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `total` untuk grup yang
  tidak ada mencetak `0`, dan keadaan apa di lab yang menghasilkan hal yang sama pada alert nyata.
