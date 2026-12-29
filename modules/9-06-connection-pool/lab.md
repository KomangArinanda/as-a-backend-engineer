# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-06/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`,
`nyala2`, `mati`, `pm` harus terdefinisi.

## Gambaran tugas
Aplikasi kasir sudah lengkap. Anda mengukur pool, mengisi dua baris konfigurasi,
memperbaiki satu method, lalu menghitung jatah koneksi untuk dua instance.

| Berkas | Tugas |
|---|---|
| `src/main/resources/application.properties` | ISI 1 dan ISI 2 |
| `src/main/java/lab/idp/kasir/LaporanService.java` | satu method |

## Bekal sebelum mengisi
- `beban.py <path> <jumlah> <serentak>` mengirim banyak request sekaligus dan
  membaca metrik pool. **Metrik** adalah angka keadaan aplikasi; di sini
  disediakan oleh Spring Boot Actuator.
- `koneksi_aktif_puncak` = paling banyak koneksi dipinjam bersamaan.
  `antrean_puncak` = paling banyak yang menunggu.
- Pola mengembalikan otomatis:
  `try (Tipe nama = ...; TipeLain lain = ...) { ... }`. Semua yang ditulis di
  dalam kurung ditutup sendiri.

## Langkah
1. **Uji beberapa ukuran.** Untuk `P` = 1, 2, 5, 10, jalankan:
   ```
   export POOL=1; nyala
   python3 beban.py /api/produk 40 10 > /dev/null
   python3 beban.py /api/produk 200 20
   python3 beban.py /api/hitung 100 20
   ```
   Baris kedua hanya pemanasan. Ganti angka `POOL` tiap putaran. Sesudah
   selesai: `unset POOL; mati`. Catat tabel di `HASIL.md`. Jelaskan mengapa
   `produk` dan `hitung` berperilaku berbeda.
2. **Isi ISI 1 dan ISI 2.** Hapus tanda `#`, isi batas tunggu `1000` dan batas
   leak `2000`.
3. **Cari leak.** `nyala`, lalu:
   ```
   for i in $(seq 12); do curl -s -o /dev/null -w "%{http_code} " localhost:58960/api/laporan; done; echo
   sleep 2; grep -c 'Apparent connection leak' a.log
   curl -s localhost:58960/actuator/metrics/hikaricp.connections.active; echo
   ```
   Baca stack trace di `a.log`, perbaiki method yang disebut, `nyala` lagi, lalu
   ulangi. Targetnya: semua `200`, hitungan leak `0`, aktif `0`.
4. **Bagi jatah koneksi.** Database dipakai dua instance. Sisakan 3 koneksi
   kasir untuk alat lain, di luar 3 cadangan superuser. Hitung `POOL` per
   instance, lalu:
   ```
   export POOL=<hasil hitungan Anda>; nyala2; sleep 2
   pm -At -c "select application_name, count(*) from pg_stat_activity where usename='kasir' group by 1 order by 1"
   docker compose exec -T -e PGPASSWORD="$DB_PASSWORD" db psql -h 127.0.0.1 -U kasir -d idplab -At -c 'select 1'
   unset POOL; mati
   ```
   Targetnya: kedua instance mendapat jumlah yang sama sesuai hitungan, dan
   `psql` menjawab `1`.
5. **Tulis `HASIL.md`** dengan judul `## Ukuran pool`, `## Leak`, dan
   `## Jatah`.

Angka acuan langkah 1 di mesin uji (Anda bisa berbeda): `produk` kurang lebih
18, 37, 86, dan 170 request per detik; `hitung` tetap di kisaran 30 sampai 36.
Jangan tunjukkan ke mentee sebelum ia mengukur sendiri.

## Petunjuk khusus modul
- `tak-tersambung`: "Apakah `nyala` mencetak `siap`? Apa isi `a.log`?"
- Status `500`: "Angka `total` dan `active` di pesan error menunjukkan apa?"
- Masih leak sesudah diperbaiki: "Ada berapa hal yang dipinjam, dan mana yang
  belum berada di dalam kurung `try`?"
- Jatah salah: "Berapa koneksi tersisa sebelum dibagi dua?"
