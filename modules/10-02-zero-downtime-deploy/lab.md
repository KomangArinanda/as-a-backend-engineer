# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja `~/labs/track10/10-02/` dari
"Persiapan lab" di `index.md`. Jalankan `. ./alat.sh` di terminal yang dipakai.

## Gambaran tugas
Dua instance versi 1 melayani lewat Nginx. Anda memasang versi 2, yang membaca nama produk dari kolom baru
`nama_produk`, **sambil pengguna tiruan terus mengirim request**, tanpa satu pun gagal. Sesudah itu Anda
melakukan rollback ke versi 1, juga tanpa gagal.

## Bekal sebelum mengisi
- `deploy.sh <port> <jar>` mengganti satu instance. Empat baris `false # TODO` membuat skrip berhenti di sana
  sampai Anda menggantinya. Di dalam skrip, `"$PORT"` berisi port yang sedang diganti.
- Alat yang tersedia: `atur`, `hentikan`, `tunggu_siap` (lihat tabel di `index.md`).
- Migration versi 2 ada di `v2/V2__tambah_nama_produk.sql`. Ganti `TODO_A;` dan `TODO_B;`.
- SQL yang diperlukan: `ALTER TABLE <tabel> ADD COLUMN <kolom> <tipe>;` dan `UPDATE <tabel> SET <kolom> = <isi>;`

## Langkah
1. **Isi `deploy.sh`** (TODO 1 sampai 4).
2. **Isi dua baris SQL**, lalu bangun versi 2:
   ```
   cp v2/TokoController.java toko/src/main/java/lab/idp/toko/
   cp v2/V2__tambah_nama_produk.sql toko/src/main/resources/db/migration/
   (cd toko && ./mvnw -q -DskipTests clean package) && cp toko/target/toko-0.0.1-SNAPSHOT.jar rilis/toko-v2.jar
   ```
3. **Nyalakan versi 1 dan beban, lalu deploy.** Tebak dulu: berapa request yang akan gagal?
   ```
   nyala
   python3 beban.py > beban.log & B=$!
   sleep 3
   bash deploy.sh 59020 rilis/toko-v2.jar && bash deploy.sh 59021 rilis/toko-v2.jar
   sleep 3; touch beban.stop; wait $B; cat beban.log
   ```
   Hasil: baris `ok v1` dan `ok v2`, dan `gagal: 0`. Jumlah total bisa berbeda.
4. **Periksa tabel.**
   ```
   pm -d toko -Atc "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank"
   pm -d toko -Atc "SELECT id, nama, nama_produk FROM produk ORDER BY id"
   ```
   Hasil: dua migration berstatus `t`, dan kolom `nama` sama dengan `nama_produk`.
5. **Rollback** ke versi 1 dengan cara yang sama:
   ```
   python3 beban.py > rollback.log & B=$!
   sleep 3
   bash deploy.sh 59020 rilis/toko-v1.jar && bash deploy.sh 59021 rilis/toko-v1.jar
   sleep 3; touch beban.stop; wait $B; cat rollback.log
   grep 'newer than' app-59020.log
   ```
   Hasil: `gagal: 0`, dan peringatan bahwa skema lebih baru daripada migration yang dikenal versi 1.
6. **Tulis `HASIL.md`** dengan judul `## Urutan deploy`, `## Mengapa nol gagal`, dan `## Kapan contract`. Di
   judul terakhir, tulis syarat yang harus terpenuhi sebelum kolom `nama` boleh dihapus.
7. `mati`.

## Petunjuk khusus modul
- Skrip berhenti di langkah 1 tanpa pesan: "Baris mana yang masih `false`?"
- Instance versi 2 tidak siap: "Apa kata `app-59020.log`? Sudahkah `TODO_A` dan `TODO_B` diganti, lalu jar
  dibangun ulang?" Migration yang gagal dibatalkan seluruhnya, jadi boleh diperbaiki dan dicoba lagi.
- Ada `502`: "Apakah instance dikeluarkan sebelum dihentikan? Apakah instance baru ditunggu sampai siap?"
- `atur` mengubah `nginx/toko.conf`; bila ragu, lihat isinya: hanya satu instance boleh `down` pada satu waktu.
