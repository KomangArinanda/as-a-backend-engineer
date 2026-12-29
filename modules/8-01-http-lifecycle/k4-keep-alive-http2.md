# K4. Keep-alive dan HTTP/2 [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Membuka koneksi itu mahal, jadi HTTP memakainya ulang (keep-alive), dan HTTP/2 mengirim banyak request sekaligus di satu koneksi.
- **Mekanisme:** HTTP/1.1 menjaga koneksi terbuka secara default, tetapi satu koneksi melayani satu response pada satu waktu, sehingga paralel memerlukan beberapa koneksi. HTTP/2 membagi koneksi menjadi banyak stream (multiplexing) dan memampatkan header. Server menutup koneksi menganggur setelah batas tertentu.
- **Analogi:** Menelepon sekali lalu menanyakan sepuluh hal, bukan menutup dan menelepon lagi tiap pertanyaan. HTTP/2 seperti beberapa percakapan bernomor di satu saluran.
- **Salah kaprah umum:** (1) "HTTP/2 membuat server lebih cepat." Waktu proses server tidak berubah. (2) "Keep-alive sama dengan keepalive TCP." Yang satu memakai ulang koneksi HTTP, yang lain hanya memeriksa koneksi masih hidup.
- **Pendalaman:** [S] Head-of-line blocking di tingkat TCP. [B] HTTP/3.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah load balancer membagi koneksi, bukan request. Sesudah instance baru ditambahkan, hampir semua trafik HTTP/2 tetap ke instance lama. Mengapa, dan apa pilihannya?
- **Pertanyaan varian:** Sebuah proxy menutup koneksi yang menganggur 5 detik. Klien dengan connection pool sesekali mendapat `connection reset` pada request pertama sesudah diam. Mengapa?
- **Kriteria tuntas:** Koneksi panjang yang sudah ada tidak pindah; pilihan: membagi per request (load balancer lapisan 7), membatasi umur koneksi atau jumlah request per koneksi. Varian: klien memakai koneksi tepat ketika atau sesudah proxy menutupnya; idle timeout klien dibuat lebih pendek daripada proxy, dan ulang hanya request yang aman.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk enam request 300ms yang dikirim paralel, seberapa jauh selisih waktu total HTTP/1.1 dan HTTP/2? Mengapa?
- **Perintah:**
  ```
  cd ~/labs/track8/8-01
  jarak 50ms; beban; dekat
  for v in --http1.1 --http2; do
    echo "== $v"
    k $v -Z -o /dev/null -w '%{num_connects} %{time_total}\n' 'https://toko.lab/api/lambat?ms=300&n=[1-6]'
    docker compose logs web --no-log-prefix --tail 6
  done
  ```
- **Hasil diharapkan:** `koneksi-baru=1` untuk 10 request; dengan `--http1.1` kolom `conn=` berisi enam nomor berbeda, dengan `--http2` satu nomor yang sama dengan `ke=1` sampai `ke=6` (urutan baris bisa acak). Selisih waktu kedua protokol kecil (masing-masing kurang lebih 0.3 sampai 0.4 detik): HTTP/1.1 juga paralel, tetapi dengan enam koneksi.
- **Gerbang 2:** Minta mentee membaca `conn=` dan `ke=` dan menyimpulkan mana yang dipakai ulang.
