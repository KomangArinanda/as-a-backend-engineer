# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-02/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`, `mati`,
`api`, `pm`, `rc` harus terdefinisi. Jalankan `rc FLUSHDB` sebelum mulai.

## Gambaran tugas
Toko latihan punya halaman produk. Setiap dibuka, database menghitung ulang total
terjual. Tugas Anda: simpan hasilnya di Redis, buang salinannya saat harga
berubah, pastikan aplikasi tetap menjawab saat Redis mati, lalu buktikan dengan
angka bahwa hasilnya lebih cepat.

## Bekal sebelum menulis kode
Jelaskan dan pastikan mentee paham sebelum langkah 1.
- **API** di sini berarti alamat yang bisa dipanggil program. `GET` meminta
  data, `PUT` mengubahnya. Jawaban `200` berhasil, `204` berhasil tanpa isi,
  `404` tidak ditemukan.
- Berkas yang diubah hanya
  `src/main/java/lab/idp/toko/ProdukService.java`. *Controller* menerima
  request, *service* berisi aturan, *repository* bertanya ke database.
- **JSON** adalah teks berbentuk `{"id":7,"nama":"Produk 7"}`.
- Potongan yang tersedia (nama variabel boleh berbeda):

| Keperluan | Potongan |
|---|---|
| Baca dari Redis (`null` bila tidak ada) | `redis.opsForValue().get(key)` |
| Simpan dengan umur | `redis.opsForValue().set(key, teks, ttl)` |
| Buang | `redis.delete(key)` |
| Objek ke JSON | `json.writeValueAsString(produk)` |
| JSON ke objek | `json.readValue(teks, Produk.class)` |

- `redis` bertipe `StringRedisTemplate`, `json` bertipe
  `tools.jackson.databind.ObjectMapper`. Keduanya disediakan Spring: cukup
  tambahkan sebagai parameter constructor, seperti `ProdukRepository`.
- `ttl` bertipe `java.time.Duration`, juga parameter constructor, ditandai
  `@Value("${toko.cache.ttl}")` (diambil dari berkas pengaturan).

## Langkah
1. **Ukur dulu, sebelum mengubah kode.** `ukur.py` mengirim 400 request.
   `request_per_detik` makin besar makin baik. `p50_ms` adalah waktu tengah,
   `p95_ms` waktu yang hanya dilampaui 5 dari 100 request. `grep -c` menghitung
   berapa query tercatat.
   ```
   nyala
   python3 ukur.py
   python3 ukur.py
   grep -c 'FROM produk p LEFT JOIN' app.log
   mati
   ```
   Catat baris kedua `ukur.py` dan jumlah query ke `HASIL.md`.
2. **Tulis cache-aside** di method `ambil`, satu bagian kecil tiap kali:
   - 2a. Susun key `produk:v1:<id>`.
   - 2b. Baca Redis. Bila ada, ubah JSON menjadi `Produk` dan kembalikan.
   - 2c. Bila tidak ada, ambil dari repository seperti sebelumnya.
   - 2d. Simpan hasilnya sebagai JSON dengan `ttl`, lalu kembalikan.
   - Id yang tidak ada tetap `404` dan tidak disimpan.
   - Jitter dan lock **belum** diminta.
3. **Invalidasi.** Di `ubahHarga`, sesudah perubahan berhasil, buang key itu.
4. **Tahan Redis mati.** Bungkus setiap pemanggilan Redis dengan
   `try { ... } catch (DataAccessException e) { ... }`. Artinya: bila Redis
   bermasalah, jalankan isi `catch`. Catat peringatan (`WARN`) ke log, lalu
   lanjutkan dengan database.
5. **Ukur sesudah:** `rc FLUSHDB`, lalu ulangi perintah langkah 1.
6. **Buktikan perilaku**, satu per satu. Tebak jawabannya sebelum menekan Enter.
   ```
   rc TTL produk:v1:7
   api /api/produk/7 -o /dev/null
   api /api/produk/7/harga -X PUT -H 'Content-Type: application/json' -d '{"harga":12345}'
   rc EXISTS produk:v1:7
   api /api/produk/7
   docker compose pause redis
   api /api/produk/7
   docker compose unpause redis
   api /api/produk/7/harga -X PUT -H 'Content-Type: application/json' -d '{"harga":10700}'
   ```
   `pause` membekukan Redis latihan, `unpause` melanjutkannya. `PUT` menjawab
   `204`, `EXISTS` `0`, `GET` berikutnya menampilkan `12345.00`, dan `GET` saat
   Redis dibekukan tetap `200`.
7. **Tulis `HASIL.md`** dengan judul `## Sebelum`, `## Sesudah` (request per
   detik, p50, p95, jumlah query), dan `## Batas` (3 sampai 5 kalimat: apa yang
   tidak dibuktikan pengukuran ini, dan berapa lama data boleh basi).

## Petunjuk khusus modul
- `TTL` menjawab `-2`: "Apakah key yang Anda simpan sama persis dengan yang Anda
  periksa? Lihat `rc --scan`."
- Error saat membaca salinan: "Apa yang sebenarnya tersimpan? `rc GET` key-nya."
- Saat Redis dibekukan request lama: "Berapa lama aplikasi mau menunggu, dan
  berapa kali Redis dipanggil dalam satu request?"
- Angka tidak membaik: "Berapa query yang masih tercatat di `app.log`?"
