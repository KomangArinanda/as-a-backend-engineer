# Tugas mandiri

Mentee mengerjakan sendiri, mentor memberi petunjuk bertahap. Folder kerja
`~/labs/track9/9-05/` dari "Persiapan lab" di `index.md`. Fungsi `nyala`, `mati`,
`rc`, `pm` harus terdefinisi.

## Gambaran tugas
Aplikasi latihan punya dua alamat: daftar menu yang jatahnya dibatasi per user,
dan job rekap yang menghitung total penjualan. Keduanya jalan di dua instance.
Kode Java **sudah lengkap**. Anda hanya mengisi tiga script pendek di
`src/main/resources/`.

| Berkas | Tugas |
|---|---|
| `ember.lua` | ISI 1 dan ISI 2: aturan token bucket |
| `ambil.lua` | mengambil lock dan memberi nomor token |
| `lepas.lua` | melepas lock milik sendiri |

## Bekal sebelum mengisi
Jelaskan dan pastikan mentee paham sebelum langkah 1.
- **Lua** adalah bahasa kecil yang dijalankan di dalam Redis. Komentar diawali
  `--`. `local x = 1` membuat variabel. `..` tidak dipakai di lab ini.
- `KEYS[1]`, `ARGV[1]` adalah nilai yang dikirim aplikasi. Artinya tertulis di
  komentar atas tiap berkas.
- Potongan yang tersedia:

| Keperluan | Potongan |
|---|---|
| Ambil nilai terkecil | `math.min(a, b)` |
| Percabangan | `if syarat then ... end` |
| Perintah Redis | `redis.call('GET', KEYS[1])` |
| Pasang bila belum ada, berumur | `redis.call('SET', key, nilai, 'NX', 'PX', milidetik)` |
| Tambah satu | `redis.call('INCR', key)` |
| Hapus | `redis.call('DEL', key)` |

## Langkah
1. **Lihat keadaan awal.** `nyala`, lalu:
   ```
   python3 tembak.py coba 3
   curl -s -X POST 'localhost:58950/api/job/rekap?kerja=100'
   ```
   Hasil: `lolos=0 ditolak=3` dan `"hasil":"dilewati"`. `tembak.py` mengirim
   banyak request sekaligus, bergantian ke kedua instance.
2. **Isi `ember.lua`.** `jeda` adalah lama (milidetik) untuk menambah satu
   token. Sesudah mengubah berkas, selalu jalankan `nyala` lagi.
   ```
   nyala
   rc FLUSHDB
   python3 tembak.py budi
   python3 tembak.py budi
   python3 tembak.py sari
   sleep 11
   python3 tembak.py budi
   ```
   Tebak dulu tiap barisnya. Targetnya: `lolos=10 ditolak=40`, `lolos=0
   ditolak=50`, `lolos=10 ditolak=40` (user lain punya ember sendiri), lalu
   `lolos=1 ditolak=49`.
3. **Isi `ambil.lua` dan `lepas.lua`**, lalu `nyala`. Kirim job ke dua instance
   hampir bersamaan:
   ```
   curl -s -X POST 'localhost:58950/api/job/rekap?kerja=1500' > a.json & P=$!
   sleep 0.5
   curl -s -X POST 'localhost:58951/api/job/rekap?kerja=500'; echo
   rc PTTL lock:rekap
   wait $P; cat a.json; echo
   rc EXISTS lock:rekap
   pm -c 'SELECT total, oleh FROM rekap'
   ```
   `kerja` adalah lama job dalam milidetik. `PTTL` adalah sisa umur key dalam
   milidetik. Targetnya: instance `58951` `dilewati`, `PTTL` antara 0 dan 3000,
   instance `58950` `disimpan` dengan `total` 100, `EXISTS` `0`, dan baris rekap
   berisi `100 | 58950`.
4. **Tulis `HASIL.md`** dengan judul `## Rate limit`, `## Lock`, dan `## Batas`.
   Isi dua judul pertama dengan keluaran yang Anda dapat. Di `## Batas`, tulis 3
   sampai 5 kalimat: apa yang terjadi bila Redis mati, dan apa yang belum
   dijamin oleh lock ini.

## Petunjuk khusus modul
- Selalu `ditolak`: "Variabel mana yang menentukan jawaban script? Di mana
  nilainya diubah?"
- Status `500`: "Apa kata `a.log`? Baris yang menyebut `user_script` menunjukkan
  salah tulis di Lua."
- Jatah tidak bertambah: "Berapa token seharusnya bertambah bila waktu yang lewat
  sama dengan setengah `jeda`?"
- Kedua job `disimpan`: "Apa yang membuat `SET` gagal bila key sudah ada?"
- Lock tertinggal sesudah job: "Apa yang dibandingkan `lepas.lua` sebelum
  menghapus?"
