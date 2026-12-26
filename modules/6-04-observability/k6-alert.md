# K6. Memilih alert yang bisa ditindaklanjuti [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Alert yang baik menandakan pengguna sedang terdampak, dan penerimanya tahu langkah
  pertama. Selain itu cukup jadi grafik.
- **Mekanisme:** Pilih gejala, bukan penyebab: rasio error, lama respons, pekerjaan menumpuk.
  Hitung **rasio** dalam satu jendela waktu, bukan angka mentah sejak start (di uji: 15 gagal dari
  30 request terbaca 50% per jendela, tetapi 1% dari total 1030). Beri syarat jumlah
  sampel minimum supaya 1 error dari 2 request tidak membangunkan orang. Tiap alert punya ambang,
  jendela, pemilik, dan langkah pertama. Tanpa server monitoring pun aturannya bisa diuji dengan
  membaca `/actuator/metrics` dua kali.
- **Analogi:** Alarm asap berbunyi saat ada asap, bukan tiap kompor dinyalakan.
- **Contoh konkret:** Hands-on: `aset/alert.sh`, rasio error 5xx pada `/pesanan`.
- **Salah kaprah umum:** (1) Alert "CPU tinggi" tanpa dampak ke pengguna. (2) Menghitung dari total
  sejak start, sehingga lonjakan baru tenggelam. (3) "Lebih banyak alert lebih aman." Yang sering
  palsu akan diabaikan.
- **Pendalaman:** [S] SLI, SLO, dan error budget. [B] Alert multi-jendela di server monitoring.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Alert antrean email berbunyi kalau "antrean lebih dari 1000". Pekerjanya berhenti
  jam dua pagi, dan sampai jam tujuh hanya 40 email masuk. Di siang hari, sesudah promo, antrean
  biasa mencapai 5000 lalu habis dalam dua menit. Nilai aturan itu dan perbaiki.
- **Pertanyaan varian:** Aturanmu: rasio error di atas 5 persen, minimal 20 request per 5 menit.
  Tengah malam hanya ada 4 request per 5 menit dan semuanya gagal sejak jam satu. Apa yang terjadi,
  dan bagaimana menutup celahnya?
- **Kriteria tuntas:** Aturan itu diam saat pekerja mati (40 tidak pernah lewat 1000) dan palsu saat
  promo yang sehat. Ukur gejalanya: umur pesan tertua, atau tidak ada yang terkirim padahal antrean
  berisi, dengan ambang, jendela, pemilik, dan langkah pertama.
  Varian: tidak pernah bunyi karena sampel tidak cukup; tambah aturan kedua (misalnya gagal
  berturut-turut, jendela lebih panjang, atau request uji berkala) tanpa sekadar membuang sampel
  minimum.
- **Jawaban keliru yang lazim:** "Heap 80 persen, supaya sempat mencegah." Heap naik turun itu
  normal.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Jendela pertama 30 request sukses. Jendela kedua 25 sukses
  dan 5 gagal. Kapan alert berbunyi, dan berapa rasionya?
- **Perintah:**
  ```
  cd ~/labs/spring/6-04
  nyala --management.endpoints.web.exposure.include=health,metrics
  beban() { sleep 2; for i in $(seq $1); do curl -s -o /dev/null -H 'Content-Type: application/json' -d "{\"metode\":\"qris\",\"total\":$2}" localhost:58642/pesanan; done; }
  beban 1 10
  beban 30 10 & B=$!; sh $A/alert.sh http://localhost:58642 12; wait $B
  { beban 25 10; beban 5 13; } & B=$!; sh $A/alert.sh http://localhost:58642 18; wait $B
  mati
  ```
- **Hasil diharapkan:** `request=30 error=0 rasio=0% alert=diam`, lalu
  `request=30 error=5 rasio=16% alert=BUNYI`. Di mesin lambat jumlah `request` bisa kurang dari 30;
  perpanjang jendelanya.
- **Gerbang 2:** Minta mentee menulis satu alert untuk lab ini: ambang, jendela, pemilik, dan
  langkah pertama.
