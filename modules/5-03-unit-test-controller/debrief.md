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
- **Skenario:** "Tim punya layanan tiket bantuan dengan tes controller yang semuanya hijau.
  Sebulan ini masuk tiga laporan. Pertama, partner mengirim `prioritaz` (salah eja) saat
  membuat tiket. Server menjawab `201` dan tiketnya berprioritas biasa, partner mengira
  sudah mendesak. Kedua, seseorang menambah handler `RuntimeException` yang menjawab `400`.
  Sejak itu gangguan database sampai ke partner sebagai `400`, aplikasi partner tidak
  mencoba ulang, dan semua tes error tetap hijau. Ketiga, ada tes `tiketOrangLain_403` yang hijau, tetapi
  di produksi siapa saja bisa membaca tiket siapa saja." Untuk tiap laporan: apa yang
  dilewatkan tes, tes pertama yang kamu tulis (level, apa yang di-mock, apa yang
  di-assert), dan keputusan yang perlu diambil tim.
- **Kriteria tuntas:** (1) Field tak dikenal diabaikan secara bawaan dan tidak ada tes
  untuk input salah eja. Tim memutuskan dulu: tolak atau abaikan. Kalau tolak, atur
  Jackson atau DTO-nya, lalu tes slice menegaskan `400`. Kalau abaikan, dokumentasikan, dan
  captor menunjukkan nilai bawaan yang diterima service. (2) Tes hanya
  memicu exception domain, jadi tidak ada yang menjaga status untuk kegagalan tak terduga.
  Slice web: mock melempar `RuntimeException` biasa, tegaskan `500` dan pesan umum.
  Perbaikan: sempitkan handler `400` ke exception yang memang salah klien. (3) Tes hanya
  membuktikan exception "ditolak" dipetakan ke `403`, karena mock yang melemparnya. Aturan
  kepemilikan belum pernah diuji: unit test service untuk aturannya, tes controller yang
  memverifikasi identitas pengguna diteruskan ke service, dan satu integration atau tes
  keamanan untuk sambungannya (5-05). Bonus: menyebut tes dibuat merah dulu.
  TODO(mentor): menyebut kebiasaan tim soal kontrak API (OpenAPI atau consumer-driven)
  bila relevan.
