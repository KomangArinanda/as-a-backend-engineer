# K3. Komunikasi synchronous dan asynchronous [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Pendaftaran gagal hanya karena pengirim email sedang mati.
- **Inti:** *Synchronous*: pemanggil menunggu jawaban. *Asynchronous*: pemanggil menitipkan pesan lalu lanjut,
  penerima mengerjakannya kemudian.
- **Istilah:** *antrean* (tempat pesan menunggu), *pekerja* atau *consumer* (yang mengambil pesan), *event*
  (kabar bahwa sesuatu sudah terjadi), *eventual consistency* (data akan cocok, tetapi tidak seketika),
  *idempotent* (diulang tetap berakibat sama). Kafka (modul 7) adalah salah satu alat antrean.
- **Analogi:** Menelepon dibandingkan mengirim pesan teks. Analogi berhenti di sini: antrean yang hanya ada di
  memori hilang bila programnya mati.
- **Mekanisme:**
  1. Sync: waktu tunggu pemanggil adalah jumlah waktu semua yang ditunggu; kegagalan hilir menjadi kegagalannya.
  2. Async: pemanggil hanya menunggu pesan tersimpan.
  3. Bila penerima mati, pesan menunggu dan dikerjakan kemudian.
  4. Harganya: hasil belum ada saat menjawab pengguna, pesan bisa terkirim dua kali, dan kegagalan perlu dipantau.
- **Contoh:** email butuh 3 detik. Sync: jawaban sesudah 3 detik. Async: jawaban seketika, email menyusul.
- **Salah kaprah:** "Async selalu lebih cepat." Pekerjaannya sama lama; yang berubah siapa yang menunggu.
  "Semua harus async." Bila jawaban dibutuhkan sekarang (stok cukup atau tidak), bertanyalah langsung.
- **Rangkuman:** butuh jawaban sekarang berarti sync; kabar yang boleh menyusul berarti async.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Saat pengguna membayar, sistem harus (a) memastikan saldo cukup, (b) mengirim struk ke email,
  (c) menambah poin hadiah. Mana yang sync dan mana yang async? Mengapa?
- **Pertanyaan varian:** Pekerja poin mati sesudah menambah poin tetapi sebelum melapor
  selesai. Apa yang terjadi sesudah ia hidup lagi, dan bagaimana mencegah kerugiannya?
- **Kriteria tuntas:** (a) sync karena jawabannya menentukan lanjut atau tidak; (b) dan (c) async. Varian: pesan dikerjakan lagi sehingga
  poin bisa ganda; catat nomor pesan bersama penambahan poin lalu lewati yang sudah tercatat.
- **Jawaban keliru yang lazim:** "Async agar pekerjaannya selesai lebih cepat."

## Hands-on
- **Persiapan penjelasan:** `sleep 3` meniru pengirim email yang lambat. Berkas `antrean.txt` berperan sebagai
  antrean. `time` mengukur lama sebuah perintah.
- **Prediksi (pertanyaan ke mentee):** Berapa lama `pesan_async 2` menjawab, dan adakah emailnya saat itu?
- **Perintah:**
  ```
  rm -f antrean.txt email.log
  kirim_email() { sleep 3; echo "email untuk pesanan $1 terkirim" >> email.log; }
  pesan_sync() { kirim_email "$1"; echo "pesanan $1 diterima"; }
  pesan_async() { echo "$1" >> antrean.txt; echo "pesanan $1 diterima"; }
  pekerja() { while read -r n; do kirim_email "$n"; done < antrean.txt; : > antrean.txt; }
  time pesan_sync 1
  time pesan_async 2
  cat email.log antrean.txt
  pekerja
  cat email.log
  rm -f antrean.txt email.log
  ```
- **Hasil diharapkan:** `pesan_sync 1` sekitar 3 detik, `pesan_async 2` hampir 0 detik; `cat` pertama menampilkan
  email pesanan 1 lalu `2`; `cat` kedua menampilkan email pesanan 1 dan 2.
- **Gerbang 2:** Jawaban hanya menunggu pesan tercatat; email dikerjakan terpisah oleh pekerja.
