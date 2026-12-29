# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/track8/8-02`
(Persiapan dan fungsi bantu di `index.md`).

## Hasil akhir
Satu konfigurasi Nginx yang membagi traffic ke dua instance, bertahan saat satu instance bermasalah,
berperan sebagai gateway, dan menyimpan file statis. Dirangkum di `LAPORAN.md`.

## Aturan yang harus berlaku
Semua aturan ini sudah dicoba satu per satu di K1 sampai K5. Buka kembali berkas di `$A/latihan/` bila lupa.

- Kedua instance menerima request.
- `GET` tetap `200` saat `app2` menjawab `503` atau prosesnya mati.
- Instance yang tidak menjawab koneksi tidak boleh menahan request lebih dari beberapa detik.
- `/statis/` disimpan di gateway; `/api/akun` tidak pernah dijawab dengan data pengguna lain.
- Header `X-User` dari klien tidak sampai ke aplikasi; `X-Forwarded-For` diisi gateway.
- `/admin/` tidak bisa dicapai lewat gateway (`404`).
- `/api/ulasan`: body lebih dari 1 KB dibalas `413`; kiriman beruntun dibalas `429`.

## Langkah
1. **Mulai dari starter** (hasil latihan konsep diganti), lalu lihat keadaan awal.
  ```
  cp $A/nginx/conf.d/*.conf nginx/conf.d/
  sh $A/uji.sh | tee sebelum.txt
  ```
2. **Daftarkan kedua instance** di `nginx/conf.d/upstream.conf`. Buka dengan `nano nginx/conf.d/upstream.conf`,
  simpan dengan `Ctrl+O` lalu Enter, keluar dengan `Ctrl+X`. Jalankan `muat`.
3. **Tambahkan aturan** di `nginx/conf.d/toko.conf`, satu aturan setiap kali: kegagalan, batas waktu koneksi,
  header, `/admin/`, ulasan, lalu cache. Sesudah tiap aturan, jalankan `muat`. Kode Java tidak perlu diubah.
4. **Buktikan.**
  ```
  sh $A/uji.sh | tee sesudah.txt
  ```
5. **`LAPORAN.md`** (kata sendiri), tiga bagian:
   - `## Pembagian`: algoritma yang dipilih dan alasannya.
   - `## Kegagalan`: apa yang terjadi pada request saat instance sakit, mati, dan tidak menjawab.
   - `## Gateway`: tiap aturan, risiko yang dicegah, dan apa yang sengaja tidak di-cache.

`sesudah.txt` harus sama persis dengan ini:

```text
sebaran   app1=ya app2=ya
sakit     gagal=0
mati      gagal=0
statis    kedua=HIT
akun      salah-orang=0
header    x-user=dibuang xff=ditimpa
admin     status=404
batas     besar=413 beruntun=429
```

## Petunjuk khusus modul
- Batas waktu menghubungi instance ditulis `proxy_connect_timeout 1s;` di dalam blok `server` (dibahas di K3).
- `sakit gagal` bukan `0`: "Menurut Nginx, apakah `503` termasuk kegagalan?"
- `statis kedua=` kosong atau `MISS`: "Di mana salinan disimpan, dan berapa lama boleh dipakai?"
- `salah-orang` bukan `0`: "`location` mana yang saat ini memakai cache?"
- `nginx -t` gagal: baca pesan yang menyebut berkas dan nomor baris.
