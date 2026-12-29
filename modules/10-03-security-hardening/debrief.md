# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa beda membuktikan siapa Anda dan membuktikan Anda
   berhak atas suatu data?
2. Mengapa parameter `?` mencegah injection, dan kapan ia tidak bisa dipakai?
3. Apa yang dijaga CORS, dan apa yang tidak?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Panitia lomba karya tulis memakai aplikasi buatan kakak tingkat.
  Peserta mengunduh naskahnya lewat `/naskah/{namaBerkas}`. Panitia login di web
  (memakai cookie) dan menekan tombol "loloskan". Juri mencari peserta berdasarkan
  asal kampus. Kunci layanan pengirim email tertulis di `compose.yaml` yang sudah
  dibagikan ke grup angkatan. Aplikasi terakhir diperbarui dua tahun lalu. Anda
  punya satu sore. Susun auditnya: apa yang Anda periksa, urutannya, dan bukti
  untuk tiap perbaikan.
- **Kriteria tuntas:** (1) Memeriksa kepemilikan naskah, termasuk nama berkas yang
  mengandung `../`. (2) CSRF pada tombol loloskan dan peran panitia. (3) Parameter
  pada pencarian kampus. (4) Rotasi kunci email, bukan hanya menghapusnya.
  (5) Pemindaian dependency. (6) Urutan dengan alasan dampak. (7) Bukti berupa
  uji yang gagal sebelum dan lulus sesudah, dengan fungsi normal tetap jalan.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Membereskan lab
Di `~/labs/track10/10-03`, jalankan `mati` lalu `docker compose down -v`.
Aplikasi yang sengaja rentan tidak perlu dibiarkan menyala.

## Kriteria tuntas
- Menemukan dan menutup akses data milik orang lain di tiap endpoint.
- Menutup injection dengan parameter dan allowlist.
- Memindahkan dan merotasi rahasia serta memutuskan tindakan atas pustaka bercelah.
- Mengatur CORS, CSRF, dan header dengan alasan.
- Membuktikan tiap perbaikan dengan uji sebelum dan sesudah.
