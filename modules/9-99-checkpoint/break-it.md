# Break-it

Hanya di lab (`~/labs/track9/9-99`, project Compose `idp-lab-9-99`). Mentor menjalankan skill `preflight`
(kategori Break-it) dulu dan memastikan tugas mandiri sudah lolos review hasil. Muat perkakas:
`. $A/bantu.sh`, lalu `nyala`. Jangan membuka `rusak.sh` sebelum selesai mendiagnosis.

## Skenario: "Jatah voucher saya sudah habis, kok bisa dapat lagi?"
- **Prasyarat:** kedua instance hidup dan `J3` sudah lulus.
- **Sabotase (perintah):** tim promosi memuat data kampanye baru. Jalankan seluruh blok sekaligus, karena
  jatah berlaku satu menit.
  ```
  for i in 1 2 3 4 5 6; do curl -s -w ' %{http_code}\n' -X POST -H 'X-User: nina' $S1/api/voucher; done
  sh $A/rusak.sh 1
  for i in 1 2 3; do curl -s -w ' %{http_code}\n' -X POST -H 'X-User: nina' $S1/api/voucher; done
  pm -tAc "SELECT count(*) FROM klaim WHERE pembeli = 'nina' AND dibuat > now() - interval '1 minute'"
  ```
  Beri tahu mentee: "Kode tidak diubah. Jelaskan mengapa Nina mendapat voucher lagi."
- **Gejala:** lima `berhasil 200`, satu `jatah habis 429`, lalu sesudah data promosi dimuat tiga `berhasil 200`
  lagi. Jumlah klaim dalam satu menit menjadi `8`.
- **Petunjuk 1 (penuntun):** Di mana aplikasi mengingat bahwa Nina sudah lima kali? Apakah ingatan itu masih
  utuh?
- **Petunjuk 2 (arah):** Bandingkan `rc CONFIG GET 'maxmemory*'` dan `rc INFO stats` (baris `evicted_keys`)
  dengan yang Anda pelajari tentang memori Redis.
- **Akar masalah:** Redis diberi batas memori kecil dengan `allkeys-lru`. Saat data promosi masuk, Redis
  membuang kunci yang paling lama tidak dipakai, termasuk hitungan jatah. Kunci yang hilang dibaca sebagai nol.
  Data yang menjaga aturan diperlakukan seperti salinan sementara. `volatile-lru` juga tidak cukup, karena
  hitungan jatah dan data promosi sama-sama memiliki TTL.
- **Perbaikan benar:** beri memori yang cukup dan jangan izinkan Redis membuang hitungan jatah
  (`noeviction`), atau pisahkan data penjaga aturan ke Redis lain dari cache. Buktikan:
  ```
  rc CONFIG SET maxmemory 32mb
  rc CONFIG SET maxmemory-policy noeviction
  for i in 1 2 3 4 5 6; do curl -s -w ' %{http_code}\n' -X POST -H 'X-User: oki' $S1/api/voucher; done
  rc EVAL "for i=20001,30000 do redis.call('SET','promo:'..i,string.rep('x',200),'EX',600) end return 1" 0
  curl -s -w ' %{http_code}\n' -X POST -H 'X-User: oki' $S1/api/voucher
  ```
  Baris terakhir menjawab `jatah habis 429`. Harganya: bila memori penuh, penulisan baru ditolak, sehingga
  memori perlu dipantau. **Bukan perbaikan:** menghentikan promosi selamanya, atau menaikkan jatah.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih
  rc EVAL "for i=20001,30000 do redis.call('UNLINK','promo:'..i) end return 1" 0
  ```
- **Pertanyaan pencegahan:** "Kunci mana di Redis toko ini yang boleh hilang kapan saja, dan mana yang tidak?"
- **Catatan mentor:** bila mentee menyimpan hitungan jatah di database, gejala tidak muncul. Itu sah; minta ia
  menjelaskan mengapa, lalu kerjakan petunjuk di atas sebagai diskusi.
