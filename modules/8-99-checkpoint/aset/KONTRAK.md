# Kontrak layanan toko

Janji kepada pengguna. Semua dinilai lewat **pintu depan** (gateway), `http://127.0.0.1:58893`.
Pengguna dikenali dari header `Authorization`.

| No | Janji |
|---|---|
| J1 | Rincian satu pesanan hanya sampai kepada pemiliknya. Pemiliknya tetap bisa membacanya. |
| J2 | Alamat perawatan (`/admin/...`) tidak bisa dipakai dari pintu depan: jawabannya `404`. |
| J3 | Bila satu instance menjawab `503`, pengguna tetap mendapat `200` saat membaca. |
| J4 | Setiap layar pelacakan yang terbuka menerima status baru, seketika. |
| J5 | Layar pelacakan yang terbuka tetap tersambung walaupun 12 detik tidak ada status baru. |
| J6 | Layar "Pesanan saya" (GraphQL `pesananSaya`) memakai paling banyak 3 perintah database, berapa pun jumlah pesanannya. |
| J7 | Dua request berurutan dari satu client memakai satu koneksi. |
| J8 | Katalog, yang sama untuk semua orang, tetap dijawab dari salinan di gateway (`X-Cache: HIT`). |

Layar "Pesanan saya" harus tetap menampilkan data yang sama: status, alamat, dan item tiap pesanan.
