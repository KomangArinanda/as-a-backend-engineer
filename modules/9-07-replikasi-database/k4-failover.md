# K4. Failover dan promosi manual [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Ketua panitia sakit. Wakilnya tahu semua rencana, tetapi
  selama belum ditunjuk, ia tidak berani memutuskan apa pun.
- **Inti:** Bila primary mati, replica bisa *dipromosikan* menjadi primary baru.
  Aplikasi lalu harus diarahkan ke server itu. Seluruh perpindahan disebut
  *failover*.
- **Istilah:** *promote* (mengubah replica menjadi server yang menerima tulisan),
  *failover*, *split brain* (dua server sama-sama merasa primary).
- **Analogi:** Wakil ketua diangkat menjadi ketua. Analogi berhenti di sini:
  dua ketua manusia bisa berunding, dua primary tidak menggabungkan datanya.
- **Mekanisme:**
  1. Pastikan primary lama benar-benar mati atau diisolasi.
  2. `select pg_promote()` di replica.
  3. Arahkan tulisan aplikasi ke server baru.
  4. Periksa data dan log.
- **Contoh konkret:** Break-it skenario 2.
- **Salah kaprah umum:** "Replica otomatis mengambil alih." "Primary lama boleh
  langsung dinyalakan dan dipakai lagi."
- **Rangkuman:** matikan yang lama; promosikan; pindahkan aplikasi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Promosi berhasil dan aplikasi sudah menulis ke server baru. Apakah pekerjaan selesai? Risiko apa yang sekarang ada?
- **Pertanyaan varian:** Aplikasi menghubungi database lewat satu nama tetap, bukan alamat server tertentu. Apa keuntungannya saat failover?
- **Kriteria tuntas:** Belum; tidak ada replica lagi, jadi kegagalan berikutnya tidak punya cadangan. Perlu membuat replica baru. Varian: cukup mengubah tujuan nama itu, aplikasi tidak perlu disunting.
- **Jawaban keliru yang lazim:** "Selesai, sudah ada primary."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila yang mati adalah replica, apakah primary masih menerima pesanan?
- **Perintah:**
  ```
  docker compose stop replica
  pp -c "insert into pesanan (pemesan, menu_id) values ('Rudi', 2)"
  pp -Atc "select count(*) from pg_stat_replication"
  docker compose up -d --wait replica
  pr -Atc "select count(*) from pesanan where pemesan = 'Rudi'"
  ```
- **Hasil diharapkan:** Sisipan berhasil, jumlah replica tersambung `0`. Sesudah replica menyala, ia menghitung `1`.
- **Gerbang 2:** Pada mode async, primary tidak bergantung pada replica. Di lab ini data replica di memori, jadi ia menyalin ulang dari awal saat menyala.
