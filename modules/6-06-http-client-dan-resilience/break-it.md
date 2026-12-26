# Break-it

Hanya di lab (laptop atau VPS). Jalankan skill `preflight` (kategori Break-it) dulu. Pastikan tugas
mandiri sudah lolos review hasil dan fungsi dari Persiapan terdefinisi. Jangan beri tahu mentee isi
berkas sabotase sebelum dia mendiagnosis.

Kedua skenario jalan di salinan terpisah `~/labs/spring/6-06-breakit`, jadi kodemu tidak tersentuh.
Siapkan sekali:

```
cd ~/labs/spring/6-06 && mati; stubmati
B=~/labs/spring/6-06-breakit; J=src/main/java/lab/idp/bayar; mkdir -p $B/$J $B/src/main/resources
cp -R mvnw .mvn pom.xml cp.txt Stub.java .env $B/
cp $A/awal/java/*.java $A/breakit/BayarApplication.java $B/$J/
cp $A/awal/application.properties $A/awal/schema.sql $B/src/main/resources/
cd $B
```

## Skenario 1: "Gateway lambat, halaman lain ikut mati"
- **Prasyarat:** salinan di atas siap.
- **Sabotase (perintah):** thread server dibuat 4 supaya cepat terlihat.
  ```
  stub && atur delayMs=20000
  nyala --server.tomcat.threads.max=4 --server.tomcat.threads.min-spare=4
  P=; for i in 1 2 3 4; do curl -s -o /dev/null -X POST "localhost:58660/orders/s1-$i-$$/pay?amount=100" & P="$P $!"; done
  sleep 2
  curl -s -m 3 -o /dev/null -w 'ping %{http_code}\n' localhost:58660/ping
  ```
  Beri tahu mentee: "Endpoint ping tidak memanggil siapa pun. Kenapa ia tidak menjawab?"
- **Gejala:** `ping 000`.
- **Petunjuk 1 (penuntun):** Siapa yang seharusnya mengerjakan request ping, dan mereka sedang apa?
- **Petunjuk 2 (arah):** `jcmd $APP Thread.print | grep -c 'PaymentGateway.charge'`
- **Akar masalah:** tidak ada read timeout. Keempat thread menunggu gateway (hitungannya `4`), request
  lain antre.
- **Perbaikan benar:**
  ```
  wait $P
  printf 'spring.http.clients.connect-timeout=500ms\nspring.http.clients.read-timeout=1s\n' >> src/main/resources/application.properties
  nyala --server.tomcat.threads.max=4 --server.tomcat.threads.min-spare=4
  P=; for i in 1 2 3 4; do curl -s -o /dev/null -X POST "localhost:58660/orders/s1b-$i-$$/pay?amount=100" & P="$P $!"; done
  sleep 2
  curl -s -m 3 -o /dev/null -w 'ping %{http_code}\n' localhost:58660/ping
  wait $P
  ```
  Hasilnya `ping 200`. Endpoint bayar masih menjawab `500` (belum ada fallback), tetapi tidak lagi
  menyandera thread. **Bukan perbaikan:** menambah thread. Ia hanya menunda habisnya.
- **Pemulihan lab:**
  ```
  mati; stubmati
  ```
- **Pertanyaan pencegahan:** "Panggilan keluar mana di proyekmu yang belum punya batas waktu?"

## Skenario 2: "Pelanggan tertagih tiga kali"
- **Prasyarat:** salinan di atas, skenario 1 sudah diperbaiki (read timeout terpasang).
- **Sabotase (perintah):**
  ```
  cp $A/breakit/PaymentGateway.java $J/ && touch $J/PaymentGateway.java
  stub && atur delayMs=3000
  nyala
  curl -s -o /dev/null -w 'bayar %{http_code}\n' -X POST "localhost:58660/orders/s2-$$/pay?amount=100"
  sleep 3; hitung
  ```
  Beri tahu mentee: "Pelanggan menekan bayar sekali. Rekeningnya terpotong berkali-kali. Buktikan
  kenapa."
- **Gejala:** `bayar 500`, `panggilan=3 tagihan=3`.
- **Petunjuk 1 (penuntun):** Saat read timeout terjadi, apa yang sudah dilakukan gateway?
- **Petunjuk 2 (arah):** Baca `stub.log`. Apa isi `key` di tiap percobaan?
- **Akar masalah:** retry pada `POST` tanpa idempotency key. Tiap percobaan dianggap tagihan baru.
- **Perbaikan benar:** satu key yang tetap per order. Di salinan ini cukup pakai id order; di
  solusimu key disimpan di database.
  ```
  sed -i.bak 's#uri("/charges")#uri("/charges").header("Idempotency-Key", orderId)#' $J/PaymentGateway.java
  touch $J/PaymentGateway.java
  kosong; atur delayMs=3000
  nyala
  curl -s -o /dev/null -w 'bayar %{http_code}\n' -X POST "localhost:58660/orders/s2b-$$/pay?amount=100"
  sleep 3; hitung
  ```
  Hasilnya `panggilan=3 tagihan=1`. **Bukan perbaikan:** membuat key acak baru di dalam method yang
  di-retry, atau hanya memperpanjang timeout.
- **Pemulihan lab:**
  ```
  mati; stubmati; cd ~/labs/spring/6-06
  ```
  Folder `6-06-breakit` boleh kamu hapus kalau sudah selesai.
- **Pertanyaan pencegahan:** "Sebelum memasang retry, pertanyaan apa yang harus dijawab dulu?"
