# K4. Kapan memakai yang mana [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Pilih berdasarkan siapa klienmu, seberapa beragam kebutuhannya, dan apa yang harus dijalankan di antara klien dan server. Satu sistem boleh memakai lebih dari satu gaya.
- **Mekanisme:** REST memakai semantik HTTP, sehingga cache dan alat umum langsung bekerja. gRPC memberi kontrak ketat dan pesan ringkas, tetapi butuh HTTP/2 dan kode hasil generate. GraphQL memberi klien kendali atas bentuk, tetapi server harus membatasi biaya query dan cache HTTP tidak otomatis.
- **Analogi:** Seperti memilih kendaraan: bus kota, truk barang, atau mobil sewaan. Muatan dan jalannya yang menentukan.
- **Salah kaprah umum:** (1) "Yang paling baru paling cepat." Ukur layar dan beban Anda. (2) "GraphQL menghapus masalah over-fetching di seluruh sistem." Ia mengurangi byte ke klien, bukan otomatis kerja server.
- **Pendalaman:** [S] API gateway yang menerjemahkan antar gaya. [B] Persisted query dan cache untuk GraphQL.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Layanan A harus mengirim video 500 MB ke layanan B. Keduanya sudah memakai gRPC. Apakah satu panggilan unary dengan field `bytes` cocok? Apa alternatifnya?
- **Pertanyaan varian:** Tim tiga orang membuat satu aplikasi web dengan tiga layar dan satu API. Perlukah GraphQL?
- **Kriteria tuntas:** Unary menahan seluruh pesan di memori dan melampaui batas ukuran pesan bawaan; pakai streaming per potongan, atau unggah ke object storage dan kirim referensinya. Varian: umumnya tidak; REST dengan bentuk per layar lebih sederhana, kecuali kebutuhan klien memang beragam dan sering berubah; sebutkan biayanya.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk data layar yang sama, urutkan REST, gRPC, dan GraphQL dari byte terkecil. Bisakah `GET` biasa dipakai pada `/graphql`, dan bisakah port gRPC dipanggil dengan HTTP/1.1?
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
- **Gerbang 2:** Minta mentee memilih gaya untuk API publik, panggilan antarlayanan internal, dan aplikasi mobile, dengan satu biaya untuk tiap pilihan.
