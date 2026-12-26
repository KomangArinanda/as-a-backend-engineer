# Debrief

## Jelaskan balik
1. Kenapa `this.kirim()` tidak async, dan bagaimana memperbaikinya?
2. Urutan tumbuhnya pool, dan akibat antrean tanpa batas?
3. Apa yang dibawa `TaskDecorator`, dan kenapa harus memulihkan?
4. Dua setelan apa yang membuat antrean selamat saat shutdown, dan kapan tetap gagal?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Endpoint impor menerima 5.000 baris. Tiap baris diproses method `@Async` yang mengembalikan
  `CompletableFuture`, hasilnya tidak disimpan. Executor: core 4, max 4, antrean 100, `CallerRunsPolicy`.
  Sesudah perulangan, status impor ditulis SELESAI. Pengguna mengeluh: file besar sering timeout, dan ada
  baris yang tidak masuk padahal statusnya SELESAI." Jelaskan dua gejala itu dan rancang ulang.
- **Kriteria tuntas:** (1) Sesudah antrean penuh, thread request ikut memproses baris, jadi respons sangat
  lama. (2) Kegagalan tersimpan di future yang dibuang, dan SELESAI ditulis tanpa menunggu atau memeriksa hasil.
  (3) Terima file, simpan pekerjaan secara durable, balas cepat dengan id; proses di belakang dengan
  konkurensi terbatas. (4) Status dihitung dari hasil per baris; baris gagal tercatat dan aman diulang.
  TODO(mentor): bobot tiap poin.
