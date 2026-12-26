# Tugas mandiri (lab 4.20: Production Readiness Review & ADR)

Gerbang 4. Kamu mengerjakan sendiri. Folder kerja: `~/labs/spring/6-99` (persiapan ada di
`index.md`). **Jangan membuka folder `aset/`** di repo mentoring: itu kunci jawaban.

## Bahan
- `potongan/P01.java` sampai `potongan/P12.java`: potongan kode dan konfigurasi yang akan
  rilis. Potongan bukan berkas utuh dan tidak untuk di-compile.
- Proyek di `src/`: memuat sebagian potongan itu.
- `KONTRAK.md`: perilaku yang wajib benar.

## Bagian 1: tinjau 12 potongan → `TINJAUAN.md`
Satu `### P<nn> <judul>` per potongan, berisi baris berlabel `Masalah:`, `Dampak:`, `Bukti:`,
`Perbaikan:`, dan `Prioritas:` (P0, P1, atau P2). `Bukti:` adalah perintah atau uji yang akan
gagal sebelum perbaikan. Untuk potongan yang tidak ada di proyek, tulis rancangan ujinya.
Tutup dengan `## Urutan perbaikan` dan alasannya. Tulis bagian ini **sebelum** mengubah kode.

## Bagian 2: perbaiki proyek
- Buat proyek memenuhi semua aturan di `KONTRAK.md`.
- Periksa perilakunya kapan saja (matikan dulu aplikasi dan stub-mu):
  ```
  mati; stub_mati
  bash $A/uji.sh
  ```
  Satu baris per kelompok aturan. Jangan membaca skripnya: baca kontrak, lalu buktikan.
- **Bukan perbaikan:** memperbesar pool atau timeout koneksi, menghapus fitur atau endpoint,
  mematikan job pengingat, `synchronized` pada seluruh endpoint, mengubah `KONTRAK.md`.
- Catat di `TINJAUAN.md` bukti **sebelum** dan **sesudah** tiap perbaikan (keluaran perintah).

## Bagian 3: `ADR.md`, kesiapan produksi
Judul `# ADR: <keputusan>`, lalu `## Konteks`, `## Keputusan`, `## Alternatif`,
`## Konsekuensi`, `## Risiko yang diterima`. Keputusannya menjawab: rilis Senin atau tidak,
dengan syarat apa. Sebut potongan yang belum diperbaiki, risikonya, pemiliknya, dan cara tahu
bila risiko itu terjadi.

## Keadaan akhir
`mati`, `stub_mati`, tidak ada proses lab yang tersisa.

## Tangga petunjuk (hanya untuk mentor)
Naik satu level hanya setelah mentee mencoba sendiri dan macet dua kali. **Level 3 berarti
gerbang 4 belum lulus untuk baris itu.** Jangan menyebut nama temuan.

| Baris `uji.sh` | Level 1 | Level 2 | Level 3 |
|---|---|---|---|
| pemilik, bayar-lain | "Token valid menjawab pertanyaan apa?" | "Siapa pemilik data yang diminta?" | "Saring dengan `sub`." |
| actuator | "Apa yang bisa dibaca orang tak dikenal?" | "Lihat daftar endpoint dan aturan URL." | "Buka hanya `health`." |
| upload | "Nilai mana yang dikendalikan klien?" | "Nama dan isi: mana yang kamu percaya?" | "UUID, magic bytes." |
| async | "Thread mana yang mengirim email?" | "Apa yang dilalui panggilan di dalam satu kelas?" | "Pindahkan ke bean lain." |
| log | "Siapa yang membaca log?" | "`grep` data uji di log." | "Catat id saja." |
| gateway-macet | "Apa yang dipegang selama menunggu?" | "Gambar garis waktu koneksi dan panggilan." | "Timeout, tanpa transaksi di sekitar HTTP." |
| pengingat | "Apa yang dilihat instance kedua?" | "Ada celah antara baca dan tandai." | "Klaim atomik atau lock bersama." |
