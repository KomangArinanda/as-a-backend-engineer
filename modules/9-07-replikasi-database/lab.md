# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-07/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`,
`mati`, `pp`, `pr` harus terdefinisi.

## Gambaran tugas
Aplikasi toko sudah lengkap dan sudah punya dua pool, tetapi semua pekerjaannya
masih ke primary. Anda mengarahkan pembacaan ke replica, lalu membuktikannya.

| Berkas | Tugas |
|---|---|
| `src/main/java/lab/idp/toko/PesananRepository.java` | ISI 1 dan ISI 2 |
| `HASIL.md` | catatan bukti |

## Bekal sebelum mengisi
- `JdbcTemplate` adalah objek untuk mengirim query. Ada dua: `primary` dan
  `replica`, masing-masing memakai pool ke server yang sesuai.
- Tiap jawaban baca memuat `"dari"`: server yang benar-benar menjawab.

## Langkah
1. **Lihat keadaan awal.** `nyala`, lalu:
   ```
   curl -s localhost:58970/api/menu; echo
   curl -s -X POST 'localhost:58970/api/pesanan?pemesan=Tono&menu=2'; echo
   ```
2. **Isi ISI 1 dan ISI 2.** Pada method `menu` dan `satu`, ganti server yang
   dipakai membaca. Jangan ubah method `buat`.
3. **Buktikan.** `nyala`, lalu (ganti `<id>` dengan nomor dari langkah 1):
   ```
   curl -s localhost:58970/api/menu; echo
   curl -s localhost:58970/api/pesanan/<id>; echo
   curl -s -X POST 'localhost:58970/api/pesanan?pemesan=Dewi&menu=3'; echo
   mati
   ```
   Targetnya: dua jawaban baca memuat `"dari":"replica"`, dan penulisan tetap
   berhasil.
4. **Amati replikasi.**
   ```
   pp -c "select application_name, state, sync_state, replay_lag from pg_stat_replication"
   ```
5. **Tulis `HASIL.md`** dengan judul `## Pembagian` (method mana ke server mana,
   dan alasannya), `## Bukti`, dan `## Risiko` (kapan pembacaan Anda bisa
   mengembalikan data lama).

## Petunjuk khusus modul
- Gagal menyambung: "Apakah `docker compose ps` menunjukkan kedua server sehat?"
- Masih `primary`: "Sudahkah aplikasi dinyalakan ulang dengan `nyala`?"
- `cannot execute INSERT`: "Method mana yang menulis, dan ke mana ia dikirim?"
