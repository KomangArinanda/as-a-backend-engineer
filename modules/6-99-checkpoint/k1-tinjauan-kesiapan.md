# K1. Tinjauan kesiapan produksi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Meninjau kesiapan produksi berarti bertanya apa yang terjadi saat keadaan tidak
  ramah: pemanggil jahat, dua puluh request serentak, ketergantungan yang lambat, dua
  instance, dan aplikasi dimatikan di tengah kerja.
- **Mekanisme:** Untuk tiap potongan, jalankan lima pertanyaan itu, lalu tulis empat hal:
  **masalah** (mekanismenya), **dampak** (siapa dan apa yang rugi), **bukti** (perintah atau
  uji yang akan gagal), **perbaikan**. Baru beri prioritas. P0: data atau uang bocor atau
  rusak. P1: layanan berhenti melayani di bawah beban atau gangguan. P2: menyulitkan operasi.
- **Analogi:** Inspeksi gedung sebelum dihuni. Lampu yang menyala tidak membuktikan pintu
  darurat bisa dibuka. Analogi ini berhenti di satu titik: perangkat lunak bisa kamu uji
  dalam keadaan "kebakaran" berkali-kali tanpa membakar apa pun.
- **Salah kaprah umum:** (1) "Sudah pakai JWT, `@Async`, `@Transactional`, jadi aman."
  Anotasi tidak membuktikan perilaku. (2) "Timeout berarti tidak terjadi." Server di seberang
  bisa tetap memproses. (3) "Semua temuan sama penting." Daftar tanpa prioritas tidak
  membantu keputusan rilis.
- **Pendalaman:** [S] Ubah tiap "bukti" menjadi pemeriksaan yang bisa diulang. [B] Tulis
  daftar periksa rilis timmu dari temuanmu, dan tandai mana yang bisa diotomasi di CI.

### Lima pertanyaan

| Keadaan | Yang dicari | Modul |
|---|---|---|
| Pemanggil jahat atau salah | input menentukan lokasi, identitas, atau ukuran | 6-01, 6-03 |
| Banyak request serentak | antrean tanpa batas, sumber daya ditahan lama | 6-02, 6-06 |
| Ketergantungan lambat | tanpa timeout, retry membabi buta | 6-06 |
| Dua instance, atau restart | kerja ganda, kerja hilang | 6-02, 6-05 |
| Insiden jam 3 pagi | rahasia di log, endpoint terbuka, probe yang menyesatkan | 6-04 |

## Catatan halaman (untuk mentor)
`pages/k1-tinjauan-kesiapan.html` sengaja hanya mengajarkan cara kerja: janji, bukti,
pertimbangan prioritas, dan keputusan, dengan contoh di domain lain. Lima pertanyaan, arti
tiap tingkat prioritas, dan Hands-on tidak ada di halaman karena ini ujian. Jangan menambah
atau membacakannya sebagai petunjuk sebelum gerbang 1 dijawab.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi jadwal les musik. Temuanmu: (1) menghapus seorang murid ikut menghapus
  seluruh riwayat pembayarannya, tanpa cadangan; (2) warna hari libur di kalender salah; (3) daftar
  guru butuh 4 detik dibuka, oleh satu admin, sekali sehari. Urutkan, jelaskan yang kamu timbang,
  dan tulis bukti untuk yang teratas.
- **Pertanyaan varian:** Peninjau A menaruh temuan X paling atas: terjadi tiap hari, mengenai satu
  orang, bisa dibetulkan manual. Peninjau B memilih Y: belum pernah terjadi, tetapi saat tutup buku
  31 Desember saldo iuran semua anggota tertimpa tanpa cadangan. Rilis 28 Desember. Siapa yang kamu
  ikuti, dan apa keputusanmu?
- **Kriteria tuntas:** Urutan (1) di atas karena data pembayaran hilang dan tidak bisa
  dikembalikan; (2) dan (3) boleh bertukar bila alasannya soal akibat. Buktinya memuat keadaan awal,
  langkah, hasil menurut janji, dan hasil sebenarnya, di data contoh, dengan satu kontrol. Varian: B,
  karena pemicunya pasti dan dekat, akibatnya luas dan tidak bisa dipulihkan; tunda, atau rilis
  dengan syarat yang menutup Y sebelum tanggal itu, ada pemiliknya dan cara mengetahuinya. X tetap
  dicatat.
- **Jawaban keliru yang lazim:** "Yang paling sering terjadi selalu paling atas." "Tambah log dan
  pantau saja."

## Hands-on
Membedakan "tidak sampai" dari "tidak dijawab". Jalankan dari folder proyek (`. $A/bantu.sh`).
- **Prediksi (pertanyaan ke mentee):** Klien menyerah setelah 2 detik pada gateway yang butuh
  5 detik. Lalu klien memanggil port yang tidak ada pendengarnya. Apa beda kedua kegagalan,
  dan berapa panggilan yang tercatat di gateway?
- **Perintah:**
  ```
  stub_nyala
  curl -s "localhost:58692/_admin/set?delayMs=5000"
  curl -s -m 2 -X POST localhost:58692/charge; echo "exit=$?"
  curl -s -m 2 -X POST localhost:58699/charge; echo "exit=$?"
  curl -s localhost:58692/_admin/stats
  stub_mati
  ```
- **Hasil diharapkan:** `delayMs=5000`, lalu `exit=28` (waktu habis), lalu `exit=7` (koneksi
  ditolak), lalu `panggilan=1`: gateway menerima permintaan yang menurut klien "gagal".
- **Gerbang 2:** Kalau mentee menduga `panggilan=0`: tanya kapan gateway mulai bekerja, dan
  apakah ia tahu klien sudah pergi.
