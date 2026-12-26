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
- **Skenario:** "Layanan pengirim laporan pindah ke server baru. Tiga keluhan muncul. Batas
  baris tetap 100 walau tim menaikkannya jadi 1000 di `application-uat.yml` dan merilis ulang.
  Folder tujuan yang tidak pernah diisi baru ketahuan tengah malam, padahal kelas propertinya
  punya `@NotBlank`. Saat menyelidiki, seseorang menyetel `logging.level.root=DEBUG`, dan sebuah
  token muncul di log terpusat yang bisa dibaca banyak orang." Untuk tiap keluhan: kemungkinan
  penyebab, bukti yang kamu kumpulkan, perbaikan, dan apa yang kamu ubah di tim.
- **Kriteria tuntas:** (1) Ada sumber yang lebih tinggi (argumen, `-D`, env var, `config/` di
  folder kerja) atau profile `uat` tidak aktif atau ditimpa profile sesudahnya. Bukti: baris
  profile aktif di log dan nilai beserta property source-nya. (2) Validasi tidak berjalan atau
  nilainya tidak benar-benar kosong: `@Validated` tidak ada, starter validation tidak ada di
  classpath, kelas tidak didaftarkan (dibaca lewat `@Value`), atau placeholder tanpa `:` menjadi
  teks mentah. Bukti: jalankan dengan nilai yang sengaja salah dan lihat apakah start gagal.
  (3) Token dianggap bocor: rotasi dulu, turunkan level (atau persempit ke satu package),
  samarkan `toString()` atau berhenti mencatat objeknya, batasi atau bersihkan log lama.
  Pencegahan tim: override server tercatat di repo deploy, uji start dengan profile tiap
  lingkungan di CI (Track 5), dan aturan bahwa `DEBUG` di produksi sempit dan sementara.
  TODO(mentor): menyebut secret manager sebagai langkah berikutnya bila relevan.
