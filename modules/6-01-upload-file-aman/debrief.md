# Debrief

## Jelaskan balik
1. Dari yang dikirim klien saat upload, apa yang kamu percaya, dan apa yang kamu periksa ulang?
2. Kenapa batas ukuran dipasang di konfigurasi, dan apa yang klien lihat saat terlampaui?
3. Apa yang magic bytes buktikan, dan apa yang tidak?
4. Kenapa unduhan butuh `attachment` dan `nosniff` padahal upload sudah divalidasi?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Sistem klaim asuransi: nasabah mengunggah sampai lima foto dan satu PDF per klaim,
  petugas mengunduhnya dari panel internal, dan tiap malam berkas diproses skrip lain memakai nama
  aslinya. Draf rekanmu: cek ekstensi, simpan di `static/klaim/<nama asli>`, kirim URL-nya ke
  panel." Sebutkan risikonya dan rancang ulang: apa diperiksa di mana, disimpan sebagai apa, dan
  bagaimana petugas serta skrip mengambilnya.
- **Kriteria tuntas:** (1) Menunjuk traversal dan tabrakan nama, ekstensi palsu, dan akses publik
  tanpa otorisasi. (2) Batas per berkas **dan** per klaim, tipe dari isi dengan allow-list. (3) Nama
  buatan server di luar web root; unduh lewat endpoint yang memeriksa hak, dengan header aman.
  (4) Nama asli diperlakukan sebagai data tidak tepercaya juga oleh skrip malam. (5) Menyebut
  volume atau malware sebagai sisa risiko. TODO(mentor): bobot tiap poin dan batas "cukup".
