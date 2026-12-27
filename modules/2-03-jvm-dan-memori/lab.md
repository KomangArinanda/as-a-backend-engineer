# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/jvm-lab` (laptop atau VPS).

## Hasil akhir
Satu program `Layanan.java` yang memproses 4.000 "request" dengan heap hanya
64 MB. Mula-mula kamu **membuatnya crash** karena leak, membuktikan penyebabnya
lewat alat JDK, lalu memperbaikinya sampai selesai tanpa error.

## Langkah
1. Buat `Layanan.java`. Tiap request (id 1 sampai 4000) membuat `byte[20_000]`
   dan menyimpannya di `static` Map `CACHE` dengan id sebagai kunci. Di akhir
   program cetak `selesai request=4000 cache=<ukuran cache>`.
2. Jalankan dengan batas memori dan heap dump otomatis:
   `mkdir -p dumps && java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./dumps Layanan.java`
   Pastikan crash dengan `OutOfMemoryError: Java heap space`. Satu berkas `.hprof` bisa puluhan MB (kurang lebih 70 MB di percobaan kami): jangan biarkan menumpuk.
3. Buktikan siapa penahannya. Tambahkan sementara `Thread.sleep(30_000)` di
   akhir `main` supaya program tetap hidup. Jalankan di latar belakang dengan
   `java -Xmx256m -Xlog:gc:file=gc.log Layanan.java &` (heap cukup besar, jadi
   tidak crash), lalu `jcmd <pid> GC.class_histogram | head`. Kelas apa yang
   paling besar? (`[B` berarti array byte.) Jangan menebak dari kode. Hapus `sleep` setelah selesai.
4. Perbaiki: batasi `CACHE` maksimal 1.000 entri, yang tertua dibuang lebih
   dulu (mis. `LinkedHashMap` dengan `removeEldestEntry`). Jangan menaikkan `-Xmx`.
5. Tambahkan `ThreadLocal<String>` untuk menyimpan id request. Isi di awal
   request dan bersihkan dengan `remove()` di blok `finally`.
6. Jalankan ulang dengan `-Xmx64m -Xlog:gc:file=gc.log`. Pastikan selesai tanpa
   error, dan baris terakhir `selesai request=4000 cache=1000`.
7. Tulis `NOTES.md` (5-8 baris, kata sendiri): area memori mana yang habis
   di langkah 2, siapa GC root yang menahan array itu, kenapa menaikkan
   `-Xmx` bukan perbaikan, dan flag apa yang sebaiknya selalu menyala di production.

## Petunjuk khusus modul
- Langkah 2 tidak crash: "Berapa total memori yang kamu simpan? Lebih besar
  dari 64 MB atau tidak?"
- Langkah 3 macet: "Alat apa dari JDK yang melihat isi heap tanpa
  menghentikan program? Kelas apa yang jumlahnya besar?"
- Langkah 4 macet: "Kalau cache penuh dan datang entri baru, siapa yang
  harus dikeluarkan?"
