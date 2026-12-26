# K6. Memilih alert yang bisa ditindaklanjuti [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Alert yang baik menandakan pengguna sedang terdampak, dan penerimanya tahu langkah
  pertama. Selain itu cukup jadi grafik.
- **Mekanisme:** Pilih gejala, bukan penyebab: rasio error, lama respons, pekerjaan menumpuk.
  Hitung **rasio** dalam satu jendela waktu, bukan angka mentah sejak start. Beri syarat jumlah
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
- **Pertanyaan:** Mana yang layak membangunkan orang: heap 80 persen, atau 10 persen pembayaran
  gagal selama lima menit? Kenapa?
- **Pertanyaan varian:** Jam tiga pagi ada 3 request dan 1 gagal. Aturan "error di atas 5 persen"
  berbunyi. Perbaiki aturannya.
- **Kriteria tuntas:** Pembayaran gagal, karena pengguna terdampak dan bisa ditindak. Varian:
  tambah jumlah sampel minimum atau perpanjang jendela, dan sebut siapa melakukan apa.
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
