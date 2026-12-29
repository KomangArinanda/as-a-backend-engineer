# K1. Polling dan long polling [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Mulai dari kantin di `index.md`. Jelaskan client, server, request, dan response sebelum istilah berikutnya.
- **Inti:** Dalam HTTP, aturan bicara yang dipakai browser dan server, client selalu bertanya dulu. Polling berarti bertanya berkala. Long polling berarti bertanya sekali lalu server menahan jawabannya sampai ada kabar.
- **Mekanisme:** Polling: request, jawaban langsung (sering sama dengan sebelumnya), tunggu beberapa detik, ulangi. Long polling: request, server menunggu; begitu ada perubahan ia menjawab, atau sesudah batas waktu menjawab "belum ada" (status `204`); client langsung bertanya lagi.
- **Analogi:** Polling: ke kasir tiap menit. Long polling: berdiri di kasir sampai dipanggil, dan kalau terlalu lama disuruh antre lagi.
- **Salah kaprah umum:** (1) "Long polling membuat server bisa memulai percakapan." Tidak, client tetap yang bertanya dulu. (2) "Polling selalu buruk." Untuk data yang jarang dibutuhkan cepat, polling paling sederhana dan cukup.
- **Pendalaman:** [S] Client mengirim nomor kabar terakhir yang sudah ia terima, supaya perubahan yang terjadi di sela dua request tidak hilang.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah aplikasi menampilkan menu kantin yang diganti sekali setiap pagi. Seorang teman ingin memakai long polling supaya "modern". Apa saran Anda dan alasannya?
- **Pertanyaan varian:** Bagaimana bila yang ditampilkan adalah sisa porsi yang berubah tiap beberapa detik saat jam makan?
- **Kriteria tuntas:** Menu harian cukup diambil saat halaman dibuka atau polling yang sangat jarang; menahan koneksi seharian tidak memberi manfaat. Untuk sisa porsi, kabar cepat bernilai, jadi long polling atau cara dorong di konsep berikutnya masuk akal. Jawaban menyebut seberapa sering data berubah dan seberapa cepat harus terlihat.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Kita menahan satu request, lalu 3 detik kemudian mengubah status. Sesudah kira-kira berapa detik request itu mendapat jawaban?
- **Perintah:**
  ```
  cd ~/labs/track8/8-04
  curl -s $D/api/pesanan/1; echo
  id=$(curl -s -X POST "$D/api/pesanan/1/status?s=DITERIMA" | tr -dc 0-9)
  curl -s -w ' %{http_code} %{time_total}\n' "$D/api/pesanan/1/tunggu?sesudah=$id"
  ( sleep 3; curl -s -o /dev/null -X POST "$D/api/pesanan/1/status?s=DIKEMAS" ) &
  curl -s -w ' %{http_code} %{time_total}\n' "$D/api/pesanan/1/tunggu?sesudah=$id"
  ```
- **Hasil diharapkan:** Baris pertama menampilkan status pesanan 1 (`MENUNGGU` bila belum pernah diubah) dan langsung muncul. Request `tunggu` pertama selesai sesudah kurang lebih 8 detik dengan `204` tanpa isi. Yang kedua selesai sesudah kurang lebih 3 detik dengan `200` dan status `DIKEMAS`.
- **Gerbang 2:** Minta mentee menunjukkan di keluaran mana "server belum punya kabar" dan mana "server punya kabar".
