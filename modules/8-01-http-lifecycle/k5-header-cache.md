# K5. Header cache: Cache-Control dan ETag [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Anda memotret jadwal di papan dan melihat foto itu tiap pagi. Praktis, sampai jadwalnya
  diganti.
- **Inti:** `Cache-Control` menyebut siapa boleh menyimpan salinan dan berapa lama; `ETag` adalah penanda
  versi untuk bertanya "masih sama?" tanpa mengunduh ulang.
- **Istilah baru:** bertahap. (a) cache, `Cache-Control`, `ETag`; (b) private cache, shared cache, CDN;
  (c) fresh, stale, revalidasi.
- **Mekanisme:** Selama salinan segar (`max-age`), cache menjawab tanpa bertanya. Sesudah basi ia mengirim
  `If-None-Match`; bila sama, server membalas `304` tanpa body. `no-cache`: simpan tetapi tanya dulu;
  `no-store`: jangan simpan; `private`: hanya milik pengguna; `s-maxage`: untuk shared cache.
- **Analogi:** Tanggal baik pada makanan (`max-age`) dan nomor revisi jadwal (`ETag`). Batasnya: data bisa
  berubah sebelum masa berlaku habis, dan salinan tidak tahu.
- **Salah kaprah umum:** (1) "`no-cache` berarti tidak disimpan." Itu `no-store`. (2) "Header server
  diganti, salinan lama ikut berubah." Tidak.
- **Pendalaman:** [S] `Vary` dan `If-Match`. [B] Menghapus salinan di CDN (modul 8-02).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Jadwal kuliah dibuka ribuan mahasiswa dan jarang berubah, tetapi bila kelas dibatalkan
  perubahan harus terlihat saat itu juga. Header apa yang Anda pilih, dan apa yang tetap harus dibayar?
- **Pertanyaan varian:** Foto profil boleh disimpan lama, tetapi sesudah pengguna menggantinya, foto baru
  harus langsung tampil. Salinan lama tidak bisa dihapus dari server. Apa akal Anda?
- **Kriteria tuntas:** `no-cache` bersama `ETag`; tiap pembukaan tetap bertanya (satu RTT), tetapi isi tidak
  dikirim bila sama. Varian: beri foto baru alamat (nama berkas) yang berbeda, sehingga salinan lama tidak
  lagi dipakai.

## Hands-on
- **Arti perintah:** `U=...` menyimpan alamat agar tidak diketik ulang. `-D -` mencetak header; `tr` dan
  `grep` mengambil nilai `etag`; `cut` memotong namanya. `-H` menambahkan header ke request.
  `echo ... > berkas` mengganti isi berkas; `cp` mengembalikannya. `touch` hanya mengubah waktu ubah
  berkas, isinya tetap.
- **Prediksi (pertanyaan ke mentee):** Bila berkas hanya di-`touch`, apakah penanda lama masih menghasilkan
  `304`?
- **Perintah:**
  ```
  cd ~/labs/track8/8-01
  U=https://toko.lab/statis/info.txt
  k -i $U
  E=$(k -D - -o /dev/null $U | tr -d '\r' | grep -i '^etag:' | cut -d' ' -f2)
  k -i -H "If-None-Match: $E" $U
  echo 'Toko buka pukul 09.00 hari Minggu' > nginx/lab/statis/info.txt
  k -i -H "If-None-Match: $E" $U
  cp $A/nginx/lab/statis/info.txt nginx/lab/statis/info.txt
  E=$(k -D - -o /dev/null $U | tr -d '\r' | grep -i '^etag:' | cut -d' ' -f2); sleep 2; touch nginx/lab/statis/info.txt
  k -o /dev/null -w '%{http_code}\n' -H "If-None-Match: $E" $U
  ```
- **Hasil diharapkan:** `200` dengan `etag` dan `cache-control: max-age=60`; lalu `304` tanpa body; sesudah
  isi diubah, `200` dengan `etag` baru. Perintah terakhir: `200`, karena Nginx membuat penanda dari waktu
  ubah dan ukuran berkas, bukan dari isinya.
- **Gerbang 2:** Minta mentee menyebut apa yang dihemat `304` dan apa yang tidak (tetap satu RTT).
