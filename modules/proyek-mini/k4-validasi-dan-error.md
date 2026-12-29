# K4. Validasi dan error [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Input diperiksa di pintu masuk, aturan yang bergantung pada data diperiksa di service, dan database menjadi penahan terakhir. Kesalahan klien dijawab dengan status 4xx dan bentuk yang seragam.
- **Mekanisme:** Anotasi (`@NotNull`, `@NotBlank`, `@Size`, `@PositiveOrZero`, `@Min`) hanya diperiksa bila parameternya diberi `@Valid`. Handler mengubah exception menjadi Problem Details. `@Min` dan `@Size` menganggap `null` sah.
- **Analogi:** Satpam di gerbang, petugas loket, dan brankas. Berhenti di sini: satpam hanya memeriksa pintu yang ia jaga.
- **Contoh konkret:** Nama 32 karakter pada kolom 20 tanpa `@Size`: `500`; dengan `@Size`: `400` beserta nama field.
- **Salah kaprah umum:** (1) "Database sudah membatasi, jadi tidak perlu validasi." Klien menerima `500`. (2) "Menulis anotasi sudah cukup." Tanpa `@Valid` tidak diperiksa.
- **Pendalaman:** [S] validator kustom (4-07).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Field `diskon` boleh tidak dikirim, tetapi bila dikirim harus 0 sampai 50. Anotasi apa yang dipasang, dan apa akibatnya bila diberi `@NotNull` juga?
- **Pertanyaan varian:** "Email sudah terdaftar" diperiksa di anotasi DTO atau di service? Status apa?
- **Kriteria tuntas:** `@Min(0)`, `@Max(50)`, dan `@Valid` pada parameter; `@NotNull` akan menolak request sah yang tidak mengirim diskon. Varian: service (perlu data tersimpan), `409`, ditambah constraint unik.
- **Jawaban keliru yang lazim:** "Semua field harus `@NotNull`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sebelum tahap 4, apa jawaban aplikasi untuk buku berjudul 200 huruf?
- **Perintah:**
  ```
  api /api/buku -H "$J" -d "{\"judul\":\"$(printf 'a%.0s' $(seq 200))\",\"penulis\":\"A\",\"stok\":1}"
  grep -m1 'value too long' app.log
  ```
- **Hasil diharapkan:** Sebelum tahap 4: `500` dan log `value too long for type character varying(150)`. Sesudahnya: `400` dengan `errors` menyebut `judul`, dan `grep` tidak menemukan apa pun.
- **Gerbang 2:** Mentee membedakan kesalahan klien dan kesalahan server dari statusnya.
