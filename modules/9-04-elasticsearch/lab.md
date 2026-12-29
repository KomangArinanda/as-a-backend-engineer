# Tugas mandiri: rancang pencarian katalog

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. **Tidak ada
server.** Yang dinilai adalah rancangan dan alasannya. Folder kerja
`~/labs/track9/9-04/`.

## Cerita
Toko perlengkapan kemah memiliki sekitar 40.000 produk di PostgreSQL. Tiap
produk punya: `id`, `nama`, `deskripsi`, `merek`, `kategori`, `harga`, `stok`,
`aktif`, `dibuat_pada`. Pengguna ingin:
1. mengetik beberapa kata dan menemukan produk lewat nama atau deskripsi, dengan
   kecocokan di nama lebih diutamakan;
2. menyaring menurut merek, kategori, dan rentang harga;
3. tidak pernah melihat produk yang tidak aktif;
4. melihat perubahan harga di pencarian paling lama sekitar satu menit.

## Hasil akhir
Empat berkas: `mapping.json`, `queries.json`, `SINKRON.md`, dan
`docs/adr/0001-pencarian-katalog.md`.

## Bentuk yang dipakai (contoh dari toko buku, bukan jawaban)
```json
{ "mappings": { "properties": {
    "judul": { "type": "text", "fields": { "urut": { "type": "keyword" } } },
    "halaman": { "type": "integer" }
} } }
```
```json
{ "query": { "bool": {
    "must": [ { "multi_match": { "query": "kebun cabai", "fields": ["judul^3", "ringkasan"] } } ],
    "filter": [ { "range": { "halaman": { "lte": 200 } } } ]
} } }
```
`multi_match` adalah `match` pada beberapa field. `^3` membuat kecocokan di
`judul` berbobot lebih besar. `range` menyaring rentang: `gte` berarti paling
sedikit, `lte` paling banyak. `boolean` adalah tipe nilai `true` atau `false`.
Rujukan:
https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-multi-match-query
dan
https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-range-query

## Langkah
1. **Mapping.** Tulis `mapping.json` untuk semua field. Di bawahnya (di ADR),
   beri satu kalimat alasan untuk tiap pilihan `text` atau `keyword`.
2. **Query.** Tulis `queries.json`: satu query `bool` untuk pencarian "tenda
   lipat", merek `Rimba Raya`, harga 100000 sampai 500000, hanya produk aktif.
3. **Periksa bentuknya.**
   ```
   cd ~/labs/track9/9-04
   python3 -m json.tool mapping.json > /dev/null && echo mapping-ok
   python3 -m json.tool queries.json > /dev/null && echo query-ok
   ```
4. **Sinkronisasi.** Di `SINKRON.md` pilih satu cara (dual-write, outbox, atau
   salin ulang berkala). Buat judul `## Cara`, `## Gagal`, dan `## Hapus`:
   urutan langkahnya, apa yang terjadi bila Elasticsearch mati sepuluh menit,
   dan bagaimana produk yang dihapus ikut hilang dari pencarian.
5. **ADR.** Ikuti bentuk di 9-01 K4: `## Status`, `## Konteks`,
   `## Keputusan`, `## Alternatif`, `## Konsekuensi`, `## Kapan ditinjau ulang`.
   `Alternatif` wajib membahas full-text search PostgreSQL. Anda boleh
   memutuskan memakai PostgreSQL, asalkan mapping dan query tetap dibuat
   sebagai rancangan pembanding.

## Petunjuk khusus modul
- Filter merek memakai `match`: "Apakah merek yang mirip juga harus lolos?"
- Semua syarat di `must`: "Syarat mana yang seharusnya mengubah urutan?"
- Konteks ADR tanpa angka: "Berapa produk, dan seberapa cepat harus terlihat?"
- Tidak tahu memilih: "Apa yang hilang bila program mati di antara dua tulisan?"
