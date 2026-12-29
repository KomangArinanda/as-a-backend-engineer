# Break-it

Hanya di lab (`~/labs/track9/9-08`). Jalankan skill `preflight` (kategori
Break-it) dulu. Tugas mandiri harus sudah lolos review hasil. Jangan memberi
tahu mentee isi `rusak.sh`. Jelaskan dulu: break-it berarti sesuatu sengaja
dibuat bermasalah agar Anda berlatih mencari sebabnya.

## Skenario 1: Satu server jauh lebih sibuk
- **Prasyarat:** review hasil lolos, `aplikasi siap`.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  nyala
  curl -s -X POST localhost:58980/api/simulasi; echo
  curl -s localhost:58980/api/pembeli/7; echo
  ```
  Beri tahu mentee: "Sejak perubahan semalam, satu database hampir penuh bebannya,
  yang lain menganggur. Cari penyebabnya."
- **Gejala:** jumlah baris `s0` `114` dan `s1` `886`; pembeli 7 tetap `5`, tetapi
  `shard_diperiksa` menjadi `[0,1]`.
- **Petunjuk 1 (penuntun):** Nilai apa yang menentukan shard sebuah pesanan?
- **Petunjuk 2 (arah):** Bandingkan `q1 -c "select toko_id, count(*) from pesanan group by 1 order by 2 desc"`, lalu buka `KunciShard.java`.
- **Akar masalah:** shard key diganti menjadi `toko_id`. Toko 1 sangat ramai,
  sehingga shard miliknya panas, dan riwayat pembeli kini harus ditanyakan ke
  semua shard.
- **Perbaikan benar:** kunci kembali ke `pembeli_id` (`bash rusak.sh pulih`,
  `nyala`, simulasi ulang). Pada data sungguhan, baris yang sudah tersimpan harus
  dipindahkan juga; di lab, simulasi membuatnya ulang.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  nyala
  curl -s -X POST localhost:58980/api/simulasi; echo
  ```
- **Pertanyaan pencegahan:** "Bagaimana Anda memeriksa sebaran sebuah calon kunci
  sebelum memakainya?"

## Skenario 2: Sebagian pelanggan tidak bisa memesan
- **Prasyarat:** skenario 1 dipulihkan, `aplikasi siap`.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  for p in 2 3 4; do curl -s --max-time 5 -w " pembeli=$p status=%{http_code} waktu=%{time_total}\n" -X POST "localhost:58980/api/pesanan?pembeli=$p&toko=3"; done
  ```
  Beri tahu mentee: "Sebagian pelanggan menunggu tanpa jawaban saat memesan."
- **Gejala:** pembeli genap (shard 0) tidak dijawab (`status=000` sesudah 5 detik);
  pembeli ganjil berhasil. Permintaan berikutnya ke `s0` bisa menjadi `500`
  sesudah kurang lebih 2 detik karena sambungan habis.
- **Petunjuk 1 (penuntun):** Pembeli mana yang gagal, dan data mereka ada di mana?
- **Petunjuk 2 (arah):**
  ```
  q0 -c "select wait_event, state from pg_stat_activity where wait_event = 'SyncRep'"
  q0 -c "show synchronous_standby_names"
  q0 -c "select application_name, state from pg_stat_replication"
  ```
- **Akar masalah:** `s0` diset menunggu konfirmasi salinan (`salinan`), sedangkan
  jaringan replikasi ke `s1` terputus. Commit menunggu tanpa batas. `s1` masih
  bisa dijangkau aplikasi: yang putus hanya jalur antar-server.
- **Perbaikan benar:** putuskan dengan sadar. Untuk tetap melayani, matikan sync,
  lalu sambungkan jaringan:
  ```
  q0 -c "alter system reset synchronous_standby_names" -c "select pg_reload_conf()"
  docker network connect idp-lab-9-08_repl "$(docker compose ps -q s1)"
  ```
  Commit yang menunggu langsung selesai, jadi pesanan yang tampak gagal ternyata
  tersimpan. Selama sync mati, pesanan baru belum tentu ada di salinan.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Data mana yang lebih baik ditolak daripada hilang,
  dan siapa yang berhak memutuskan sync dimatikan?"
