# Debrief

## Jelaskan balik
1. Dengan kata sendiri: urutan prioritas sumber konfigurasi yang kamu buktikan (dari
   yang menang), dan bagaimana kamu melihat nilai mana yang sedang dipakai aplikasi.
2. Apa yang di-override dan apa yang diwarisi oleh `application-prod.yml`? Kenapa
   nama profile yang salah ketik berbahaya, dan rancangan konfigurasi apa yang
   menangkapnya?
3. Kenapa `@ConfigurationProperties` yang tervalidasi lebih baik daripada `@Value` dengan
   default untuk nilai per lingkungan? Sebut tiga syarat supaya fail-fast benar-benar jalan.
4. Sebuah secret sudah ter-commit lalu barisnya dihapus. Apa yang kamu lakukan, urutannya,
   dan kenapa menghapus baris tidak cukup?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tim finansial melaporkan beberapa transaksi pelanggan produksi tercatat di
  gateway staging, tanpa satu pun error di log. Sehari sesudahnya audit menemukan API key
  produksi pada riwayat repo layanan. Layanan dirilis lewat Docker Compose di dua server.
  Server pertama memakai berkas env lama yang disalin tangan, server kedua memakai berkas
  baru. Di berkas lama, tertulis `SPRING_PROFILES_ACTIVE=prd`." Jelaskan kemungkinan penyebab
  tiap masalah, bukti yang kamu kumpulkan (dengan perintah, bukan tebakan), perbaikan
  yang benar, dan apa yang kamu ubah di tim supaya tidak terulang.
- **Kriteria tuntas:** (1) Transaksi ke staging: `prd` tidak punya berkas profile, jadi nilai
  dasar atau default yang dipakai, tanpa error (K2). Bukti: log startup
  (`The following 1 profile is active: "prd"`), cetak konfigurasi efektif, bandingkan env
  kedua server (`docker compose config`, hati-hati keluarannya memuat secret). Perbaikan: nama
  profile yang benar, **dan** rancangan supaya salah profile gagal start: nilai
  spesifik-lingkungan tanpa nilai dasar, diikat ke `@ConfigurationProperties` tervalidasi
  (`@NotBlank`, `@URL`). Pencegahan tim: satu sumber env file di repo deploy (bukan salinan
  tangan), tes konteks dengan profile `prod` di CI (Track 5), dan baca log profile aktif tiap
  rilis. (2) Secret di riwayat: anggap bocor. Bukti: `git log -p -S'<pola>'`. Perbaikan:
  rotasi kunci, env var, `.env` di `.gitignore`, pemindai secret dan hook `pre-commit`,
  bersihkan riwayat sesudah rotasi. Bukan sekadar menghapus baris. (3) Bonus: menyebut
  bahwa nilai default di `@Value` dan secret di `toString`, argumen proses, atau keluaran
  Compose adalah jalur bocor lain, dan bahwa kedua masalah bersumber dari satu hal:
  konfigurasi diperlakukan sebagai teks bebas, bukan data yang divalidasi dan dilindungi.
  TODO(mentor): menyebut secret manager sebagai langkah berikutnya bila relevan.
