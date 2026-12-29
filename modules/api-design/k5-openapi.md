# K5. Dokumentasi OpenAPI [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** OpenAPI adalah berkas terstruktur yang menjelaskan endpoint, parameter, bentuk data, dan status. Library dapat membuatnya dari kode.
- **Mekanisme:** Library `springdoc` membaca controller dan DTO saat aplikasi berjalan lalu menyajikan `/v3/api-docs` dan halaman `/swagger-ui.html`. Yang tidak terlihat dari tipe (maksud endpoint, status gagal) harus Anda tulis dengan anotasi.
- **Analogi:** Daftar menu yang dicetak dari isi dapur. Berhenti di sini: dapur tahu bahannya, belum tentu tahu cerita tiap hidangan.
- **Contoh konkret:** Dokumen otomatis menulis `200` untuk `POST` yang sebenarnya menjawab `201`.
- **Salah kaprah umum:** (1) "Dokumen otomatis pasti benar." (2) "Swagger UI boleh terbuka untuk siapa saja di production."
- **Pendalaman:** [S] Simpan `openapi.json` di repository agar perubahan kontrak terlihat saat review.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Berkas `openapi.json` disimpan sekali di awal proyek dan tidak pernah diperbarui. Tim lain membuat client dari berkas itu. Apa risikonya, dan kebiasaan apa yang Anda usulkan?
- **Pertanyaan varian:** Client dibuat otomatis dari dokumen. Rekan mengubah nama field di DTO tanpa memberi tahu. Bagaimana berkas dokumen yang disimpan membantu menangkapnya?
- **Kriteria tuntas:** Client dibuat dari kontrak usang sehingga gagal di runtime; ambil ulang berkas pada tiap perubahan kontrak dan tinjau diff-nya (bisa diotomatisasi). Varian: diff menampilkan field yang berganti nama saat review.
- **Jawaban keliru yang lazim:** "Dokumen otomatis tidak bisa salah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa jawaban `/v3/api-docs` sebelum library ditambahkan?
- **Perintah:**
  ```
  curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8640/v3/api-docs
  ```
- **Hasil diharapkan:** `404`, karena belum ada yang membuat dokumen itu.
- **Gerbang 2:** Mentee menyebut siapa pembaca dokumen ini.
