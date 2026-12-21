# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap.

## Hasil akhir
`catalog-service` di VPS dibangun ulang dari nol memakai wrapper, mendapat satu
dependency baru **tanpa menulis versinya**, dan berjalan sebagai executable jar
yang hanya bisa diakses dari mesin itu sendiri.

## Langkah
1. Hapus hasil build lama: `cd ~/labs/catalog-service && ./mvnw clean`.
   Pastikan `target/` hilang.
2. Tambahkan satu starter baru (starter validasi Boot) ke `pom.xml`, **tanpa
   `<version>`**. Cari nama artifact-nya dengan benar, jangan menebak.
3. Bangun ulang: `./mvnw clean package`. Pastikan `BUILD SUCCESS`.
4. Buktikan starter itu masuk dan versinya dikelola parent:
   `./mvnw dependency:tree | grep -i validation`.
5. Di terminal pertama (di VPS: sesi SSH pertama) jalankan aplikasi **hanya di localhost**:
   `java -jar target/catalog-service-*-SNAPSHOT.jar --server.address=127.0.0.1`
6. Di terminal kedua (di VPS: sesi SSH kedua): `curl -s localhost:8080/actuator/health`.
7. Hentikan aplikasi dengan `Ctrl+C` di terminal pertama.
8. Tulis `~/labs/catalog-service/NOTES.md` (5 baris, kata sendiri): apa GAV
   project ini, di mana jar dibuat, kenapa dependency Boot tanpa versi,
   dan kenapa jar-nya besar.

## Petunjuk khusus modul
- Langkah 2 macet: "Starter itu mengikuti pola nama apa? Bagaimana kamu
  memeriksa nama yang benar tanpa menebak?" (Initializr atau dokumentasi.)
- Langkah 6 macet: "Apakah aplikasinya sudah selesai start? Lihat log di
  terminal pertama."
