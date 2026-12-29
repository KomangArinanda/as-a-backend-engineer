# K2. Server-Sent Events [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Server-Sent Events (SSE) adalah satu response yang sengaja tidak diakhiri. Server menulis kabar ke dalamnya kapan saja ada perubahan.
- **Mekanisme:** Client mengirim satu request. Server menjawab dengan jenis isi `text/event-stream` lalu menulis potongan teks. Satu kejadian terdiri atas baris seperti `id:`, `event:`, `data:` dan diakhiri baris kosong. Bila koneksi putus, browser menyambung lagi sendiri dan mengirim header `Last-Event-ID` berisi `id` terakhir yang ia terima; server yang harus membacanya dan mengirim yang terlewat.
- **Analogi:** Radio: sekali Anda menyetel saluran, penyiar berbicara kapan saja, Anda hanya mendengar.
- **Salah kaprah umum:** (1) "Kabar yang terlewat otomatis terkirim ulang." Browser hanya mengirim nomor terakhir; pengiriman ulang adalah tugas kode server. (2) "SSE bisa dipakai client untuk mengirim pesan." Arahnya satu, dari server ke client.
- **Pendalaman:** [S] Di Java (Spring), satu koneksi SSE diwakili objek `SseEmitter`. [B] Server perlu membuang emitter yang sudah selesai atau gagal.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Halaman pengumuman nilai memakai SSE. Seorang mahasiswa menutup laptopnya sepuluh menit, lalu membukanya lagi. Apa saja yang harus terjadi di client dan di server supaya nilai yang terbit selama itu tetap ia lihat?
- **Pertanyaan varian:** Bagaimana bila server baru saja dinyalakan ulang dan catatan nilainya hanya ada di memori?
- **Kriteria tuntas:** Browser menyambung ulang dan mengirim `Last-Event-ID`; server menyimpan riwayat bernomor dan mengirim kejadian sesudah nomor itu. Varian: riwayat di memori hilang, jadi perlu disimpan di tempat yang tahan lama.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Server latihan mengirim lima kejadian. Bila Anda menyambung dengan `Last-Event-ID: 3`, nomor berapa saja yang datang?
- **Perintah:**
  ```
  cd ~/labs/track8/8-04
  curl -s -i -N $D/api/demo/alir | jam
  curl -s -N -H 'Last-Event-ID: 3' $D/api/demo/alir
  ```
- **Hasil diharapkan:** Header memuat `Content-Type: text/event-stream`. Lima kejadian tiba bertahap, berselang kurang lebih 0,3 detik. Sambungan kedua hanya berisi `id: 4` dan `id: 5`. `-N` menyuruh `curl` menampilkan isi begitu tiba.
- **Gerbang 2:** Minta mentee menunjuk satu kejadian utuh dan menyebut arti tiap barisnya.
