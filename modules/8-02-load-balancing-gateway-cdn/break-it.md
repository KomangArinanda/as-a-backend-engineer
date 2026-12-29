# Break-it

Hanya di lab (laptop atau VPS). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas
mandiri sudah lolos review hasil dan fungsi bantu terdefinisi. Jangan beri tahu mentee isi `rusak.sh`
sebelum ia mendiagnosis. `rusak.sh` menyimpan konfigurasi mentee di `cadangan/`; `pulih` mengembalikannya.

## Skenario 1: "Pelanggan disuruh login berulang-ulang"
**Jelaskan dulu, sebelum sabotase:** *Login* adalah membuktikan siapa Anda. Sesudahnya, server memberi browser
sebuah catatan kecil bernama **cookie**, yang dikirim kembali pada setiap request. **Session** adalah catatan
"orang ini sudah login". Dalam `curl`, `-c jar` menyimpan cookie ke berkas `jar` dan `-b jar` mengirimnya.
Status `401` berarti "Anda belum login". **Memori** adalah tempat kerja sementara milik satu program.

- **Prasyarat:** lab berjalan, kedua instance `siap`.
- **Sabotase (perintah):**
  ```
  sh $A/rusak.sh 1
  rm -f jar
  curl -s -c jar -b jar -X POST "$G/api/login?nama=Sari"
  for i in 1 2 3 4 5 6; do curl -s -c jar -b jar -w '%{http_code}\n' $G/api/saya; done
  ```
  Beri tahu mentee: "Fitur login baru dirilis. Di laptop developer (satu instance) selalu berhasil."
- **Gejala:** login berhasil, lalu `/api/saya` bergantian `401` dan `200`.
- **Petunjuk 1 (penuntun):** Instance mana yang menjawab request yang gagal? Bandingkan dengan yang menerima login.
- **Petunjuk 2 (arah):** Buka `src/main/java/lab/idp/toko/SesiController.java` bersama-sama. Bacakan baris
  `getSession` sebagai "simpan catatan di memori program ini". Tanyakan: program yang mana?
- **Akar masalah:** session disimpan di memori satu instance; instance lain tidak mengenal cookie itu.
- **Perbaikan benar:** pindahkan keadaan sesi ke tempat yang dikenali semua instance. Contoh lab memakai
  cookie bertanda tangan: isi catatan dibawa oleh cookie, dan server menempelkan cap yang hanya bisa dibuat
  dengan kata rahasia (*secret*) yang dimiliki kedua instance. Penyimpanan session bersama juga benar.
  ```
  cp $A/perbaikan/SesiController.java src/main/java/lab/idp/toko/
  pasang
  rm -f jar
  curl -s -c jar -b jar -X POST "$G/api/login?nama=Sari"
  for i in 1 2 3 4 5 6; do curl -s -c jar -b jar -w '%{http_code}\n' $G/api/saya; done
  curl -s -X POST http://127.0.0.1:58821/admin/mati; sleep 2
  curl -s -b jar -w '%{http_code}\n' $G/api/saya
  ```
  Semua `200`, juga saat `app2` mati. **Bukan perbaikan:** `ip_hash` (sticky session). Gejalanya hilang,
  tetapi sesi tetap lenyap saat instance itu mati atau diganti saat deploy.
- **Pemulihan lab:**
  ```
  cp $A/java/SesiController.java src/main/java/lab/idp/toko/
  sh $A/rusak.sh pulih
  pasang
  ```
- **Pertanyaan pencegahan:** "Keadaan apa lagi di aplikasi Anda yang hanya ada di satu instance?"

## Skenario 2: "Satu instance mati, separuh pelanggan melihat error"
Status `502` berarti pengarah tidak mendapat jawaban yang benar dari instance.

- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):**
  ```
  sh $A/rusak.sh 2
  waktu 8
  ```
  Beri tahu mentee: "Kita punya dua instance justru supaya satu boleh mati. Mengapa pelanggan terdampak?"
- **Gejala:** `200` dan `502` bergantian, dan tidak pernah pulih sendiri.
- **Petunjuk 1 (penuntun):** Apa yang tertulis pada `upstream=` dan log error untuk request `502`?
  (`docker compose logs web --tail 10`)
- **Petunjuk 2 (arah):** Baca `nginx/conf.d/upstream.conf`. Apa yang dilakukan Nginx sesudah satu kegagalan?
- **Akar masalah:** `max_fails=0` mematikan penandaan instance gagal dan `proxy_next_upstream off` mematikan
  percobaan ulang, sehingga setiap giliran `app2` menjadi error.
- **Perbaikan benar:**
  ```
  sed -i 's/ max_fails=0//g; /proxy_next_upstream off;/d' nginx/conf.d/upstream.conf
  muat
  waktu 8
  ```
  Semua `200`, walaupun `app2` masih mati. **Bukan perbaikan:** hanya menyalakan ulang `app2`; kegagalan
  berikutnya berdampak sama. Menghapus `server app2` manual juga bukan mekanisme.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Bagaimana Anda tahu satu instance mati kalau failover menyembunyikannya?"
