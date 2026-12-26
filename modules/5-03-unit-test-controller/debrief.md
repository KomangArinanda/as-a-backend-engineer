# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang **nyata** dan apa yang **di-mock** di tes slice web, dan
   pertanyaan apa yang dijawabnya? Kenapa ia tidak menggantikan unit test service?
2. Apa isi konteks `@WebMvcTest` dan apa yang tidak ada di dalamnya? Kenapa itu membuatnya
   lebih cepat dan lebih sulit gagal karena sebab lain dibanding `@SpringBootTest`?
3. Untuk satu endpoint, kasus apa saja yang kamu uji, dan apa yang kamu periksa di tiap
   kasus selain status code?
4. Kenapa `500` tidak boleh memuat pesan exception asli, dan bagaimana kamu mengunci itu
   dengan tes?
5. Tes controller hijau, tetapi total pesanan salah. Level mana yang seharusnya
   menangkapnya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim menambah endpoint `POST /pembayaran` yang menerima nominal dan
  nomor kartu. Seminggu setelah rilis ada tiga laporan. Pertama, klien mobile menerima
  `400` tanpa tahu field mana yang salah. Kedua, log produksi memperlihatkan respons
  `500` memuat `nomorKartu` pengguna di dalam pesan error. Ketiga, tes controller
  untuk endpoint ini baru lulus di laptop dan merah di CI karena `@SpringBootTest` tidak
  menemukan variabel `DB_URL`." Untuk tiap kasus, jelaskan penyebab yang mungkin, tes
  konkret yang kamu tulis pertama (level, apa yang di-mock, apa yang di-assert), dan apa
  yang kamu ubah di tim.
- **Kriteria tuntas:** (1) Handler validasi tidak menyertakan daftar field atau tidak
  ada tes yang memeriksanya. Slice web: body tak sah, assert `400`, `Content-Type`
  problem, dan `errors[...]field`. (2) Handler `500` atau handler exception meneruskan
  `getMessage()`. Slice web: service di-mock melempar exception dengan pesan
  mengandung nomor kartu, assert body tidak memuatnya dan `detail` umum. Di tim: pesan
  internal hanya ke log (dengan data sensitif disamarkan), tidak ke klien.
  (3) `@SpringBootTest` memuat semua bean termasuk konfigurasi database. Ganti ke slice
  web dengan `@MockitoBean` untuk service, karena pertanyaannya kontrak HTTP. Sisakan
  satu integration test untuk "aplikasi bisa start" (5-05). Bonus: menyebut bahwa
  unit test service tetap dibutuhkan untuk aturan nominal, dan bahwa mock yang
  tidak di-stub tampil sebagai `500` di tes. TODO(mentor): menyebut kebiasaan tim soal
  kontrak API (OpenAPI atau consumer-driven) bila relevan.
