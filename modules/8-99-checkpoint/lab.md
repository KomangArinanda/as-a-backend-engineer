# Tugas mandiri: tangani insiden toko

Gerbang 4. Anda mengerjakan sendiri. Folder kerja: `~/labs/track8/8-99` (Persiapan ada di `index.md`).
**Jangan membuka folder `aset/`** di repo mentoring: di sana ada jawaban.

## Laporan yang masuk
- "Saya melihat alamat orang lain di aplikasi."
- "Kadang muncul error, padahal saya cuma membuka pesanan."
- "Kurir bilang sudah dikirim, layar saya diam saja."
- "Daftar pesanan saya lama sekali. Pesanan saya memang banyak."
- "Dari rumah yang sinyalnya jauh, semuanya terasa lambat."

Janji layanan ada di `KONTRAK.md` di folder proyek. Baca sampai selesai lebih dulu. Ada janji yang tidak
disinggung laporan mana pun.

## Peralatan lab

| Bagian | Keterangan |
|---|---|
| `web` | Nginx, pintu depan `$G`. Konfigurasi di `nginx/conf.d/`; sesudah mengubahnya, jalankan `muat` |
| `app1`, `app2` | dua instance aplikasi (`$S1`, `$S2`). Kode di `src/`; sesudah mengubahnya, jalankan `pasang` |
| `db` | PostgreSQL; `pm` membuka `psql` |
| `redis` | server Redis |
| `$RINA`, `$BUDI`, `$KURIR` | header untuk tiga akun latihan: dua pelanggan dan satu kurir |

Rina (pelanggan langganan) memiliki pesanan nomor 1 sampai 30, Budi 31 sampai 35.

Alamat yang tersedia:

| Method dan alamat | Guna |
|---|---|
| `GET /api/katalog` | daftar barang |
| `GET /api/pesanan/{id}` | rincian satu pesanan |
| `POST /api/pesanan` | membuat pesanan |
| `POST /api/pesanan/{id}/status?s=DIKIRIM` | kurir mengubah status |
| `GET /api/pesanan/{id}/alir` | layar pelacakan (SSE); coba dengan `curl -N` |
| `POST /graphql` | layar "Pesanan saya" |

Contoh cara memanggil:

    curl -s -D - -H "$RINA" $G/api/pesanan/1
    curl -s -H "$RINA" -H 'Content-Type: application/json' \
      -d '{"query":"{ pesananSaya { id status alamat item { nama qty } } }"}' $G/graphql
    docker compose logs web app1 app2 --tail 30

Aplikasi menulis tiap perintah database sebagai baris `SQL ...` di log. Untuk meniru instance bermasalah,
panggil alat perawatan **langsung ke instance**: `curl -X POST "$S2/admin/sakit?nyala=true"` (menjawab `503`)
atau `curl -X POST "$S2/admin/tunda?ms=3000"` (membuat pesanan baru lambat). Kembalikan dengan `false` atau `0`.

## Bagian 1: amati, tulis `TINJAUAN.md`
Tulis **sebelum** mengubah apa pun. Satu bagian `### T1 <judul>` (lalu `T2`, dan seterusnya) untuk tiap temuan,
berisi baris berlabel `Masalah:`, `Dampak:`, `Bukti:`, `Perbaikan:`, dan `Prioritas:` (P0, P1, atau P2).
`Bukti:` adalah perintah beserta keluarannya, yang bisa diulang orang lain. Tutup dengan
`## Urutan perbaikan` dan alasannya.

Pemeriksa otomatis mencetak satu baris per janji. Ia memberi tahu **janji mana** yang belum dipenuhi, bukan
sebabnya. Ia membuat beberapa pesanan baru di database lab.

    bash $A/uji.sh | tee sebelum.txt

## Bagian 2: perbaiki yang paling berdampak
- Kerjakan menurut urutan Anda, satu perubahan setiap kali, lalu ulangi buktinya.
- Tidak semua janji wajib dipenuhi. Janji yang Anda biarkan gagal harus tercatat di ADR dengan alasan,
  pemilik, dan cara mengetahui bila akibatnya terjadi.
- **Bukan perbaikan:** menghapus fitur atau alamat, mengurangi jumlah instance, mematikan cache untuk semua
  hal, mengubah `KONTRAK.md`, atau mengubah data awal.
- Simpan bukti akhir: `bash $A/uji.sh | tee sesudah.txt`, dan catat di `TINJAUAN.md` bukti **sesudah** perbaikan.

## Bagian 3: `ADR.md`
Judul `# ADR: <keputusan>`, lalu `## Konteks`, `## Keputusan`, `## Alternatif`, `## Konsekuensi`, dan
`## Risiko yang diterima`. Keputusannya menjawab: apakah toko ini boleh tetap dibuka untuk pelanggan, dengan
syarat apa. Sebutkan janji yang belum dipenuhi.

## Keadaan akhir
Kedua instance sehat (`sakit` mati, `tunda` 0) dan `siap` berhasil.

## Petunjuk
Mintalah kepada mentor. Mentor menjawab bertahap; jangan membuka `petunjuk-mentor.md`.
