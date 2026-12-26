# Debrief

## Jelaskan balik
1. Ceritakan ke temanmu yang belum kenal Maven, tanpa jargon berlebihan: apa yang
   terjadi dari `./mvnw package` sampai ada file yang bisa dijalankan dengan `java -jar`.
2. Apa beda peran Maven dan Spring Boot di project ini? Di mana keduanya bertemu?
3. Kenapa tim lebih baik memakai `./mvnw` daripada Maven dari `apt`?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Sebuah SDK pihak ketiga ditambahkan ke project. CI hijau. Dua hari
  kemudian satu endpoint yang jarang dipakai membalas 500, dan log menyebut sebuah method
  tidak ditemukan. Apa dugaanmu, dan bagaimana kamu menyelidikinya dengan alat Maven?
- **Kriteria tuntas:** Menduga **konflik versi transitive** (ada dua versi
  library yang sama di jalur dependency, hanya satu yang menang) atau
  **scope yang salah** (library ada saat compile, tidak ikut saat runtime).
  Menyelidiki dengan `dependency:tree` (mencari library terkait), memeriksa
  isi `BOOT-INF/lib` di jar, dan memeriksa apakah versinya dikelola parent.
  Memperbaiki dengan menghapus versi eksplisit, `exclusions`, atau
  menyelaraskan versi lewat dependency management.
