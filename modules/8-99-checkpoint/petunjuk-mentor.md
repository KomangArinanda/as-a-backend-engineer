# Petunjuk berjenjang 8-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Buka satu tingkat saja, hanya sesudah mentee mencoba sendiri dan
macet dua kali. **Level 3 berarti gerbang 4 belum lulus untuk baris itu.** Jangan menyebut nama temuan.
Kalau mentee bingung sintaks Java atau Nginx, bantu sintaksnya; itu bukan petunjuk berjenjang.

| Janji | Level 1 | Level 2 | Level 3 |
|---|---|---|---|
| J1 | "Panggil sebagai pemilik, lalu sebagai orang lain. Bandingkan header jawabannya." | "Lewat pintu depan dan langsung ke instance, apakah jawabannya sama? Siapa yang menjawab?" | "Data pribadi masuk shared cache: `no-store` atau `private`, atau jangan cache alamat itu." |
| J2 | "Alamat apa saja yang diteruskan pintu depan?" | "`location` mana yang menerima `/admin/`?" | "`location /admin/ { return 404; }`." |
| J3 | "Buat satu instance sakit, lalu baca `upstream=` dan `ustatus=`." | "Menurut Nginx, apakah `503` termasuk kegagalan?" | "`proxy_next_upstream` dengan `http_503`." |
| J4 | "Buka empat layar. Yang menerima ada di instance mana, dan status dikirim ke instance mana?" | "Siapa saja yang bisa mendengar pengumuman satu instance?" | "`app.penyiar=redis` di `application.properties`, lalu `pasang`." |
| J5 | "Pada detik ke berapa layar putus?" | "Bandingkan jarak heartbeat di kode dengan batas diam di pintu depan." | "`proxy_read_timeout` lebih panjang daripada heartbeat, atau heartbeat lebih rapat." |
| J6 | "Hitung baris `SQL` untuk satu request." | "Fungsi mana yang dipanggil sekali per pesanan?" | "`@BatchMapping` dengan `itemBanyak`." |
| J7 | "Jalankan `curl -v` dengan dua URL. Apa yang terjadi pada koneksinya?" | "Siapa yang menutupnya? Baca `toko.conf`." | "Hapus `keepalive_timeout 0`." |
| J8 gagal sesudah perbaikan | "Siapa yang masih boleh disimpan bersama?" | "Bedakan data milik satu orang dan data milik semua." | "Cache hanya untuk `/api/katalog`." |

Perbaikan lain yang memenuhi janji juga benar. J1 bisa diperbaiki di aplikasi atau di Nginx.
