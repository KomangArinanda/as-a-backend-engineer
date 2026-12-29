---
id: 9-04
title: "Elasticsearch: Konsep Pencarian Teks"
summary: Memahami inverted index dan analyzer, memetakan field text dan keyword, menyusun query dan filter, menyelaraskan index dengan database, serta menimbang kapan pencarian PostgreSQL sudah cukup.
track: 9
level: W
env: any
est_time: 150m
prereqs: [9-01]
status: draft
---

# Elasticsearch: Konsep Pencarian Teks

Folder modul: `modules/9-04-elasticsearch/`. Setiap berkas maksimal 200 baris.

**Lingkungan:** `env: any`. Ini modul konsep. **Tidak ada Elasticsearch yang
dijalankan atau diunduh.** Anda hanya memerlukan editor teks, terminal, dan
`python3` untuk memeriksa bentuk berkas JSON. Semua keluaran Elasticsearch di
modul ini adalah **ilustrasi** yang disusun dari dokumentasi resmi, bukan hasil
menjalankan server.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Jangan menawarkan memasang Elasticsearch. Katakan terus
terang bahwa keluaran contoh adalah ilustrasi. Blok kode ditulis menjorok,
sajikan tanpa indentasi. JSON (format teks untuk data berisi pasangan nama dan
nilai, dibungkus `{ }`) baru bagi mentee: jelaskan saat pertama muncul.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-inverted-index-dan-analyzer.md`, `k2-mapping-text-keyword.md`, `k3-query-filter-relevansi.md`, `k4-refresh-dan-sinkronisasi.md`, `k5-postgresql-atau-elasticsearch.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Anda menjaga stan buku bekas di kampus. Ada ratusan buku. Seorang pembeli
bertanya, "Ada buku yang membahas memasak ikan?" Judul yang cocok bisa berbunyi
"Resep Ikan Rumahan" atau "Memasak Hasil Laut". Kalau Anda hanya bisa membaca
judul satu per satu, pembeli keburu pergi. Kalau Anda punya catatan "kata ikan
ada di buku nomor 4, 19, dan 52", jawabannya cepat.

Toko daring menghadapi hal yang sama ketika pengguna mengetik beberapa kata di
kotak pencarian.

**Pertanyaan pemantik:** pernahkah Anda mencari sesuatu di sebuah aplikasi dan
tidak menemukannya, padahal barangnya ada? Kata apa yang Anda ketik?

## Gambaran besar

```
  pengguna mengetik kata
        │
        ▼
  aplikasi ──► Elasticsearch: daftar kata → nomor dokumen      ← K1
                 aturan tiap kolom data                        ← K2
                 cara bertanya dan mengurutkan hasil           ← K3
        ▲
        │ salinan data, bisa tertinggal                        ← K4
  database (sumber data utama)
        └─ kadang pencarian bawaannya sudah cukup              ← K5
```

## Catatan mentor
TODO(mentor): cerita nyata tentang hasil pencarian yang berbeda dari database.

## Rujukan (dokumentasi resmi)
- https://www.elastic.co/docs/manage-data/data-store/text-analysis
- https://www.elastic.co/docs/manage-data/data-store/mapping
- https://www.elastic.co/docs/reference/query-languages/query-dsl/query-filter-context
- https://www.elastic.co/docs/manage-data/data-store/near-real-time-search
- https://www.postgresql.org/docs/current/textsearch-intro.html
