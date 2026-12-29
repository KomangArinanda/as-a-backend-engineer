# K4. Volume [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Berkas yang ditulis di dalam container ada di lapisan milik container itu dan ikut hilang saat container dihapus. Volume adalah tempat penyimpanan yang dikelola Docker di luar container, dipasang ke sebuah folder di dalam container.
- **Mekanisme:** `-v nama:/folder` memasang volume bernama `nama`. Bila belum ada, Docker membuatnya. Data yang ditulis ke folder itu tersimpan di volume, sehingga container lain yang memasang volume yang sama dapat membacanya. Menghapus container tidak menghapus volume bernama.
- **Analogi:** Flashdisk yang dicolok ke komputer pinjaman: komputer boleh diganti, isi flashdisk tetap. Analogi berhenti di sini: satu volume bisa dipasang ke beberapa container sekaligus.
- **Contoh konkret:** `-v buku-coba:/simpan`.
- **Salah kaprah umum:** (1) "Berhenti (`stop`) dan hapus (`rm`) sama saja." Berhenti tidak membuang berkas. (2) "Volume adalah cadangan (backup)." Volume tetap satu salinan.
- **Pendalaman:** [S] Bila sisi kiri `-v` berupa path (mis. `./data:/data`), itu bind mount: folder komputer Anda dipasang langsung.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekan Anda memasang named volume ke `/app`, folder tempat program berada di dalam image. Versi pertama jalan. Ia membangun versi baru dan membuat container baru dengan volume yang sama, tetapi perilakunya tetap versi lama. Menurut Anda mengapa?
- **Pertanyaan varian:** Anda mengirim image ke komputer lain, lalu menjalankannya dengan `-v catatan:/data`. Apakah catatan dari komputer Anda ikut terbawa?
- **Kriteria tuntas:** Volume yang masih kosong diisi salinan isi folder image saat pertama dipasang; sesudah itu isi volume yang terlihat dan menutupi isi image baru. Pasang volume hanya pada folder data. Varian: tidak; volume tidak berada di dalam image, komputer lain mendapat volume baru.
- **Jawaban keliru yang lazim:** "Image baru pasti menggantikan isi semua folder."
- **Petunjuk mentor:** bila mentee buntu, tanyakan "isi folder `/app` yang dilihat container berasal dari mana?"

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Container pertama menulis "baris 1" lalu terhapus. Container kedua menambah "baris 2" lalu membaca. Berapa baris yang tampil?
- **Perintah:**
  ```
  docker run --rm -v buku-coba:/simpan nginx:alpine sh -c 'echo "baris 1" >> /simpan/buku.txt'
  docker run --rm -v buku-coba:/simpan nginx:alpine sh -c 'echo "baris 2" >> /simpan/buku.txt; cat /simpan/buku.txt'
  docker volume ls --filter name=buku-coba
  ```
- **Hasil diharapkan:** `baris 1` dan `baris 2`, lalu daftar berisi volume `buku-coba`. Bila perintah diulang, barisnya bertambah.
- **Gerbang 2:** Mentee menyebut bahwa yang bertahan adalah volume, bukan container.
