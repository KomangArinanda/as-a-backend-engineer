# K5. Fan-out antar instance [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Jelaskan dulu: instance adalah satu salinan aplikasi yang sedang berjalan; load balancer (modul 8-02) membagi client ke beberapa instance.
- **Inti:** Fan-out adalah meneruskan satu kabar ke banyak penerima. Bila penerimanya terbagi di beberapa instance, instance butuh perantara bersama untuk saling memberi tahu.
- **Mekanisme:** Tiap instance hanya mengenal sambungan yang ia pegang sendiri. Dengan publish/subscribe (pub/sub), semua instance berlangganan satu saluran di Redis. Instance yang menerima kabar mengirimnya ke saluran (publish); Redis meneruskannya ke semua pelanggan (subscriber); tiap instance lalu mengirim ke client miliknya.
- **Analogi:** Pengeras suara pusat: satu pengumuman terdengar di semua ruangan, lalu guru di tiap ruangan menyampaikannya.
- **Salah kaprah umum:** (1) "Sticky session menyelesaikannya." Ia hanya membuat client selalu ke instance yang sama; kabar dari instance lain tetap tidak sampai. (2) "Redis pub/sub menyimpan pesan untuk yang belum hadir." Tidak.
- **Pendalaman:** [S] Bila pesan tidak boleh hilang, simpan riwayatnya (database, Redis Streams, atau Kafka) dan kirim ulang yang terlewat.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua instance saling berkabar lewat Redis. Redis mati selama satu menit, sedangkan kedua instance tetap hidup. Apa yang dialami pengguna, dan apa yang masih bisa berjalan?
- **Pertanyaan varian:** Apa yang berubah bila tiap kabar juga dicatat di database?
- **Kriteria tuntas:** Sambungan ke instance tetap terbuka, tetapi kabar baru tidak tersebar (dan pengirimannya bisa gagal). Kabar selama mati hilang dari pub/sub. Varian: sesudah pulih, instance atau client bisa mengambil yang terlewat dari database.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Anda mengumumkan sesuatu saat belum ada pendengar, lalu sekali lagi saat ada dua pendengar. Berapa penerima yang dilaporkan Redis pada masing-masing?
- **Perintah:**
  ```
  cd ~/labs/track8/8-04
  R="docker compose exec -T redis"
  $R redis-cli publish pengumuman halo
  $R timeout 6 redis-cli subscribe pengumuman > d1.txt &
  p1=$!
  $R timeout 6 redis-cli subscribe pengumuman > d2.txt &
  p2=$!
  sleep 2
  $R redis-cli publish pengumuman "toko buka"
  wait $p1 $p2
  cat d1.txt d2.txt
  ```
- **Hasil diharapkan:** `publish` pertama menjawab `0`, yang kedua `2`. `d1.txt` dan `d2.txt` sama-sama memuat `toko buka`, dan tidak ada yang memuat `halo`.
- **Gerbang 2:** Minta mentee menjelaskan ke mana perginya `halo`.
