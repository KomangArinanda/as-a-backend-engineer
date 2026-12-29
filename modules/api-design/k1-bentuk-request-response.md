# K1. Bentuk request dan response yang konsisten [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Semua endpoint memakai pola yang sama untuk nama field, amplop daftar, status, dan bentuk error, sehingga client cukup belajar sekali.
- **Mekanisme:** Satu benda dikembalikan sebagai objek; daftar dibungkus amplop (`data` plus informasi halaman) supaya bisa ditambah field tanpa merusak client; waktu ditulis ISO 8601 dengan zona; error memakai `application/problem+json` (4-07); `POST` yang membuat menjawab `201` dengan `Location`.
- **Analogi:** Formulir resmi kampus: letak isian sama di semua jurusan. Berhenti di sini: formulir kertas dibaca manusia yang bisa menebak, program tidak menebak.
- **Contoh konkret:** Endpoint daftar yang mengembalikan array telanjang tidak punya tempat untuk `totalData`; menambahkannya mengubah array menjadi objek dan client lama gagal membaca.
- **Salah kaprah umum:** (1) "Kalau gagal, jawab `200` dengan `success:false`." (2) "Entity database boleh langsung dikirim."
- **Pendalaman:** [S] Nama field dan bahasanya disepakati sekali untuk seluruh API.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Endpoint `GET /api/dosen` menjawab array telanjang, sedangkan `GET /api/ruang` menjawab `{"items":[...]}` dan error-nya `{"msg":"..."}`. Sebutkan dua perubahan yang Anda usulkan dan risiko menerapkannya bila client sudah dipakai.
- **Pertanyaan varian:** Rekan ingin peminjaman yang gagal karena ruang penuh dijawab `200` dengan `{"ok":false}`. Apa akibatnya bagi program pemanggil, dan apa usul Anda?
- **Kriteria tuntas:** Amplop yang sama dan error `problem+json` yang sama; mengubah bentuk yang sudah dipakai adalah perubahan yang merusak, sehingga perlu versi baru atau masa transisi. Varian: client menganggap berhasil karena statusnya `200`; pakai `409` dengan `detail`.
- **Jawaban keliru yang lazim:** "Langsung ganti saja, nanti client menyesuaikan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Status apa yang Anda perkirakan untuk `/api/pengumuman/999`, `/api/pengumuman/abc`, dan `POST` dengan judul kosong?
- **Perintah:**
  ```
  api /api/pengumuman/1
  api /api/pengumuman/999
  api /api/pengumuman/abc
  api /api/pengumuman -H "$J" -d '{"judul":" ","isi":"x","kategori":"AKADEMIK"}'
  api /api/pengumuman -i -H "$J" -d '{"judul":"Uji","isi":"x","kategori":"AKADEMIK"}'
  ```
- **Hasil diharapkan:** `200`; `404` dengan `detail` `Pengumuman 999 tidak ditemukan`; `400`; `400` dengan `detail` `Invalid request content.`; `201` dengan header `Location`.
- **Gerbang 2:** Mentee menyebut field yang sama pada ketiga jawaban gagal.
