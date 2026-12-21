# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap.

## Hasil akhir
Library `greeting-lib` versi `1.1.0` terpasang di repository lokal, dipakai oleh
`catalog-service`, dan ikut masuk ke fat jar. Ada catatan singkat tentang apa yang terjadi.

## Langkah
1. Tambahkan satu method baru `farewell(String name)` di `Greeter` yang mengembalikan salam
   perpisahan.
2. Naikkan versi library ke `1.1.0` (tanpa `-SNAPSHOT`). Pikirkan: kenapa MINOR, bukan PATCH?
3. `./mvnw clean install` di library. Pastikan `BUILD SUCCESS`.
4. Di `catalog-service`, ubah versi dependency `greeting-lib` ke `1.1.0`.
5. `./mvnw clean package` lalu buktikan library ikut dikemas:
   `unzip -l target/catalog-service-*.jar | grep greeting-lib`
6. Buktikan versi yang dipakai: `./mvnw dependency:tree | grep greeting-lib`.
7. Tulis `~/labs/greeting-lib/NOTES.md` (5 baris, kata sendiri): kenapa library tidak memakai
   plugin Boot, di mana hasil `install` disimpan, kenapa rekanmu belum bisa memakai library ini,
   dan kenapa `1.1.0` bukan `1.0.1`.

## Petunjuk khusus modul
- Langkah 3 macet: "Pesan error paling atas bilang apa? Library kamu butuh pengaturan
  `maven.compiler.release` yang sesuai Java di komputermu."
- Langkah 5 tidak menemukan library: "Versi di pom konsumen sama persis dengan versi yang
  kamu `install`?"
