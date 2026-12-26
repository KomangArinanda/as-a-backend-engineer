# K1. Actuator dan membatasi endpoint yang terbuka [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Actuator menambah endpoint untuk melihat isi aplikasi yang sedang jalan. Buka lewat web
  hanya yang dipakai.
- **Mekanisme:** `management.endpoints.web.exposure.include` menentukan endpoint mana yang punya
  URL. Bawaannya hanya `health`. Nilai di `env` disamarkan kecuali `show-values` diubah, dan
  `heapdump` tidak bisa diakses kecuali `access` dibuka. `management.server.port` memindahkan semua
  endpoint ke port terpisah yang tidak perlu kamu publish. `loggers` bukan hanya untuk membaca:
  `POST /actuator/loggers/ROOT` dengan `{"configuredLevel":"OFF"}` mematikan log saat jalan.
- **Analogi:** Panel servis di belakang mesin. Teknisi butuh, pembeli tidak. Kamu tidak memasang
  panelnya di depan.
- **Contoh konkret:** Hands-on: bandingkan bawaan, `*`, dan port terpisah.
- **Salah kaprah umum:** (1) "`include=*` di dev tidak apa-apa." Setelan dev sering ikut ke server.
  (2) "Nilainya disamarkan, jadi aman." `beans`, `mappings`, dan `configprops` tetap membocorkan
  struktur aplikasi. (3) "Reverse proxy sudah memblokir." Port yang dipublish bisa diakses langsung.
- **Pendalaman:** [S] `loggers` bisa mengubah level log saat jalan, jadi perlu otentikasi.
  [B] Mengamankan Actuator dengan Spring Security.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Server pemantau di mesin lain harus membaca metrik aplikasimu yang jalan di
  Compose. Temanmu mengusulkan `include=*` di port aplikasi yang sudah publik. Apa rancanganmu?
- **Pertanyaan varian:** `health` memang harus publik. Rekanmu memasang
  `management.endpoint.health.show-details=always` supaya gampang men-debug. Apa yang jadi bisa
  dipelajari orang luar?
- **Kriteria tuntas:** Hanya `health,metrics` yang dibuka; port management terpisah yang cuma bisa
  dijangkau dari jaringan internal (dipublish ke alamat internal atau dibatasi firewall), ditambah
  otentikasi; port publik tidak melayani Actuator. "Tidak dipublish sama sekali" tidak cukup karena
  pemantaunya ada di mesin lain. Varian: komponen apa saja yang dipakai (misalnya database, beserta
  detailnya) dan mana yang sedang rusak. Kembalikan ke bawaan (atau `when-authorized`).
- **Jawaban keliru yang lazim:** "Matikan saja Actuator." Healthcheck jadi tidak punya sumber.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan `include=*` saja, apakah password database terlihat
  di `/actuator/env`? Bagaimana dengan `/actuator/heapdump`?
- **Perintah:**
  ```
  cd ~/labs/spring/6-04
  nyala
  api /actuator; api /actuator/env
  nyala '--management.endpoints.web.exposure.include=*'
  curl -s localhost:58642/actuator | grep -o '"[a-z]*":{"href"' | cut -d'"' -f2 | tr '\n' ' '; echo
  api /actuator/env/SPRING_DATASOURCE_PASSWORD | grep -o '"value":"[^"]*"' | head -n1
  curl -s -o /dev/null -w 'heapdump %{http_code}\n' localhost:58642/actuator/heapdump
  nyala --management.server.port=58643
  curl -s -o /dev/null -w 'port app %{http_code}\n' localhost:58642/actuator/health
  curl -s -w '  <- port management\n' localhost:58643/actuator/health
  mati
  ```
- **Hasil diharapkan:** Bawaan: daftar link hanya berisi `health`, dan `env` menjawab `404`. Dengan
  `*`: muncul antara lain `beans`, `env`, `configprops`, `loggers`, `metrics`, `threaddump`; password
  tampil sebagai `******`; `heapdump 404`. Dengan port terpisah: `port app 404`, dan port
  management menjawab `"status":"UP"`.
- **Gerbang 2:** Minta mentee menyebut endpoint mana yang benar-benar ia butuhkan dan siapa yang
  boleh mengaksesnya.
