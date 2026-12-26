# K4. Rebalance: eager vs cooperative [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Rebalance adalah pembagian ulang partisi di antara anggota group. Ia terjadi kalau ada anggota
  masuk, keluar, atau dianggap mati (K5), atau kalau jumlah partisi atau langganan topik berubah. Selama
  rebalance, partisi yang berpindah tidak diproses. Pada protokol **eager** (assignor `RangeAssignor`; bawaan klien
  referensi adalah daftar `[RangeAssignor, CooperativeStickyAssignor]` dan group memilih `RangeAssignor`), semua anggota melepas **semua** partisi (`revoked`), lalu mendapat pembagian baru
  (`assigned`): seluruh group berhenti sebentar walau hanya satu partisi yang berpindah. Pada protokol
  **cooperative** (`CooperativeStickyAssignor`), anggota hanya melepas partisi yang benar-benar pindah, sisanya
  terus berjalan.
- **Mekanisme:** Group coordinator di broker menunggu anggota bergabung ulang, memilih leader group, dan
  leader menghitung pembagian lewat assignor. Dua kata di log penting. `revoked`: partisi dilepas dengan
  sempat meng-commit. `lost`: partisi diambil karena anggota dianggap mati atau keluar, tanpa kesempatan commit,
  jadi pemrosesan terakhirnya bisa ganda. Di lab, empat partisi, consumer A jalan, lalu B bergabung. Eager: A
  mencatat `revoked [0,1,2,3]` lalu `assigned [0,1]`, B `assigned [2,3]`. Cooperative: A hanya `revoked [2,3]`,
  `assigned []` (tidak ada tambahan), B `assigned [2,3]`. Saat B pergi dengan rapi (K6), A menerima kembali
  `[2,3]` (eager: melepas dan menerima ulang semuanya). Pilih assignor lewat
  `partition.assignment.strategy`. Semua anggota satu group harus mendukung protokol yang sama saat
  beralih, jadi ganti assignor secara bertahap (rolling) dan baca dokumentasinya (`TODO(verify)`: langkah migrasi
  eager ke cooperative tanpa downtime). Rebalance berulang (rolling deploy dengan banyak instance) berarti
  jeda berulang, dan record di tangan anggota yang kehilangan partisi bisa diproses dua kali: idempotency (7-05).
- **Analogi:** Meja piket yang dibagi ulang tiap ada orang masuk atau keluar. Eager: semua berhenti kerja,
  menaruh pekerjaan, lalu diberi meja baru. Cooperative: hanya orang yang mejanya pindah yang berhenti. Analogi
  ini berhenti di satu titik: orang yang tertidur (`lost`) tidak sempat menaruh pekerjaannya, jadi orang
  berikutnya mengulang.
- **Contoh konkret:** Hands-on: `lab-r-eager` dan `lab-r-koop` masing-masing empat partisi. Log container
  `partitions revoked` dan `partitions assigned` di `app.log` (A) dan `app2.log` (B) langsung menunjukkan beda
  keduanya.
- **Percobaan tambahan (angka halaman, 6 partisi):** dua instance, eager: A `revoked [0..5]` lalu `assigned [0,1,2]`
  (kurang lebih 0,3 detik), B `assigned [3,4,5]`. Cooperative: A `revoked [3,4,5]`, `assigned []`; B
  `assigned [3,4,5]` kurang lebih 3,2 detik sesudahnya (putaran kedua; `TODO(verify)`: sebabnya heartbeat 3 detik). Deploy
  bergilir tiga instance (6 partisi): total partisi dilepas 42 (eager) vs 14 (cooperative). Campuran: A bawaan
  (Range + CooperativeSticky) dan B hanya cooperative: berjalan, group beralih ke cooperative dan A melepas semua
  6 partisi sekali. A hanya cooperative dan B hanya Range: B gagal dengan `InconsistentGroupProtocolException`.
- **Salah kaprah umum:** (1) "Rebalance itu error." Ia normal, dan yang bermasalah adalah rebalance yang
  terlalu sering. (2) "Menambah instance tidak mengganggu yang sudah jalan." Dengan eager mengganggu semua.
  (3) "`CooperativeStickyAssignor` menghilangkan jeda." Partisi yang berpindah tetap berhenti, dan butuh
  rebalance kedua. (4) "Consumer yang crash dikenali seketika." Baru setelah `session.timeout.ms` (K5).
  (5) "Rebalance tidak menyebabkan record ganda." Ganda terjadi kalau commit terakhir tertinggal.
- **Pendalaman:** [S] Static membership (`group.instance.id`) membuat restart cepat tidak memicu rebalance
  sama sekali. [B] Protokol group baru (KIP-848, `group.protocol=consumer`) memindahkan pembagian ke broker.
  `TODO(verify)`: perilakunya di versi referensi, tidak diuji di modul ini.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim ingin pindah ke `CooperativeStickyAssignor` dan mengubah konfigurasi instance baru saja saat
  rolling deploy. Instance lama sudah jalan dengan konfigurasi sebelumnya. Apa yang bisa salah, dan bagaimana
  kamu menerapkannya dengan aman?
- **Pertanyaan varian:** Di log ada `partitions lost` bukan `partitions revoked`. Apa bedanya, dan apa
  akibatnya untuk record yang sedang diproses?
- **Kriteria tuntas:** Semua member group harus punya paling sedikit satu assignor yang sama. Member yang hanya
  mendukung `CooperativeStickyAssignor` tidak bisa bergabung dengan member yang hanya mendukung `RangeAssignor`:
  `InconsistentGroupProtocolException`, container berputar dengan `Consumer exception` dan tidak memproses
  apa pun. Aman: daftarkan assignor lama dan baru bersamaan dulu, deploy bergilir, lalu buang yang lama di
  deploy kedua (`TODO(verify)`: prosedur resmi di dokumentasi). Perpindahan pertama dari protokol eager tetap
  melepas semua partisi sekali. Varian: `lost` berarti partisi diambil karena anggota dianggap mati, tanpa commit,
  jadi record yang terakhir diproses mungkin ganda dan consumer harus idempotent.
- **Jawaban keliru yang lazim:** "Naikkan `session.timeout.ms` sampai rebalance tidak pernah terjadi." Atau: "Ganti saja di semua instance sekaligus tanpa melihat urutan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Empat partisi, consumer A jalan sendirian, lalu B bergabung. Partisi mana
  yang A lepas pada eager dan pada cooperative, dan siapa menerima apa?
- **Perintah:**
  ```
  cd ~/labs/spring/7-04
  C=org.apache.kafka.clients.consumer.CooperativeStickyAssignor
  for s in eager koop; do
    X=""; [ $s = koop ] && X="--spring.kafka.consumer.properties.partition.assignment.strategy=$C"
    buat lab-r-$s 4
    nyala --lab.konsumen=true --lab.topik=lab-r-$s --lab.group=g-r-$s $X > /dev/null; sleep 6
    lagi --lab.konsumen=true --lab.topik=lab-r-$s --lab.group=g-r-$s $X; sleep 15
    echo "== $s: A"; grep -E 'partitions (assigned|revoked|lost)' app.log | sed 's/.*: g-/g-/'
    echo "== $s: B"; grep -E 'partitions (assigned|revoked|lost)' app2.log | sed 's/.*: g-/g-/'
    mati2; sleep 12
    echo "== $s: A setelah B berhenti"; grep -E 'partitions (assigned|revoked|lost)' app.log | sed 's/.*: g-/g-/' | tail -3
    mati
  done
  ```
- **Hasil diharapkan:** Eager A: `assigned [0,1,2,3]`, `revoked [0,1,2,3]`, `assigned [0,1]`. B: `assigned [2,3]`. Setelah B
  berhenti, A melepas `[0,1]` dan menerima `[0,1,2,3]`. Cooperative A: `assigned [0,1,2,3]`, `revoked [2,3]`,
  dan `assigned []` (dua kali). B: `assigned []` lalu `assigned [2,3]`. Setelah B berhenti, A menerima `[2,3]`
  tanpa melepas apa pun. Nama topik dan urutan baris bisa sedikit berbeda.
- **Gerbang 2:** Kalau mentee menyimpulkan cooperative "tidak ada jeda": minta ia melihat selang waktu
  antara `revoked [2,3]` dan `assigned [2,3]` di B, dan menjelaskan siapa yang diam selama itu.
