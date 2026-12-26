# Debrief

Gerbang 4 (track). Bagian "Rubrik penilaian" untuk mentor; mentee tidak melihat bobotnya
sebelum selesai.

## Jelaskan balik
1. Ceritakan lima bug dari awal sampai akhir dengan kata sendiri, tanpa membuka `PETA.md`: mana
   yang kamu pilih lebih dulu dan kenapa, dan bug mana yang hampir kamu tulis di level yang salah.
2. Ambil dua bug dari level berbeda. Untuk tiap bug: apa yang nyata dan apa yang di-mock di
   levelmu, kenapa level yang lebih murah buta, dan kenapa level yang lebih mahal tidak kamu pilih.
3. Untuk bug B5: apa yang dijalankan tes automation yang tidak dijalankan tes integration, dan
   kenapa `up --wait` hijau tidak membuktikan konfigurasinya benar?
4. Dari Break-it 1: kenapa tes service yang hijau tidak boleh dianggap bukti bahwa query benar?
5. Satu tes yang kamu tulis: tunjukkan pesan gagalnya pada kode awal dan jelaskan apakah pesan
   itu menunjuk lapisan yang rusak. Kalau tidak, apa yang kamu ubah?
6. Dari tabel `uji.sh`: apa arti kolom `Acuan`, dan kenapa tes yang merah sebelum dan hijau
   sesudah masih belum cukup sebagai bukti perbaikanmu?

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** "Sebuah service punya 400 tes, semuanya `@SpringBootTest` dengan database
  container. CI memakan 35 menit dan sering merah tanpa sebab jelas. Minggu ini produksi bermasalah
  tiga kali: (a) total pembulatan salah satu sen untuk diskon tertentu, (b) nilai enum baru
  ditulis aplikasi tetapi kolom di database hanya menerima nilai lama, (c) header respons salah di
  satu endpoint sesudah upgrade library. Tim ingin 'merapikan' dengan menghapus tes integrasi yang
  lambat dan menggantinya dengan mock. Nilai rencana itu, petakan tiap bug ke level yang tepat,
  dan rancang cara memindahkan tes tanpa kehilangan perlindungan."
  Untuk tiap bagian: argumen, tes konkret pertama yang kamu tulis, cara membuktikan bahwa tes
  baru benar-benar melihat bug lama, dan risiko yang tersisa.
- **Kriteria tuntas:** (1) Menghapus tes lambat dan menggantinya dengan mock adalah arah yang
  salah: mock memalsukan database dan transaksi, jadi bug jenis (b) justru tidak akan terlihat.
  Yang dipindahkan adalah tes yang **tidak butuh** lapisan nyata. (2) Pemetaan: (a) service
  (rumus, dengan `BigDecimal` dan `Clock` tetap), tes murah yang tepat dan cepat. (b) repository
  (slice data, skema dan tipe kolom, database nyata). (c) controller (slice web, header dan JSON
  tanpa database), atau automation bila header ditambahkan di luar aplikasi (gateway). (3) Cara
  pindah: untuk tiap bug historis tulis tes **merah** di level murah, lalu hijau. Sebelum
  menghapus sebuah tes integrasi, suntikkan bug yang ia jaga dan pastikan tes murah ikut merah
  (mutasi manual seperti di `break-it.md`). Hapus hanya yang terbukti duplikat. (4) Sisakan
  integration untuk sambungan antar layer (transaksi, mapping, wiring) dan automation kecil untuk
  smoke rilis. Satu konteks Spring dan satu container dipakai bersama (lihat 5-05) supaya sisa
  integration cepat. (5) Ukur: waktu CI per level dan jumlah tes merah acak sebelum dan sesudah.
  Risiko: tes murah yang tidak pernah diuji merah (buta), kebocoran antar tes. Bonus: aturan tim
  "tiap bug produksi dapat tes merah di level termurah yang melihatnya" dan tabel lima level di
  dokumen tim. TODO(mentor): kaitkan dengan insiden nyata dari tim.

## Rubrik penilaian (mentor)
Tiap baris diberi skor 0 sampai penuh menurut indikator. Bukti: keluaran `uji.sh`, `review.md`,
`PETA.md`, isi tes, dan jawaban lisan.

| Kriteria | Indikator lulus | Indikator belum | Bobot |
|---|---|---|---|
| 1. Level tes benar | `uji.sh` melapor `BENAR` untuk kelima bug, tes tersebar di lima level, bukan semua di satu level | Beberapa bug hanya punya tes di level lain, atau semua tes di satu level (mis. semua integration) | 25 |
| 2. Merah sebelum, hijau sesudah | Kolom `Sebelum` `MERAH`, `Sesudah` `HIJAU`, `Acuan` `LOLOS` untuk kelima bug, dan pesan gagal dibaca dengan benar | Ada bug tanpa tes merah, atau tes hijau pada kode berbug, atau acuan gagal | 20 |
| 3. Akar masalah, bukan tambal sulam | Perbaikan menghapus penyebab (kondisi, anotasi, nama variabel, atribut transaksi) tanpa membuang validasi atau constraint | Menyaring di lapisan lain, melonggarkan asersi, menaikkan timeout, menghapus tes | 15 |
| 4. `PETA.md` dan penalaran level | Tiap baris menyebut lapisan penyebab, dan kenapa level lain buta dengan merujuk apa yang di-mock | Alasan "karena lebih lengkap" atau tanpa menyebut apa yang dipalsukan | 15 |
| 5. Mutu tes | Deterministik, satu perilaku per tes, pesan gagal menunjuk lapisan, tanpa `Thread.sleep` dan jam sistem, data unik di automation | Tes bergantung urutan, tidur, id tetap, asersi hanya status tanpa isi | 10 |
| 6. Kebersihan | Compose dan container bersih, tes `Awal*` tidak diubah, tanpa sisa `.asli` atau `.bak`, tanpa kelas produksi baru | Container tersisa, tes awal diubah, atau kelas produksi baru | 5 |
| 7. Kemandirian | Petunjuk hanya level 1 dan 2; memilih level sendiri | Butuh level 3 atau 4 untuk bug mana pun | 10 |

**Lulus gerbang 4:** skor 75 atau lebih, kriteria 1 dan 2 masing-masing minimal 70% dari
bobotnya, kriteria 7 tidak nol, dan tidak melanggar larangan di `lab.md`. Pelanggaran larangan
atau bug yang tidak punya tes di level tepat = belum lulus; mentee mengulang bug itu dengan
skenario Break-it. Catat di `progress.md`: skor per kriteria, petunjuk per bug, dan satu kalimat
jawaban mentee pada transfer.
Bila belum lulus: tandai konsep terkait **belum mantap** (Goyah), jangan menandai Track 5
selesai, dan jadwalkan Break-it ulang atau mock interview untuk level yang lemah.
