# K6. Status Code [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Status code adalah angka tiga digit di baris pertama response yang merangkum hasil request. Digit pertama menunjukkan kelompoknya.
- **Mekanisme:** `2xx` berhasil, `3xx` perlu tindakan lanjutan (biasanya pindah alamat), `4xx` request dari client bermasalah, `5xx` server gagal mengolah. Program membaca angka ini tanpa harus memahami kalimat di body. Angkanya ditentukan oleh kode server.
- **Analogi:** Stempel pada berkas dari loket: "diterima", "kurang lengkap", "sistem kami bermasalah". Analogi berhenti di sini: angka HTTP sudah disepakati bersama.
- **Contoh konkret:** `200 OK`, `404 Not Found`, `405 Method Not Allowed`, `500 Internal Server Error`.
- **Salah kaprah umum:** (1) "Ada response berarti berhasil." (2) "404 berarti servernya mati." Server hidup; yang tidak ada adalah hal yang diminta.
- **Pendalaman:** [S] Contoh lain: `201 Created`, `301 Moved Permanently`, `401 Unauthorized`, `403 Forbidden`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah aplikasi menampilkan "Pendaftaran berhasil" setiap kali server memberi jawaban apa pun. Mahasiswa dengan data salah melihat tulisan itu, padahal tidak terdaftar. Apa yang keliru, dan apa yang seharusnya diperiksa?
- **Pertanyaan varian:** Sebuah server menjawab `500` setiap kali pengguna salah mengetik path. Tepatkah pilihan itu? Apa akibatnya bagi orang yang menyelidiki?
- **Kriteria tuntas:** Aplikasi menganggap adanya response sebagai berhasil; harus memeriksa status code, `2xx` untuk berhasil dan `4xx` untuk data yang salah. Varian: tidak tepat, seharusnya `404`; `500` membuat orang mencari kerusakan di server.
- **Jawaban keliru yang lazim:** "Kalau server menjawab, berarti sudah tersimpan."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah server gagal pada `/rusak`, apakah server masih menjawab `/`?
- **Perintah:**
  ```
  curl -i http://127.0.0.1:58105/rusak
  curl -i http://127.0.0.1:58105/
  curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:58105/tidak-ada
  ```
- **Hasil diharapkan:** `500 Internal Server Error` dan `Terjadi kesalahan di server.`; Terminal A mencatat `Kesalahan: java.lang.ArithmeticException: / by zero`. Server tetap menjawab `/` dengan `200`. Perintah terakhir hanya mencetak `404` (`-s` diam, `-o /dev/null` membuang isi, `-w` mencetak angka status).
- **Gerbang 2:** Mentee menjelaskan kelompok `4xx` dan `5xx` dengan contoh dari terminalnya.
