# K4. Kapan memakai yang mana [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pilih berdasarkan siapa pemanggilnya, seberapa beragam kebutuhannya, apa yang ada di antara klien dan server, dan biaya yang sanggup dibayar. Satu sistem boleh memakai lebih dari satu gaya.
- **Mekanisme:** REST mudah dipakai siapa saja dan jawabannya bisa disimpan sementara (cache). gRPC ketat dan ringkas, tetapi pemanggil perlu `.proto` dan HTTP/2. GraphQL lentur bagi klien, tetapi server perlu membatasi berat query, dan cache berdasarkan alamat tidak langsung bekerja.
- **Analogi:** Memilih sepeda, motor, atau mobil: tergantung tujuan dan muatan. Batasnya: satu sistem bisa memakai ketiganya sekaligus.
- **Salah kaprah umum:** (1) "Yang paling baru paling baik." Lihat kebutuhan. (2) "Jawaban kecil berarti server ringan." Belum tentu.
- **Pendalaman:** [S] API gateway yang menerjemahkan antar gaya. [B] Persisted query.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi jadwal kelas Anda hanya punya satu layar dan dibuat satu orang. Teman menyarankan GraphQL "supaya cukup satu request". Bagaimana Anda menanggapinya?
- **Pertanyaan varian:** Setahun kemudian aplikasi itu punya delapan layar dengan isi berbeda dan dipakai tiga tim. Dari empat pertanyaan pemilihan, mana yang jawabannya berubah, dan apa akibatnya pada pilihan Anda?
- **Kriteria tuntas:** Satu request bisa dicapai dengan satu alamat REST yang dirancang untuk layar itu; GraphQL menambah schema, resolver, dan pembatasan query yang belum dibutuhkan. Varian: keragaman kebutuhan dan pemanggil berubah; GraphQL atau alamat per layar layak dipertimbangkan, dengan biaya disebut dan hasil diukur.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk data layar yang sama, urutkan REST, gRPC, dan GraphQL dari byte terkecil. Bisakah `GET` biasa dipakai pada `/graphql`, dan bisakah port gRPC dipanggil dengan HTTP/1.1?
- **Sebelum perintah:** tiga cara meminta data layar yang sama, lalu dua percobaan: mengirim `GET` ke alamat GraphQL, dan berbicara HTTP/1.1 (versi lama) ke port gRPC. `-o /dev/null` berarti isi jawaban dibuang; `-w` menampilkan ringkasan.
- **Perintah:**
  ```
  cd ~/labs/track8/8-03
  sh $A/rest.sh
  rpc -o /dev/null -w 'grpc     panggilan=1 byte=%{size_download}\n'
  curl -s -o /dev/null -w 'graphql  panggilan=1 byte=%{size_download}\n' -H 'content-type: application/json' -d "{\"query\":\"$LAYAR\"}" $B/graphql
  curl -s -o /dev/null -w 'GET /graphql status=%{http_code}\n' $B/graphql
  curl -s --http1.1 -o /dev/null -w 'gRPC lewat HTTP/1.1 status=%{http_code}\n' http://127.0.0.1:58831/ || echo ditolak
  ```
- **Hasil diharapkan:** `rest` 15 panggilan 3501 byte, `grpc` 1 panggilan 337 byte, `graphql` 1 panggilan 1086 byte (hanya body, tanpa header); `GET /graphql status=405`; baris terakhir `status=000` lalu `ditolak`.
- **Gerbang 2:** Minta mentee memilih gaya untuk API publik, panggilan antarprogram milik satu tim, dan aplikasi ponsel dengan banyak layar, dengan satu biaya untuk tiap pilihan.
