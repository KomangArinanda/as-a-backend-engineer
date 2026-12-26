# Debrief

## Jelaskan balik
1. Ceritakan ke temanmu: apa bedanya aplikasi dan library di Maven, dan kenapa jar library
   tidak boleh dibungkus plugin Spring Boot.
2. Apa yang terjadi saat `install`, dan siapa saja yang bisa memakai hasilnya?
3. Kapan kamu memakai SNAPSHOT, kapan release, dan bagaimana kamu memilih nomor versi berikutnya?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Satu mesin CI mengerjakan dua branch sekaligus. Tiap pipeline meng-`install`
  `greeting-lib` `1.2.0-SNAPSHOT` dari branch-nya, lalu membangun service. Kadang build branch A
  gagal `cannot find symbol`, atau jar-nya berperilaku seperti branch B, padahal kode branch A
  tidak berubah. Apa yang terjadi, dan apa dua cara mencegahnya?
- **Kriteria tuntas:** Kedua pipeline berbagi satu `~/.m2`. GAV sama berarti folder sama, dan
  `install` yang terakhir menimpa, jadi konsumen mendapat jar branch mana pun yang kebetulan
  terakhir. Cara mencegah, dua di antaranya: versi berbeda per branch; repository lokal terpisah
  per pipeline (`-Dmaven.repo.local`); tidak menjalankan kedua pipeline bersamaan di satu mesin
  dengan gudang yang sama.
