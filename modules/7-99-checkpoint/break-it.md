# Break-it

Hanya di lab (`~/labs/spring/7-99`, laptop atau VPS). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas
mandiri lolos `review.md` (`uji.sh` berakhir `UJI LOLOS`), `REPO` dan `A` terisi, `. $A/bantu.sh` sudah dimuat, dan Docker
hidup. Kedua skenario hanya menyentuh `src/` dan topik `lab-cp-*`, tidak ada data yang keluar dari laptop. Jangan beri tahu
mentee isi sabotase sebelum ia mencoba mendiagnosis. Angka di bawah bisa sedikit berbeda di mesinmu.

## Skenario 1: replay sesudah insiden menggandakan efek
- **Prasyarat:** `uji.sh` lolos, aplikasi mati (`mati`).
- **Sabotase (perintah):** seorang rekan "menyederhanakan" `PemrosesEvent` dengan versi lama tanpa dedup, lalu operasi me-replay
  topik dari awal sesudah memperbaiki data.
  ```
  cd ~/labs/spring/7-99
  ulang; nyala > /dev/null
  for i in 1 2 3 4 5; do api "/pesan?id=r-$i" -X POST > /dev/null; done
  sleep 6; api /ringkas; mati
  cp $S/PemrosesEvent.java PemrosesEvent.asli
  cp $A/awal/PemrosesEvent.java $S/
  kc kafka-consumer-groups.sh --bootstrap-server kafka:9092 --group g-cp --topic lab-cp-orders --reset-offsets --to-earliest --execute
  nyala > /dev/null; sleep 8; api /ringkas; mati
  ```
  Beri tahu mentee: "Finance bilang saldo ganda sejak operasi replay semalam. Di folder ini ada kode dan keadaan sesudahnya.
  Jelaskan kenapa, dan kenapa replay yang sama kemarin aman."
- **Gejala:** `/ringkas` pertama `fulfillment=5 order_unik=5 dedup=5`. Sesudah replay `fulfillment=10 order_unik=5 dedup=5`:
  lima order kini punya dua baris, dan `processed_event` tidak bertambah karena tidak ada yang menulis ke sana. Dengan kode
  yang benar replay yang sama tetap `fulfillment=5` (`DEDUP duplikat dilewati` lima kali di log).
- **Petunjuk 1 (penuntun):** Bandingkan `fulfillment` dan `processed_event` sesudah replay. Kolom mana yang tidak bergerak?
- **Petunjuk 2 (arah):** Replay hanya mengubah posisi group. Apa yang membuat efek terjadi sekali ketika record yang sama
  datang kedua kali, dan di mana pemeriksaan itu hidup sekarang?
- **Akar masalah:** pemeriksaan dedup hilang dari `PemrosesEvent`. At-least-once (dan replay) mengirim ulang record, dan
  satu-satunya penjaga efek sekali adalah `UNIQUE` pada `processed_event` dalam transaksi yang sama.
- **Perbaikan benar:** kembalikan pemanggilan `catatJikaBaru` dalam `@Transactional` yang sama dengan `INSERT fulfillment`.
  Data ganda yang sudah masuk dikoreksi dengan skrip terpisah, dengan persetujuan, bukan dengan menghapus dedup.
- **Pemulihan lab:**
  ```
  cp PemrosesEvent.asli $S/PemrosesEvent.java
  rm -f PemrosesEvent.asli $S/*.bak
  ulang; nyala > /dev/null; mati; echo "pulih"
  ```
- **Pertanyaan pencegahan:** "Sebelum me-replay, pemeriksaan apa yang kamu jalankan, dan apa yang membatasi seberapa jauh
  ke belakang kamu boleh me-replay?" (Jawaban kuat: bukti dedup masih ada lewat dua salinan, dan retensi dedup lawan
  retensi topik; dry run dulu.)

## Skenario 2: satu record racun menyumbat satu partisi, lag diam
- **Prasyarat:** skenario 1 sudah dipulihkan, `uji.sh` lolos.
- **Sabotase (perintah):** seorang rekan mengganti error handler dengan "coba lagi sampai berhasil".
  ```
  cd ~/labs/spring/7-99
  ulang
  cp $S/KonfigurasiError.java KonfigurasiError.asli
  cp $A/awal/KonfigurasiError.java $S/
  nyala > /dev/null
  api "/kirim-racun?topik=lab-cp-orders&sehat=3" -X POST; sleep 8
  api /ringkas
  lag | awk '$1=="g-cp" {print "partisi", $3, "current", $4, "end", $5, "lag", $6}'
  grep -c -E ' (WARN|ERROR) ' app.log
  jumlah lab-cp-orders.DLQ
  mati
  ```
  Beri tahu mentee: "Satu partisi tidak maju sejak pagi dan tidak ada error di log. Tiga order sehat dari jam yang sama tidak
  diproses. Cari tahu kenapa dan buktikan."
- **Gejala:** `fulfillment=0` (tiga order sehat tidak diproses), partisi 0: `current -`, `end 4`, `lag -` (grup tidak pernah
  commit di sana), dua partisi lain `end 0`. `grep -c` bernilai `0` dan DLQ `0`. Log tidak menampilkan satu pun `ERROR`.
- **Petunjuk 1 (penuntun):** `CURRENT-OFFSET` partisi 0 tidak pernah berubah. Record apa di offset pertama partisi itu?
- **Petunjuk 2 (arah):** Baca record itu dengan `kafka-console-consumer --partition 0 --offset 0 --max-messages 1`. Apa
  isi `totalAmount`, dan apa yang dilakukan error handler padanya tiap detik?
- **Akar masalah:** `DataTidakValidException` dilempar untuk record bernilai `-1`. Handler mengulang tanpa batas dan tanpa
  recoverer, jadi record itu tidak pernah menyerah dan record di belakangnya (head-of-line blocking) tidak pernah terbaca.
- **Perbaikan benar:** `DefaultErrorHandler` dengan backoff terbatas, `DeadLetterPublishingRecoverer` ke `.DLQ`,
  `setCommitRecovered(true)`, dan `DataTidakValidException` sebagai tidak dapat diulang (7-06 K2, K3). Jangan melewati
  record dengan `--reset-offsets`: tidak ada salinan dan tidak ada catatan.
- **Pemulihan lab:**
  ```
  cp KonfigurasiError.asli $S/KonfigurasiError.java
  rm -f KonfigurasiError.asli $S/*.bak
  ulang; nyala > /dev/null; mati; echo "pulih"
  ```
- **Pertanyaan pencegahan:** "Alert apa yang akan membangunkanmu sebelum Senin pagi, dan kenapa lag total saja tidak cukup?"
  (Jawaban kuat: lag per partisi atau lag yang tidak turun dalam jendela waktu, ditambah jumlah record di DLQ.)
