# Tugas mandiri

Mentee mengerjakan sendiri, mentor hanya memberi petunjuk bertahap. Folder kerja: `~/labs/dasar/0-02`.

## Hasil akhir
`HelloWorld` yang menampilkan kalimat buatan Anda, dan program kedua `Sapa` yang Anda tulis sendiri.
Keduanya sudah di-compile dan berjalan.

## Persiapan
Ganti `<path-repo>` dengan path folder repo mentoring (mentor memberikannya). Bila mengandung spasi,
apit seluruh path dengan tanda kutip.

```
mkdir -p ~/labs/dasar/0-02/tugas
cd ~/labs/dasar/0-02/tugas
cp <path-repo>/modules/0-02-java-pertama/aset/HelloWorld.java .
```

## Bagian A: HelloWorld
1. Baca berkasnya dengan `cat HelloWorld.java`. Jelaskan tiap baris dengan suara.
2. Compile:
   ```
   javac HelloWorld.java
   ```
3. Lihat berkas yang muncul dengan `ls -l`.
4. Jalankan:
   ```
   java HelloWorld
   ```
5. Ubah kalimat `Hello, World!` menjadi kalimat Anda dengan `nano HelloWorld.java`. Simpan dengan
   `Ctrl`+`O` lalu `Enter`, keluar dengan `Ctrl`+`X`.
6. Sebelum menjalankan, tentukan: langkah apa yang harus dilakukan agar kalimat baru tampil? Buktikan.

## Bagian B: tulis `Sapa.java` sendiri
Aturannya:
- `java Sapa Rina` menampilkan `Halo, Rina!`
- `java Sapa "Budi Santoso"` menampilkan `Halo, Budi Santoso!`
- `java Sapa` menampilkan `Halo, siapa pun Anda!`, tanpa pesan error.

Ketik sendiri, jangan menyalin dari halaman materi. Compile, lalu coba ketiga perintah.

## Petunjuk khusus modul
- `command not found` untuk `javac`: "Apa hasil `javac -version`? Sudahkah JDK dipasang?"
- `file not found`: "Anda berada di folder mana? Apa isi `ls`?"
- `Could not find or load main class`: "Apa yang Anda tulis sesudah `java`? Adakah berkas `.class`-nya?"
- Keluaran masih lama: "Berkas mana yang sebenarnya dibaca `java`?"
- `ArrayIndexOutOfBoundsException`: "Berapa isi `args.length` saat itu?"
