# K5. Header cache: Cache-Control dan ETag [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `Cache-Control` menentukan siapa boleh menyimpan response dan berapa lama; `ETag` memungkinkan menanyakan "masih sama?" tanpa mengunduh ulang.
- **Mekanisme:** Selama `max-age` belum habis, cache menjawab tanpa bertanya. `no-cache` boleh menyimpan tetapi wajib revalidasi; `no-store` dilarang menyimpan; `private` hanya cache milik pengguna; `s-maxage` untuk shared cache. Revalidasi: klien mengirim `If-None-Match`; bila sama, server membalas `304` tanpa body.
- **Analogi:** Label kedaluwarsa pada makanan (`max-age`), dan menelepon toko "apakah daftar harga saya masih yang terbaru?" (`ETag`).
- **Salah kaprah umum:** (1) "`no-cache` berarti tidak disimpan." Itu `no-store`. (2) "Mengubah header di server membatalkan salinan lama." Salinan yang sudah tersimpan tetap dipakai sampai habis atau dihapus.
- **Pendalaman:** [S] `Vary`, `stale-while-revalidate`, `If-Match` untuk mencegah saling timpa. [B] Purge CDN (modul 8-02).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Berkas JavaScript harus di-cache selama mungkin, tetapi pengguna harus mendapat versi baru segera sesudah deploy. Rancang header dan penamaannya.
- **Pertanyaan varian:** Bagaimana dengan halaman HTML yang merujuk berkas itu?
- **Kriteria tuntas:** Nama berkas memuat hash isi dengan `max-age` panjang (versi baru berarti URL baru); HTML yang merujuknya memakai `no-cache` dengan ETag supaya rujukan baru segera terlihat.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila berkas hanya di-`touch` (isinya tetap), apakah `ETag` lama masih menghasilkan `304`?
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
- **Hasil diharapkan:** `200` dengan `etag` dan `cache-control: max-age=60`; lalu `304` tanpa body; sesudah isi diubah, `200` dengan `etag` baru. Perintah terakhir: `200`, karena Nginx menurunkan `ETag` dari waktu ubah dan ukuran, bukan isi.
- **Gerbang 2:** Minta mentee menyebut apa yang dihemat `304` dan apa yang tidak (tetap satu RTT).
