# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-08/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`,
`mati`, `q0`, `q1` harus terdefinisi.

## Gambaran tugas
Aplikasi toko punya dua shard, tetapi router mengirim semuanya ke `s0` dan total
toko hanya menanyai `s0`. Anda memperbaiki keduanya, lalu mengamati partisi
jaringan.

| Berkas (di `src/main/java/lab/idp/toko/`) | Tugas |
|---|---|
| `ShardRouter.java` | ISI 1 |
| `PesananRepository.java` | ISI 2 |
| `HASIL.md` (di folder lab) | catatan bukti |

## Bekal sebelum mengisi
- `shards` adalah daftar `JdbcTemplate`: nomor 0 ke `s0`, nomor 1 ke `s1`.
  `JdbcTemplate` adalah objek untuk mengirim query.
- `Math.floorMod(a, n)` memberi sisa bagi `a` dengan `n`, selalu 0 sampai `n - 1`.
- `for (JdbcTemplate shard : shards) { ... }` mengulang untuk tiap shard.
- Bagian `queryForObject(sql, Long.class, tokoId)` mengambil satu angka.

## Langkah
1. **Lihat keadaan awal.** `nyala`, lalu:
   ```
   curl -s -X POST localhost:58980/api/simulasi; echo
   ```
   Semua 1000 pesanan ada di satu shard.
2. **ISI 1.** Pakai kunci dan jumlah shard untuk menghitung nomor shard.
3. **ISI 2.** Jumlahkan hasil dari semua shard.
4. **Buktikan.** `nyala`, lalu:
   ```
   curl -s -X POST localhost:58980/api/simulasi; echo
   curl -s localhost:58980/api/pembeli/7; echo
   curl -s localhost:58980/api/toko/1/total; echo
   mati
   ```
   Target: `500` dan `500`; pembeli 7 punya `5` pesanan dan hanya satu shard yang
   diperiksa; total toko 1 adalah `8000000`.
5. **Amati partisi jaringan.** Kerjakan hands-on K4 sekali lagi bila belum, dengan
   nilai diskon pilihan Anda (tabel `promo` sudah berisi `HEMAT`; pakai `update`).
6. **Tulis `HASIL.md`** dengan judul `## Pembagian` (shard key dan alasannya),
   `## Bukti`, dan `## Risiko` (query apa yang harus ke semua shard, dan apa yang
   terbaca saat jaringan putus).

## Petunjuk khusus modul
- Masih semua di `s0`: "Sudahkah aplikasi dinyalakan ulang dengan `nyala`?"
- Total toko 1 hanya `4000000`: "Berapa shard yang Anda tanyai?"
- Gagal compile: "Apakah variabel `total` dideklarasikan sebelum dipakai di dalam loop?"
