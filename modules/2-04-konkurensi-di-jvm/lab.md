# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder
kerja: `~/labs/jvm-lab` (laptop atau VPS).

## Hasil akhir
Satu program `StokService.java` yang melayani 500 "request" paralel untuk
membeli stok 100 barang. Tidak ada stok negatif, tidak ada data user yang
bocor antar request, satu service luar yang lambat tidak menahan request,
dan hasilnya sama di setiap kali jalan.

## Langkah
1. Buat `StokService.java`. Stok awal 100. Siapkan `ThreadPoolExecutor` dengan
   4 thread, antrean berbatas 50, dan `CallerRunsPolicy`. Jangan memakai
   `new Thread()` dan jangan memakai antrean tanpa batas.
2. Tiap request membeli 1 stok. Pastikan "cek lalu kurangi" **atomik**
   (pilih `AtomicInteger` dengan `compareAndSet`, atau `synchronized`).
   Hitung request yang berhasil dan yang gagal (stok habis) dengan cara yang
   aman untuk banyak thread.
3. Di awal tiap request, simpan `"user-N"` di `ThreadLocal`. Di akhir request,
   bersihkan dengan `remove()` di blok `finally`. Cetak jumlah request yang
   menemukan `ThreadLocal` sudah terisi di awal: harus 0.
4. Tiap request memanggil "service luar" lewat `CompletableFuture.supplyAsync`
   (di pool terpisah milikmu, bukan pool request). Service luar itu
   `Thread.sleep`: 50 ms normalnya, dan 3 detik untuk tiap request ke-100.
   Pasang timeout 500 ms dengan fallback, lalu hitung berapa kali fallback terpakai.
5. Setelah semua request selesai, cetak persis satu baris ringkasan:
   `berhasil=100 gagal=400 stok=0 fallback=<angka>`.
6. Jalankan **lima kali berturut-turut**. Tiga angka pertama harus sama di
   semua kali jalan (kecuali angka fallback).
7. [S] Ganti pool request dengan virtual thread, tetapi tetap batasi
   konkurensi ke "service luar" dengan `Semaphore` maksimal 8. Tiga angka pertama harus sama. Angka
   fallback boleh berubah: jelaskan kenapa di `NOTES.md`.
8. Tulis `NOTES.md` (5-8 baris, kata sendiri): bagian mana yang bisa rusak
   kalau banyak thread dan apa pengamannya, kenapa antrean dibatasi, dan
   apa yang terjadi kalau pool dan antrean penuh.

## Petunjuk khusus modul
- Langkah 2 macet: "Apa yang terjadi di antara kamu mengecek stok dan
  mengurangi stok?" Cari method yang membandingkan lalu mengubah dalam satu gerakan.
- Langkah 3 macet: "Thread yang sama melayani request berbeda. Apa yang
  tertinggal di thread itu?"
- Langkah 4 macet: "Kalau service luar dan request memakai pool yang sama
  dan semuanya menunggu, siapa yang menjalankan pekerjaan?"
- Langkah 6: hasil tidak konsisten antar jalan berarti masih ada race.
  Jangan jalankan sekali lalu merasa aman.
