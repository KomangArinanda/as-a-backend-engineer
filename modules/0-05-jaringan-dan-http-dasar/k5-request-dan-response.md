# K5. Request dan Response HTTP [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** HTTP adalah aturan bentuk percakapan antara client dan server web. Client mengirim request; server membalas satu response.
- **Mekanisme:** Request berisi baris pertama (method, path, versi HTTP), header (keterangan berbentuk `Nama: nilai`), baris kosong, dan kadang body (isi). Response berisi baris status, header, baris kosong, dan body. `GET` berarti meminta data; `POST` berarti mengirim data untuk diolah. Header `Content-Type` menyebut jenis isi.
- **Analogi:** Formulir layanan kampus: jenis permohonan, hal yang diminta, keterangan tambahan, dan lampiran. Jawabannya berformat tetap pula. Analogi berhenti di sini: server tidak menebak isian yang keliru.
- **Contoh konkret:** `GET /info HTTP/1.1` dijawab `HTTP/1.1 200 OK` beserta isi.
- **Salah kaprah umum:** (1) "Seluruh URL ditulis di baris pertama request." Nama dan port dipakai untuk menyambung; path masuk ke baris pertama. (2) "Isi response selalu halaman web."
- **Pendalaman:** [S] Method lain: `PUT`, `PATCH`, `DELETE`. Dibahas di modul 4-06. TODO(verify): tampilan browser pada studi kasus halaman (`text/plain` dibanding `text/html`) tidak dijalankan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda dan teman membuka path yang sama di server yang sama, Anda lewat browser dan teman lewat `curl`. Dari bagian mana server dapat mengetahui program pengirimnya, dan bagian mana dari kedua request yang sama?
- **Pertanyaan varian:** Aplikasi pendaftaran seminar mengirim nama peserta ke server. Method apa yang wajar, dan di bagian mana dari request nama itu berada?
- **Kriteria tuntas:** Header `User-Agent` membedakan; method dan path (baris pertama) sama. Varian: `POST`, di body.
- **Jawaban keliru yang lazim:** "Server tahu dari nama yang diketik di alamat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila Anda menambahkan `-X POST`, bagian mana dari baris pertama request yang berubah, dan apakah server latihan menerimanya?
- **Perintah:**
  ```
  curl -v http://127.0.0.1:58105/info
  curl -i -X POST http://127.0.0.1:58105/info
  ```
- **Hasil diharapkan:** Perintah pertama: baris `>` dikirim (`GET /info HTTP/1.1`, `Host:`, `User-Agent:`, `Accept:`), baris `<` diterima (`HTTP/1.1 200 OK`, `Content-type: text/plain; charset=utf-8`, `Content-length`). Perintah kedua: `HTTP/1.1 405 Method Not Allowed` dan `Server ini hanya melayani GET.`
- **Gerbang 2:** Mentee memisahkan baris status, header, dan body.
