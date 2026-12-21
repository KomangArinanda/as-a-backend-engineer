# Debrief

## Jelaskan balik
1. Ceritakan ke temanmu yang baru belajar Java: apa yang terjadi dari kamu
   mengetik `javac` sampai `java`? Apa itu bytecode dan siapa yang menjalankannya?
2. Kenapa program bisa kehabisan memori padahal Java punya garbage collector?
   Pakai contoh dari lab.
3. Apa bedanya `OutOfMemoryError: Java heap space` dengan `StackOverflowError`,
   dan kenapa menaikkan `-Xmx` tidak menolong yang kedua?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Setelah deploy, selama dua menit pertama service lambat dan
  p99 tinggi, lalu pulih sendiri. Tiga hari kemudian memori naik pelan dan
  service restart sendiri. Rekanmu bilang dua-duanya "masalah memori".
  Apakah itu benar? Jelaskan dua gejala itu, bagaimana kamu membedakan
  dan membuktikannya, dan tindakan masing-masing.
- **Kriteria tuntas:** Dua penyebab berbeda. (1) Lambat di awal lalu pulih
  sendiri: warm-up JIT dan class loading, bukan memori. Pembuktian: membaik
  tanpa restart, memori stabil. Tindakan: request pemanasan atau ramp-up
  trafik, bukan menaikkan memori. (2) Memori naik seiring waktu: leak.
  Pembuktian: histogram kelas atau heap dump, titik terendah setelah GC
  naik, mencari GC root penahan. Tindakan: perbaiki referensi (cache
  berbatas, `ThreadLocal.remove()`, tutup resource), bukan memperbesar `-Xmx`
  atau restart terjadwal. Bonus: menyebut flag production (`HeapDumpOnOutOfMemoryError`,
  log GC) supaya bukti ada saat crash.
